package talklens.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 사용자가 저장해 둔 메시지 북마크.
 * 대화 파일을 다시 불러오지 않아도 볼 수 있도록 메시지 정보를 복사해서 가진다.
 */
public class Bookmark {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int PREVIEW_LENGTH = 40;

    private final int id;
    private final String roomName;
    private final String sender;
    private final LocalDateTime messageTime;
    private final String content;
    private String tag;
    private String memo;
    private final LocalDate createdAt;

    public Bookmark(int id, String roomName, String sender, LocalDateTime messageTime,
                    String content, String tag, String memo, LocalDate createdAt) {
        this.id = id;
        this.roomName = roomName;
        this.sender = sender;
        this.messageTime = messageTime;
        this.content = content;
        this.tag = tag;
        this.memo = memo;
        this.createdAt = createdAt;
    }

    /** 같은 대화방의 같은 메시지를 가리키는지 확인한다. (중복 북마크 방지) */
    public boolean isSameMessage(String otherRoomName, Message message) {
        return roomName.equals(otherRoomName)
                && sender.equals(message.getSender())
                && messageTime.equals(message.getTime())
                && content.equals(message.getContent());
    }

    public int getId() {
        return id;
    }

    public String getRoomName() {
        return roomName;
    }

    public String getSender() {
        return sender;
    }

    public LocalDateTime getMessageTime() {
        return messageTime;
    }

    public String getMessageTimeText() {
        return messageTime.format(TIME);
    }

    public String getContent() {
        return content;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String getMemo() {
        return memo;
    }

    public void setMemo(String memo) {
        this.memo = memo;
    }

    public LocalDate getCreatedAt() {
        return createdAt;
    }

    /** 북마크 목록(JList)에 보이는 한 줄 */
    @Override
    public String toString() {
        String oneLine = content.replace("\n", " / ");
        String preview = oneLine.length() > PREVIEW_LENGTH ? oneLine.substring(0, PREVIEW_LENGTH) + "…" : oneLine;
        return "[" + tag + "] " + sender + " · " + getMessageTimeText() + "  " + preview;
    }
}
