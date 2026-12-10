package talklens.exception;

/** 존재하지 않는 북마크, 불용어, 별명 규칙을 수정·삭제하려 할 때 발생한다. */
public class DataNotFoundException extends Exception {
    private static final long serialVersionUID = 1L;

    public DataNotFoundException(String message) {
        super(message);
    }
}
