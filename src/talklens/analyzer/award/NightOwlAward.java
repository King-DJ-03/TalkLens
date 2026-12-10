package talklens.analyzer.award;

import talklens.analyzer.FrequencyCounter;
import talklens.model.ChatRoom;
import talklens.model.Message;

/** 새벽 요정: 새벽 0시~4시 59분에 보낸 메시지가 가장 많은 사람 */
public class NightOwlAward extends Award {
    private static final int DAWN_END_HOUR = 5;

    public NightOwlAward() {
        super("새벽 요정", "새벽 0~5시에 메시지를 가장 많이 보낸 사람", "개");
    }

    @Override
    protected FrequencyCounter<String> score(ChatRoom room) {
        FrequencyCounter<String> scores = new FrequencyCounter<>();
        for (Message message : room.getMessages()) {
            if (message.getTime().getHour() < DAWN_END_HOUR) {
                scores.add(message.getSender());
            }
        }
        return scores;
    }
}
