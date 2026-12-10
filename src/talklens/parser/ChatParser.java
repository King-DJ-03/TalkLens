package talklens.parser;

import java.util.List;

/**
 * 대화 내보내기 파일 형식 하나를 담당하는 파서.
 * 새 형식을 지원하려면 이 인터페이스를 구현한 클래스를 만들어 ParserFactory에 등록하면 된다.
 */
public interface ChatParser {

    /** 화면에 보여줄 형식 이름. (예: "PC") */
    String getFormatName();

    /** 파일 앞부분 몇 줄을 보고 이 파서가 읽을 수 있는 형식인지 판단한다. */
    boolean supports(List<String> headLines);

    /** 파일 전체 줄을 읽어 대화방으로 만든다. */
    ParseResult parse(List<String> lines);
}
