package talklens.search;

import java.util.ArrayList;
import java.util.List;

import talklens.model.ChatRoom;
import talklens.model.Message;

/** 대화방에서 조건에 맞는 메시지를 찾고, 찾은 메시지의 앞뒤 문맥을 보여준다. */
public class SearchEngine {

    public ArrayList<Message> search(ChatRoom room, SearchQuery query) {
        ArrayList<Message> results = new ArrayList<>();
        for (Message message : room.getMessages()) {
            if (query.matches(message)) {
                results.add(message);
            }
        }
        return results;
    }

    /**
     * target 메시지 앞뒤로 around개씩 함께 돌려준다.
     * 같은 시각에 같은 내용("엇")을 여러 번 보낼 수 있으므로 equals()가 아니라 객체 자체(==)로 위치를 찾는다.
     */
    public ArrayList<Message> context(ChatRoom room, Message target, int around) {
        List<Message> messages = room.getMessages();
        int index = -1;
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i) == target) {
                index = i;
                break;
            }
        }
        ArrayList<Message> result = new ArrayList<>();
        if (index < 0) {
            return result;
        }
        int start = Math.max(0, index - around);
        int end = Math.min(messages.size(), index + around + 1);
        result.addAll(messages.subList(start, end));
        return result;
    }
}
