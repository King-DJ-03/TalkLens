package talklens.exception;

/** 대화 파일의 한 줄을 해석하지 못했을 때 발생한다. (예: 존재하지 않는 날짜, 잘못된 시각) */
public class ChatParseException extends Exception {
    private static final long serialVersionUID = 1L;

    public ChatParseException(String message) {
        super(message);
    }
}
