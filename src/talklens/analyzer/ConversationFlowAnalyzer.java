package talklens.analyzer;

import java.time.temporal.ChronoUnit;

import talklens.model.ChatRoom;
import talklens.model.Message;

/**
 * 대화 흐름 분석.
 * - 앞 메시지와 gapMinutes분 이상 떨어져 있으면 "새 대화"가 시작된 것으로 보고, 그 메시지를 보낸 사람을 대화 시작자로 센다.
 * - 같은 대화 안에서 다른 사람 메시지 바로 다음에 보낸 메시지는 "답장"으로 보고, 걸린 시간을 모아 평균을 낸다.
 */
public class ConversationFlowAnalyzer implements Analyzer<ConversationFlow> {
    public static final int MIN_GAP = 1;
    public static final int MAX_GAP = 24 * 60;

    private final int gapMinutes;

    public ConversationFlowAnalyzer(int gapMinutes) {
        if (gapMinutes < MIN_GAP || gapMinutes > MAX_GAP) {
            throw new IllegalArgumentException("대화 간격은 " + MIN_GAP + "~" + MAX_GAP + "분 사이여야 합니다.");
        }
        this.gapMinutes = gapMinutes;
    }

    @Override
    public String getTitle() {
        return "대화 흐름";
    }

    @Override
    public ConversationFlow analyze(ChatRoom room) {
        ConversationFlow flow = new ConversationFlow(gapMinutes);
        Message previous = null;
        for (Message current : room.getMessages()) {
            if (previous == null) {
                flow.startConversation(current.getSender());
            } else {
                long minutes = ChronoUnit.MINUTES.between(previous.getTime(), current.getTime());
                if (minutes >= gapMinutes) {
                    flow.startConversation(current.getSender());
                } else if (!previous.getSender().equals(current.getSender())) {
                    flow.addReply(current.getSender(), minutes);
                }
            }
            previous = current;
        }
        return flow;
    }
}
