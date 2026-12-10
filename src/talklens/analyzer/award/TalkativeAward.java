package talklens.analyzer.award;

import talklens.analyzer.FrequencyCounter;
import talklens.model.ChatRoom;
import talklens.model.Message;
import talklens.model.MessageType;

/** 수다왕: 글자를 가장 많이 쓴 사람 (메시지 수가 아니라 글자 수 기준) */
public class TalkativeAward extends Award {

    public TalkativeAward() {
        super("수다왕", "글자를 가장 많이 쓴 사람", "자");
    }

    @Override
    protected FrequencyCounter<String> score(ChatRoom room) {
        FrequencyCounter<String> scores = new FrequencyCounter<>();
        for (Message message : room.getMessages()) {
            if (message.getType() == MessageType.TEXT) {
                scores.add(message.getSender(), message.getContent().length());
            }
        }
        return scores;
    }
}
