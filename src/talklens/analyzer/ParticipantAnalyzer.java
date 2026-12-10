package talklens.analyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

import talklens.model.ChatRoom;
import talklens.model.Message;

/** 참여자별 메시지 수, 글자 수, 지분을 계산한다. 메시지가 많은 순서로 돌려준다. */
public class ParticipantAnalyzer implements Analyzer<ArrayList<ParticipantStat>> {

    @Override
    public String getTitle() {
        return "참여자 통계";
    }

    @Override
    public ArrayList<ParticipantStat> analyze(ChatRoom room) {
        HashMap<String, ParticipantStat> byName = new HashMap<>();
        for (Message message : room.getMessages()) {
            ParticipantStat stat = byName.get(message.getSender());
            if (stat == null) {
                stat = new ParticipantStat(message.getSender());
                byName.put(message.getSender(), stat);
            }
            stat.add(message);
        }

        int total = room.getMessageCount();
        ArrayList<ParticipantStat> stats = new ArrayList<>(byName.values());
        for (ParticipantStat stat : stats) {
            stat.setShare(total == 0 ? 0.0 : (double) stat.getMessageCount() / total);
        }
        // 익명 클래스로 정렬 기준 지정: 메시지 수 내림차순, 같으면 이름 순
        Collections.sort(stats, new Comparator<ParticipantStat>() {
            @Override
            public int compare(ParticipantStat a, ParticipantStat b) {
                if (a.getMessageCount() != b.getMessageCount()) {
                    return b.getMessageCount() - a.getMessageCount();
                }
                return a.getName().compareTo(b.getName());
            }
        });
        return stats;
    }
}
