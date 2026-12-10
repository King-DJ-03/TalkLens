package talklens.analyzer.award;

import talklens.analyzer.FrequencyCounter;
import talklens.model.ChatRoom;
import talklens.model.Message;
import talklens.model.MessageType;

/** 정보통: 링크를 가장 많이 공유한 사람 */
public class LinkAward extends Award {

    public LinkAward() {
        super("정보통", "링크를 가장 많이 공유한 사람", "개");
    }

    @Override
    protected FrequencyCounter<String> score(ChatRoom room) {
        FrequencyCounter<String> scores = new FrequencyCounter<>();
        for (Message message : room.getMessages()) {
            if (message.getType() == MessageType.LINK) {
                scores.add(message.getSender());
            }
        }
        return scores;
    }
}
