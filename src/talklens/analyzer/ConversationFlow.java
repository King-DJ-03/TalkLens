package talklens.analyzer;

import java.util.HashMap;
import java.util.Set;

/** 대화 흐름 분석 결과: 대화 수, 사람별 대화 시작 횟수, 사람별 평균 답장 시간 */
public class ConversationFlow {
    private final int gapMinutes;
    private int conversationCount;
    private final FrequencyCounter<String> starters = new FrequencyCounter<>();
    private final FrequencyCounter<String> replyCounts = new FrequencyCounter<>();
    private final HashMap<String, Long> replyMinutesSum = new HashMap<>();

    public ConversationFlow(int gapMinutes) {
        this.gapMinutes = gapMinutes;
    }

    void startConversation(String sender) {
        conversationCount++;
        starters.add(sender);
    }

    void addReply(String sender, long minutes) {
        replyCounts.add(sender);
        Long sum = replyMinutesSum.get(sender);
        replyMinutesSum.put(sender, sum == null ? minutes : sum + minutes);
    }

    public int getGapMinutes() {
        return gapMinutes;
    }

    public int getConversationCount() {
        return conversationCount;
    }

    public FrequencyCounter<String> getStarters() {
        return starters;
    }

    public int getReplyCount(String sender) {
        return replyCounts.get(sender);
    }

    public Set<String> getRepliers() {
        return replyCounts.keys();
    }

    /** 평균 답장 시간(분). 답장한 적이 없으면 -1 */
    public double getAverageReplyMinutes(String sender) {
        int count = replyCounts.get(sender);
        if (count == 0) {
            return -1;
        }
        return (double) replyMinutesSum.get(sender) / count;
    }
}
