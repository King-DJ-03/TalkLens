package talklens.exception;

/** 사용자가 메뉴 범위 밖의 숫자, 잘못된 날짜 등을 입력했을 때 발생한다. */
public class InvalidInputException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
