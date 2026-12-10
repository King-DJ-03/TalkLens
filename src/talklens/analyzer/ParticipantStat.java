package talklens.analyzer;

import java.util.HashMap;

import talklens.model.Message;
import talklens.model.MessageType;

/** 참여자 한 명의 통계. */
public class ParticipantStat {
    private final String name;
    private int messageCount;
    private int charCount;
    private int photoCount;
    private final HashMap<MessageType, Integer> typeCounts = new HashMap<>();
    private double share;

    public ParticipantStat(String name) {
        this.name = name;
    }

    void add(Message message) {
        messageCount++;
        Integer count = typeCounts.get(message.getType());
        typeCounts.put(message.getType(), count == null ? 1 : count + 1);
        photoCount += message.getPhotoCount();
        if (message.getType() == MessageType.TEXT || message.getType() == MessageType.LINK) {
            charCount += message.getContent().length();
        }
    }

    void setShare(double share) {
        this.share = share;
    }

    public String getName() {
        return name;
    }

    public int getMessageCount() {
        return messageCount;
    }

    public int getCharCount() {
        return charCount;
    }

    /** "사진 3장"은 3장으로 센다. */
    public int getPhotoCount() {
        return photoCount;
    }

    public int getTypeCount(MessageType type) {
        Integer count = typeCounts.get(type);
        return count == null ? 0 : count;
    }

    /** 전체 메시지 중 이 사람이 보낸 비율 (0.0 ~ 1.0) */
    public double getShare() {
        return share;
    }
}
