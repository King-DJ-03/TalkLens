package talklens.analyzer.award;

import talklens.analyzer.FrequencyCounter;
import talklens.model.ChatRoom;

/**
 * 단톡방 어워드의 공통 틀. (5장 추상 클래스)
 * 상마다 "점수를 매기는 방법"만 다르므로 score()를 추상 메소드로 두고, 각 상(서브 클래스)이 오버라이딩한다.
 * 수상자를 고르는 evaluate()는 모든 상이 같은 코드를 물려받아 쓴다.
 */
public abstract class Award {
    private final String title;
    private final String description;
    private final String unit;

    protected Award(String title, String description, String unit) {
        this.title = title;
        this.description = description;
        this.unit = unit;
    }

    /** 사람별 점수를 계산한다. */
    protected abstract FrequencyCounter<String> score(ChatRoom room);

    /** 점수가 낮을수록 좋은 상이면 true (예: 답장 시간). 필요한 상만 오버라이딩한다. */
    protected boolean isLowerBetter() {
        return false;
    }

    /** 수상 후보가 되기 위한 최소 점수 */
    protected int minimumScore() {
        return 1;
    }

    public AwardResult evaluate(ChatRoom room) {
        FrequencyCounter<String> scores = score(room);
        String winner = null;
        int best = 0;
        for (String name : scores.keys()) {
            int value = scores.get(name);
            if (value < minimumScore()) {
                continue;
            }
            boolean better = isLowerBetter() ? value < best : value > best;
            boolean tieWin = value == best && winner != null && name.compareTo(winner) < 0;
            if (winner == null || better || tieWin) {
                winner = name;
                best = value;
            }
        }
        return new AwardResult(this, winner, best);
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getUnit() {
        return unit;
    }
}
