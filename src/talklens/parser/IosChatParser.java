package talklens.parser;

import java.time.LocalDate;
import java.util.List;

import talklens.model.Message;

/**
 * 아이폰 카카오톡 "대화 내보내기" 형식.
 *
 * 예상 형식 (실제 파일로 반드시 확인할 것):
 * <pre>
 * 2026년 12월 6일 토요일
 * 2026. 12. 6. 오후 3:15, 민수 : 오늘 저녁 뭐 먹지
 * </pre>
 *
 * TODO(4단계): 아이폰에서 내보낸 파일을 보고 정규식을 만든 뒤 아래 메소드를 채우기.
 * 구현 전까지는 supports()가 false라서 이 파서가 선택되지 않는다.
 */
public class IosChatParser extends AbstractChatParser {

    @Override
    public String getFormatName() {
        return "아이폰";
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
