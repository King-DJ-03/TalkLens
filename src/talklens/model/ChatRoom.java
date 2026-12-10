package talklens.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 불러온 대화방 하나. 메시지를 시간 순서대로 보관한다. */
public class ChatRoom {
    private final String name;
    private final ArrayList<Message> messages = new ArrayList<>();
    private final LinkedHashSet<String> participants = new LinkedHashSet<>(); // 처음 등장한 순서 유지, 중복 없음

    public ChatRoom(String name) {
        this.name = (name == null || name.isBlank()) ? "이름 없는 대화방" : name;
    }

    public void addMessage(Message message) {
        messages.add(message);
        participants.add(message.getSender());
    }

    /**
     * 별명 병합 규칙을 적용한 새 대화방을 만든다.
     * 예: {"민수(휴학)" → "민수"} 이면 "민수(휴학)"이 보낸 메시지를 "민수"가 보낸 것으로 합친다.
     */
    public ChatRoom withAliases(Map<String, String> aliases) {
        ChatRoom merged = new ChatRoom(name);
        for (Message message : messages) {
            String realName = aliases.get(message.getSender());
            merged.addMessage(realName == null ? message : message.withSender(realName));
        }
        return merged;
    }

    public String getName() {
        return name;
    }

    public List<Message> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    public Set<String> getParticipants() {
        return Collections.unmodifiableSet(participants);
    }

    public int getMessageCount() {
        return messages.size();
    }

    public boolean isEmpty() {
        return messages.isEmpty();
    }

    /** 첫 메시지 시각. 메시지가 없으면 null */
    public LocalDateTime getFirstTime() {
        return isEmpty() ? null : messages.get(0).getTime();
    }

    /** 마지막 메시지 시각. 메시지가 없으면 null */
    public LocalDateTime getLastTime() {
        return isEmpty() ? null : messages.get(messages.size() - 1).getTime();
    }
}
