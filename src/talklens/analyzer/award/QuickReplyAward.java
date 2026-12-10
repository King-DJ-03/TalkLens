package talklens.analyzer.award;

import talklens.analyzer.ConversationFlow;
import talklens.analyzer.ConversationFlowAnalyzer;
import talklens.analyzer.FrequencyCounter;
import talklens.model.ChatRoom;

/**
 * 답장 번개: 다른 사람 말에 평균적으로 가장 빨리 답한 사람.
 * 점수가 "낮을수록" 좋으므로 isLowerBetter()를 오버라이딩한다.
 */
public class QuickReplyAward extends Award {
    private static final int MIN_REPLIES = 3; // 답장이 너무 적으면 평균이 의미 없으므로 제외
    private final int gapMinutes;

    public QuickReplyAward(int gapMinutes) {
        super("답장 번개", "평균 답장 시간이 가장 짧은 사람 (답장 " + MIN_REPLIES + "번 이상)", "초");
        this.gapMinutes = gapMinutes;
    }

    @Override
    protected FrequencyCounter<String> score(ChatRoom room) {
        ConversationFlow flow = new ConversationFlowAnalyzer(gapMinutes).analyze(room);
        FrequencyCounter<String> scores = new FrequencyCounter<>();
        for (String name : flow.getRepliers()) {
            if (flow.getReplyCount(name) >= MIN_REPLIES) {
                // 분 단위로 반올림하면 1.57분과 1.63분이 둘 다 2분이 되어 동점 처리되므로 초 단위로 센다
                scores.add(name, (int) Math.round(flow.getAverageReplyMinutes(name) * 60));
            }
        }
        return scores;
    }

    @Override
    protected boolean isLowerBetter() {
        return true;
    }

    @Override
    protected int minimumScore() {
        return 0; // 평균 0초(바로 답장)도 후보
    }
}
