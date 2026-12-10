package talklens.analyzer.award;

import talklens.analyzer.ConversationFlow;
import talklens.analyzer.ConversationFlowAnalyzer;
import talklens.analyzer.FrequencyCounter;
import talklens.model.ChatRoom;

/** 대화 개시자: 조용한 방에 먼저 말을 건 횟수가 가장 많은 사람 */
public class StarterAward extends Award {
    private final int gapMinutes;

    public StarterAward(int gapMinutes) {
        super("대화 개시자", gapMinutes + "분 넘게 조용한 방에 먼저 말을 건 횟수 1위", "번");
        this.gapMinutes = gapMinutes;
    }

    @Override
    protected FrequencyCounter<String> score(ChatRoom room) {
        ConversationFlow flow = new ConversationFlowAnalyzer(gapMinutes).analyze(room);
        return flow.getStarters();
    }
}
