package talklens.analyzer.award;

import java.util.ArrayList;

import talklens.analyzer.Analyzer;
import talklens.model.ChatRoom;

/**
 * 모든 어워드를 한 번에 계산한다.
 * 서로 다른 상 객체들을 Award 타입(업캐스팅) 하나의 리스트에 담고,
 * 같은 evaluate() 호출로 각자 다른 score()가 실행되게 한다. (동적 바인딩, 다형성)
 */
public class AwardAnalyzer implements Analyzer<ArrayList<AwardResult>> {
    public static final int DEFAULT_GAP_MINUTES = 30;

    private final ArrayList<Award> awards = new ArrayList<>();

    public AwardAnalyzer() {
        awards.add(new TalkativeAward());
        awards.add(new NightOwlAward());
        awards.add(new LaughAward());
        awards.add(new PhotoAward());
        awards.add(new LinkAward());
        awards.add(new StarterAward(DEFAULT_GAP_MINUTES));
        awards.add(new QuickReplyAward(DEFAULT_GAP_MINUTES));
    }

    @Override
    public String getTitle() {
        return "단톡방 어워드";
    }

    @Override
    public ArrayList<AwardResult> analyze(ChatRoom room) {
        ArrayList<AwardResult> results = new ArrayList<>();
        for (Award award : awards) {
            results.add(award.evaluate(room));
        }
        return results;
    }
}
