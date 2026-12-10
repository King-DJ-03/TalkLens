package talklens.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * 대화 메시지 한 개.
 * 여러 줄짜리 메시지는 파일에서 다음 줄로 이어지므로, 파싱하는 동안 내용을 이어 붙일 수 있게 했다.
 */
public class Message {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final LocalDateTime time;
    private final String sender;
    private String content;
    private MessageType type;

    public Message(LocalDateTime time, String sender, String content) {
        if (time == null || sender == null) {
            throw new IllegalArgumentException("메시지의 시간과 보낸 사람은 비어 있을 수 없습니다.");
        }
        this.time = time;
        this.sender = sender;
        this.content = content == null ? "" : content;
        this.type = MessageType.classify(this.content);
    }

    /** 다음 줄로 이어지는 내용을 붙인다. */
    public void appendLine(String line) {
        content = content + "\n" + line;
        type = MessageType.classify(content);
    }

    /** 별명 병합에 사용: 보낸 사람만 바꾼 복사본을 만든다. */
    public Message withSender(String newSender) {
        return new Message(time, newSender, content);
    }

    public LocalDateTime getTime() {
        return time;
    }

    public String getTimeText() {
        return time.format(FORMAT);
    }

    public String getSender() {
        return sender;
    }

    public String getContent() {
        return content;
    }

    public MessageType getType() {
        return type;
    }

    /** 사진 메시지면 사진 장 수("사진 3장" → 3), 아니면 0 */
    public int getPhotoCount() {
        if (type != MessageType.PHOTO) {
            return 0;
        }
        String text = content.strip();
        if (text.startsWith("사진 ") && text.endsWith("장")) {
            try {
                return Integer.parseInt(text.substring(3, text.length() - 1));
            } catch (NumberFormatException e) {
                return 1;
            }
        }
        return 1;
    }

    /** 목록에 한 줄로 보여주기 위한 문자열 (Object.toString() 오버라이딩) */
    @Override
    public String toString() {
        return "[" + getTimeText() + "] " + sender + ": " + content.replace("\n", " / ");
    }

    /** 시간, 보낸 사람, 내용이 모두 같으면 같은 메시지로 본다. (Object.equals() 오버라이딩) */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Message)) {
            return false;
        }
        Message other = (Message) obj;
        return time.equals(other.time) && sender.equals(other.sender) && content.equals(other.content);
    }

    @Override
    public int hashCode() {
        return Objects.hash(time, sender, content);
    }
}
