package talklens.analyzer.award;

import talklens.analyzer.FrequencyCounter;
import talklens.model.ChatRoom;
import talklens.model.Message;

/** ㅋㅋ 장인: ㅋ, ㅎ 글자를 가장 많이 쓴 사람 */
public class LaughAward extends Award {

    public LaughAward() {
        super("ㅋㅋ 장인", "ㅋ·ㅎ를 가장 많이 친 사람", "자");
    }

    @Override
    protected FrequencyCounter<String> score(ChatRoom room) {
        FrequencyCounter<String> scores = new FrequencyCounter<>();
        for (Message message : room.getMessages()) {
            int laughs = 0;
            String content = message.getContent();
            for (int i = 0; i < content.length(); i++) {
                char c = content.charAt(i);
                if (c == 'ㅋ' || c == 'ㅎ') {
                    laughs++;
                }
            }
            if (laughs > 0) {
                scores.add(message.getSender(), laughs);
            }
        }
        return scores;
    }
}
