package talklens.parser;

import java.time.LocalDate;
import java.util.List;

import talklens.model.Message;

/**
 * 안드로이드 카카오톡 "대화 내보내기" 형식.
 *
 * 예상 형식 (실제 파일로 반드시 확인할 것):
 * <pre>
 * 2026년 12월 6일 오후 3:14
 * 2026년 12월 6일 오후 3:15, 민수 : 오늘 저녁 뭐 먹지
 * </pre>
 *
 * TODO(4단계): 안드로이드에서 내보낸 파일을 보고 정규식을 만든 뒤 아래 메소드를 채우기.
 * 구현 전까지는 supports()가 false라서 이 파서가 선택되지 않는다.
 */
public class AndroidChatParser extends AbstractChatParser {

    @Override
    public String getFormatName() {
        return "안드로이드";
    }

    @Override
    public boolean supports(List<String> headLines) {
        return false; // TODO
    }

    @Override
    protected int countHeaderLines(List<String> lines) {
        return 0; // TODO
    }

    @Override
    protected String extractRoomName(List<String> lines) {
        return null; // TODO
    }

    @Override
    protected LocalDate parseDateLine(String line) {
        return null; // TODO
    }

    @Override
    protected Message parseMessageLine(String line, LocalDate currentDate) {
        return null; // TODO
    }
}
