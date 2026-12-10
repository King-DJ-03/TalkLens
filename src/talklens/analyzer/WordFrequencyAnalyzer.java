package talklens.analyzer;

import java.util.Set;

import talklens.model.ChatRoom;
import talklens.model.Message;
import talklens.model.MessageType;

/**
 * 단어 빈도를 센다. sender가 null이면 전체, 아니면 그 사람의 메시지만 센다.
 * 불용어(의미 없는 단어) 목록에 있는 단어는 제외한다.
 */
public class WordFrequencyAnalyzer implements Analyzer<FrequencyCounter<String>> {
    private final Tokenizer tokenizer;
    private final Set<String> stopwords;
    private final String sender;

    public WordFrequencyAnalyzer(Tokenizer tokenizer, Set<String> stopwords, String sender) {
        this.tokenizer = tokenizer;
        this.stopwords = stopwords;
        this.sender = sender;
    }

    @Override
    public String getTitle() {
        return sender == null ? "단어 순위" : sender + "의 단어 순위";
    }

    @Override
    public FrequencyCounter<String> analyze(ChatRoom room) {
        FrequencyCounter<String> counter = new FrequencyCounter<>();
        for (Message message : room.getMessages()) {
            if (sender != null && !sender.equals(message.getSender())) {
                continue;
            }
            if (message.getType() != MessageType.TEXT && message.getType() != MessageType.LINK) {
                continue; // "사진", "이모티콘" 같은 자리표시 글자는 단어가 아니다
            }
            for (String word : tokenizer.tokenize(message.getContent())) {
                if (!stopwords.contains(word)) {
                    counter.add(word);
                }
            }
        }
        return counter;
    }
}
