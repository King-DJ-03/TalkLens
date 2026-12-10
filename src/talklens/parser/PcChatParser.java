package talklens.parser;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import talklens.exception.ChatParseException;
import talklens.model.Message;

/**
 * PC 카카오톡 "대화 내보내기" 형식.
 *
 * <pre>
 * 컴공 스터디 님과 카카오톡 대화
 * 저장한 날짜 : 2026-12-06 21:40:12
 *
 * --------------- 2026년 12월 1일 화요일 ---------------
 * [민수] [오전 12:05] 다들 자바 과제 시작했어?
 * </pre>
 *
 * 실제 내보내기 파일(2026-12-07)과 비교해 확인함.
 * 삭제된 메시지는 이름·시각 없이 "메시지가 삭제되었습니다." 한 줄로만 남는다.
 */
public class PcChatParser extends AbstractChatParser {

    private static final Pattern DATE_LINE =
            Pattern.compile("^-+ (\\d{4})년 (\\d{1,2})월 (\\d{1,2})일 \\S+ -+$");
    private static final Pattern MESSAGE_LINE =
            Pattern.compile("^\\[(.+?)\\] \\[(오전|오후) (\\d{1,2}):(\\d{2})\\] (.*)$");

    @Override
    public String getFormatName() {
        return "PC";
    }

    @Override
    public boolean supports(List<String> headLines) {
        for (String line : headLines) {
            if (DATE_LINE.matcher(line).matches() || MESSAGE_LINE.matcher(line).matches()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected int countHeaderLines(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (DATE_LINE.matcher(line).matches() || MESSAGE_LINE.matcher(line).matches()) {
                // 첫 날짜 줄 또는 첫 메시지 줄 앞까지가 머리말.
                // 메시지 줄에서도 멈춰야 날짜 없이 시작하는 파일의 메시지가 조용히 사라지지 않는다.
                return i;
            }
        }
        return 0;
    }

    @Override
    protected String extractRoomName(List<String> lines) {
        if (lines.isEmpty()) {
            return null;
        }
        String first = lines.get(0).strip();
        if (first.endsWith("님과 카카오톡 대화")) {
            return first.substring(0, first.length() - "님과 카카오톡 대화".length()).strip();
        }
        if (first.endsWith("카카오톡 대화")) {
            return first.substring(0, first.length() - "카카오톡 대화".length()).strip();
        }
        return null;
    }

    @Override
    protected LocalDate parseDateLine(String line) throws ChatParseException {
        Matcher m = DATE_LINE.matcher(line);
        if (!m.matches()) {
            return null;
        }
        try {
            return LocalDate.of(Integer.parseInt(m.group(1)),
                    Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)));
        } catch (DateTimeException e) {
            throw new ChatParseException("존재하지 않는 날짜: " + line);
        }
    }

    @Override
    protected Message parseMessageLine(String line, LocalDate currentDate) throws ChatParseException {
        Matcher m = MESSAGE_LINE.matcher(line);
        if (!m.matches()) {
            return null;
        }
        if (currentDate == null) {
            throw new ChatParseException("날짜 구분선보다 먼저 나온 메시지: " + line);
        }
        LocalTime time = KoreanTime.of(m.group(2),
                Integer.parseInt(m.group(3)),
                Integer.parseInt(m.group(4)));
        return new Message(LocalDateTime.of(currentDate, time), m.group(1), m.group(5));
    }
}
