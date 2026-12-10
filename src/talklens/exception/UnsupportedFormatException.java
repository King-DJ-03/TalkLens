package talklens.exception;

/** 카카오톡 대화 내보내기 형식이 아닌 파일을 불러왔을 때 발생한다. */
public class UnsupportedFormatException extends Exception {
    private static final long serialVersionUID = 1L;

    public UnsupportedFormatException(String message) {
        super(message);
    }
}
