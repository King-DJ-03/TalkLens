package talklens.analyzer.award;

import talklens.analyzer.FrequencyCounter;
import talklens.model.ChatRoom;
import talklens.model.Message;

/** 사진 작가: 사진을 가장 많이 보낸 사람 ("사진 3장"은 3장) */
public class PhotoAward extends Award {

    public PhotoAward() {
        super("사진 작가", "사진을 가장 많이 보낸 사람", "장");
    }

    @Override
    protected FrequencyCounter<String> score(ChatRoom room) {
        FrequencyCounter<String> scores = new FrequencyCounter<>();
        for (Message message : room.getMessages()) {
            int photos = message.getPhotoCount();
            if (photos > 0) {
                scores.add(message.getSender(), photos);
            }
        }
        return scores;
    }
}
