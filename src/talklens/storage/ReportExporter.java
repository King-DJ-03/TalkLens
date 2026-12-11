package talklens.storage;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import talklens.analyzer.ConversationFlow;
import talklens.analyzer.ConversationFlowAnalyzer;
import talklens.analyzer.FrequencyCounter;
import talklens.analyzer.ParticipantAnalyzer;
import talklens.analyzer.ParticipantStat;
import talklens.analyzer.TimeActivity;
import talklens.analyzer.TimeActivityAnalyzer;
import talklens.analyzer.Tokenizer;
import talklens.analyzer.WordFrequencyAnalyzer;
import talklens.analyzer.award.AwardAnalyzer;
import talklens.analyzer.award.AwardResult;
import talklens.model.ChatRoom;
import talklens.util.Text;
import talklens.util.TextFiles;

/**
 * 분석 결과를 TXT 리포트로 저장한다. 문자열은 StringBuffer로 이어 붙인다. (6장)
 * 익명 모드에서는 참여자 이름을 "참여자 A, B…"로 바꾸고, 이름이 들어간 단어는 단어 순위에서 뺀다.
 */
public class ReportExporter {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int TOP_WORDS = 10;
    private static final String LINE = "==================================================";

    public File export(ChatRoom room, Set<String> stopwords, File target, boolean anonymous) throws IOException {
        return export(room, stopwords, target, anonymous, new HashSet<String>());
    }

    /**
     * otherNames: 병합 전 이름, 별명 규칙에 들어간 이름처럼 대화방 참여자 목록에는 없지만
     * 익명 보고서에서 함께 가려야 하는 이름들.
     */
    public File export(ChatRoom room, Set<String> stopwords, File target, boolean anonymous, Set<String> otherNames) throws IOException {
        TextFiles.writeString(target, build(room, stopwords, anonymous, otherNames));
        return target;
    }

    /** 리포트 내용을 만든다. (파일 저장과 분리해서 테스트하기 쉽게 함) */
    public String build(ChatRoom room, Set<String> stopwords, boolean anonymous) {
        return build(room, stopwords, anonymous, new HashSet<String>());
    }

    public String build(ChatRoom room, Set<String> stopwords, boolean anonymous, Set<String> otherNames) {
        ArrayList<ParticipantStat> stats = new ParticipantAnalyzer().analyze(room);
        HashMap<String, String> names = makeNameMap(stats, anonymous);
        HashSet<String> hiddenNames = new HashSet<>(names.keySet());
        hiddenNames.addAll(otherNames);
        for (String name : new ArrayList<>(hiddenNames)) {
            hiddenNames.add(name.replaceAll("\\s*\\(.*\\)$", "")); // "민수(폰)" → "민수"
        }
        hiddenNames.remove("");
        StringBuffer sb = new StringBuffer();

        sb.append(LINE).append('\n');
        sb.append(" TalkLens 대화 분석 리포트\n");
        sb.append(LINE).append('\n');
        sb.append("대화방   : ").append(anonymous ? "(익명)" : room.getName()).append('\n');
        if (!room.isEmpty()) {
            sb.append("기간     : ").append(room.getFirstTime().format(DATE_TIME))
              .append(" ~ ").append(room.getLastTime().format(DATE_TIME)).append('\n');
        }
        sb.append("메시지   : ").append(room.getMessageCount()).append("개 / 참여자 ")
          .append(stats.size()).append("명\n");
        sb.append("작성 시각: ").append(LocalDateTime.now().format(DATE_TIME)).append('\n');
        if (anonymous) {
            sb.append("※ 익명 모드: 참여자 이름을 가렸고, 이름이 들어간 단어는 단어 순위에서 뺐습니다.\n");
        }

        sb.append("\n[참여자 통계]\n");
        sb.append(Text.padRight("이름", 12)).append(Text.padLeft("메시지", 8))
          .append(Text.padLeft("지분", 8)).append(Text.padLeft("글자", 8)).append(Text.padLeft("사진", 6)).append('\n');
        for (ParticipantStat s : stats) {
            sb.append(Text.padRight(names.get(s.getName()), 12))
              .append(Text.padLeft(String.valueOf(s.getMessageCount()), 8))
              .append(Text.padLeft(String.format("%.1f%%", s.getShare() * 100), 8))
              .append(Text.padLeft(String.valueOf(s.getCharCount()), 8))
              .append(Text.padLeft(String.valueOf(s.getPhotoCount()), 6)).append('\n');
        }

        sb.append("\n[자주 쓴 단어 TOP ").append(TOP_WORDS).append("]\n");
        FrequencyCounter<String> words = new WordFrequencyAnalyzer(new Tokenizer(), stopwords, null).analyze(room);
        int rank = 0;
        for (FrequencyCounter.Entry<String> entry : words.top(words.size())) {
            if (anonymous && containsName(entry.getKey(), hiddenNames)) {
                continue;
            }
            rank++;
            sb.append(String.format("%2d. ", rank)).append(entry.getKey()).append(" (").append(entry.getCount()).append("회)\n");
            if (rank == TOP_WORDS) {
                break;
            }
        }
        if (rank == 0) {
            sb.append("(단어 없음)\n");
        }

        TimeActivity time = new TimeActivityAnalyzer().analyze(room);
        sb.append("\n[시간 패턴]\n");
        if (time.getPeakHour() >= 0) {
            sb.append("가장 활발한 시간: ").append(time.getPeakHour()).append("시대 (")
              .append(time.getHourCount(time.getPeakHour())).append("개)\n");
            sb.append("가장 활발한 요일: ").append(TimeActivity.WEEKDAY_NAMES[time.getPeakWeekday()]).append("요일\n");
            sb.append("가장 뜨거웠던 날: ");
            List<FrequencyCounter.Entry<LocalDate>> days = time.getBusiestDays(3);
            for (int i = 0; i < days.size(); i++) {
                sb.append(i == 0 ? "" : ", ").append(days.get(i).getKey()).append(" (").append(days.get(i).getCount()).append("개)");
            }
            sb.append('\n');
        }

        ConversationFlow flow = new ConversationFlowAnalyzer(AwardAnalyzer.DEFAULT_GAP_MINUTES).analyze(room);
        sb.append("\n[대화 흐름] (").append(flow.getGapMinutes()).append("분 이상 조용하면 새 대화)\n");
        sb.append("대화 수: ").append(flow.getConversationCount()).append("번\n");
        for (FrequencyCounter.Entry<String> e : flow.getStarters().top(flow.getStarters().size())) {
            sb.append("  ").append(Text.padRight(names.get(e.getKey()), 12)).append("대화 시작 ").append(e.getCount()).append("번");
            double avg = flow.getAverageReplyMinutes(e.getKey());
            if (avg >= 0) {
                sb.append(String.format(", 평균 답장 %.1f분", avg));
            }
            sb.append('\n');
        }

        sb.append("\n[단톡방 어워드]\n");
        for (AwardResult result : new AwardAnalyzer().analyze(room)) {
            sb.append("  ").append(Text.padRight(result.getAward().getTitle(), 12));
            if (result.hasWinner()) {
                sb.append(names.get(result.getWinner())).append(" (").append(result.getScoreText()).append(")");
            } else {
                sb.append("후보 없음");
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /** 실제 이름 → 보여줄 이름. 익명 모드면 메시지가 많은 순서대로 참여자 A, B, C… */
    private HashMap<String, String> makeNameMap(List<ParticipantStat> stats, boolean anonymous) {
        HashMap<String, String> names = new HashMap<>();
        for (int i = 0; i < stats.size(); i++) {
            String real = stats.get(i).getName();
            names.put(real, anonymous ? "참여자 " + anonymousLabel(i) : real);
        }
        return names;
    }

    /** 0 → A, 25 → Z, 26 → AA */
    private static String anonymousLabel(int index) {
        StringBuffer label = new StringBuffer();
        int n = index;
        do {
            label.insert(0, (char) ('A' + n % 26));
            n = n / 26 - 1;
        } while (n >= 0);
        return label.toString();
    }

    private static boolean containsName(String word, Set<String> realNames) {
        for (String name : realNames) {
            if (word.contains(name.toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}
