package talklens.search;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import talklens.exception.InvalidInputException;
import talklens.model.Message;

/**
 * 검색 조건. 비어 있는 조건은 "조건 없음"으로 본다.
 * 예: keyword="맛집", from=2026-12-01 → 12월 1일 이후 "맛집"이 들어간 모든 메시지
 */
public class SearchQuery {
    /** STRICT: 2026-02-30 같은 없는 날짜를 2월 28일로 바꾸지 않고 오류로 처리 */
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final String keyword;
    private final String sender;
    private final LocalDate from;
    private final LocalDate to;

    public SearchQuery(String keyword, String sender, LocalDate from, LocalDate to) throws InvalidInputException {
        this.keyword = isBlank(keyword) ? null : keyword.strip().toLowerCase();
        this.sender = isBlank(sender) ? null : sender;
        this.from = from;
        this.to = to;
        if (this.keyword == null && this.sender == null && from == null && to == null) {
            throw new InvalidInputException("검색어, 보낸 사람, 기간 중 하나 이상을 입력하세요.");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidInputException("시작 날짜가 끝 날짜보다 늦습니다.");
        }
    }

    /** "2026-12-07" 형식의 글자를 날짜로 바꾼다. 비어 있으면 null(조건 없음). */
    public static LocalDate parseDate(String text, String fieldName) throws InvalidInputException {
        if (isBlank(text)) {
            return null;
        }
        try {
            return LocalDate.parse(text.strip(), DATE);
        } catch (DateTimeParseException e) {
            throw new InvalidInputException(fieldName + "는 2026-12-07처럼 연-월-일 형식의 실제 날짜로 입력하세요. (입력값: " + text.strip() + ")");
        }
    }

    public boolean matches(Message message) {
        if (keyword != null && !message.getContent().toLowerCase().contains(keyword)) {
            return false;
        }
        if (sender != null && !sender.equals(message.getSender())) {
            return false;
        }
        LocalDate date = message.getTime().toLocalDate();
        if (from != null && date.isBefore(from)) {
            return false;
        }
        return to == null || !date.isAfter(to);
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    public String getKeyword() {
        return keyword;
    }

    public String getSender() {
        return sender;
    }

    public LocalDate getFrom() {
        return from;
    }

    public LocalDate getTo() {
        return to;
    }
}
