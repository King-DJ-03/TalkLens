package talklens.parser;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import talklens.exception.ChatParseException;
import talklens.model.ChatRoom;
import talklens.model.Message;

/**
 * 모든 형식에 공통인 "줄 단위로 읽기" 흐름을 담당한다. (템플릿 메소드 패턴)
 * 형식마다 다른 부분(날짜 줄, 메시지 줄을 알아보는 방법)만 하위 클래스가 구현한다.
 *
 * 처리 규칙
 * - 빈 줄은 건너뛴다.
 * - 날짜 줄이면 "현재 날짜"를 바꾼다.
 * - 메시지 줄이면 새 메시지를 만든다.
 * - 입장/퇴장 같은 시스템 메시지는 세기만 하고 건너뛴다.
 * - "메시지가 삭제되었습니다." 알림은 보낸 사람이 남지 않으므로 개수만 센다.
 * - 어디에도 해당하지 않으면 바로 앞 메시지의 다음 줄(여러 줄 메시지)로 본다.
 */
public abstract class AbstractChatParser implements ChatParser {

    private static final Pattern SYSTEM_LINE = Pattern.compile(
            ".+님이 들어왔습니다\\.?|.+님이 나갔습니다\\.?|.+님을 초대했습니다\\.?|.+님을 내보냈습니다\\.?");
    private static final Pattern DELETED_NOTICE = Pattern.compile("메시지가 삭제되었습니다\\.?");

    @Override
    public ParseResult parse(List<String> lines) {
        ChatRoom room = new ChatRoom(extractRoomName(lines));
        List<Integer> failedLines = new ArrayList<>();
        int systemLines = 0;
        int deletedNotices = 0;
        LocalDate currentDate = null;
        Message lastMessage = null;

        for (int i = countHeaderLines(lines); i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                // TODO: 여러 줄 메시지 안의 빈 줄도 살릴지 결정하기
                continue;
            }
            try {
                LocalDate date;
                try {
                    date = parseDateLine(line);
                } catch (ChatParseException e) {
                    // 날짜 줄인데 날짜가 잘못됨: 다음 올바른 날짜 줄까지 메시지를 이전 날짜로 넣지 않는다
                    currentDate = null;
                    lastMessage = null;
                    throw e;
                }
                if (date != null) {
                    currentDate = date;
                    continue;
                }
                Message message = parseMessageLine(line, currentDate);
                if (message != null) {
                    room.addMessage(message);
                    lastMessage = message;
                    continue;
                }
            } catch (ChatParseException e) {
                failedLines.add(i + 1); // 사람이 보는 줄 번호는 1부터
                continue;
            }

            String stripped = line.strip();
            if (DELETED_NOTICE.matcher(stripped).matches()) {
                deletedNotices++;
            } else if (SYSTEM_LINE.matcher(stripped).matches()) {
                systemLines++;
            } else if (lastMessage != null) {
                lastMessage.appendLine(line);
            } else {
                failedLines.add(i + 1);
            }
        }
        return new ParseResult(room, getFormatName(), failedLines, systemLines, deletedNotices);
    }

    /** 파일 맨 앞의 머리말(방 이름, 저장한 날짜 등) 줄 수. 이 줄들은 메시지로 읽지 않는다. */
    protected abstract int countHeaderLines(List<String> lines);

    /** 머리말에서 대화방 이름을 꺼낸다. */
    protected abstract String extractRoomName(List<String> lines);

    /** 날짜 구분 줄이면 그 날짜를, 아니면 null을 돌려준다. */
    protected abstract LocalDate parseDateLine(String line) throws ChatParseException;

    /** 메시지 줄이면 Message를, 아니면 null을 돌려준다. */
    protected abstract Message parseMessageLine(String line, LocalDate currentDate) throws ChatParseException;
}
