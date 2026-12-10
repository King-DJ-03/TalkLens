package talklens.analyzer.award;

/** 상 하나의 결과. 후보가 없으면 winner가 null이다. */
public class AwardResult {
    private final Award award;
    private final String winner;
    private final int score;

    public AwardResult(Award award, String winner, int score) {
        this.award = award;
        this.winner = winner;
        this.score = score;
    }

    public Award getAward() {
        return award;
    }

    public boolean hasWinner() {
        return winner != null;
    }

    public String getWinner() {
        return winner;
    }

    public int getScore() {
        return score;
    }

    public String getScoreText() {
        return score + award.getUnit();
    }

    @Override
    public String toString() {
        return award.getTitle() + ": " + (hasWinner() ? winner + " (" + getScoreText() + ")" : "후보 없음");
    }
}
