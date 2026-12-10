package talklens.parser;

import java.util.List;

import talklens.exception.UnsupportedFormatException;

/** 파일 앞부분을 보고 알맞은 파서를 고른다. */
public class ParserFactory {
    private static final int HEAD_LINE_COUNT = 30;

    private final List<ChatParser> parsers = List.of(
            new PcChatParser(),
            new AndroidChatParser(),
            new IosChatParser());

    public ChatParser detect(List<String> lines) throws UnsupportedFormatException {
        List<String> head = lines.subList(0, Math.min(HEAD_LINE_COUNT, lines.size()));
        for (ChatParser parser : parsers) {
            if (parser.supports(head)) {
                return parser;
            }
        }
        throw new UnsupportedFormatException(
                "지원하지 않는 형식입니다. 카카오톡 '대화 내보내기'로 저장한 TXT 파일인지 확인하세요.");
    }
}
