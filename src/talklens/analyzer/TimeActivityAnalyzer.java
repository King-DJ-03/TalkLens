package talklens.analyzer;

import talklens.model.ChatRoom;
import talklens.model.Message;

/** 시간대별(0~23시), 요일별, 날짜별 메시지 수를 센다. */
public class TimeActivityAnalyzer implements Analyzer<TimeActivity> {

    @Override
    public String getTitle() {
        return "시간 패턴";
    }

    @Override
    public TimeActivity analyze(ChatRoom room) {
        TimeActivity activity = new TimeActivity();
        for (Message message : room.getMessages()) {
            activity.add(message);
        }
        return activity;
    }
}
