package talklens.analyzer;

import talklens.model.ChatRoom;

/**
 * 대화방 하나를 분석해 결과 R을 만드는 분석기.
 * 새 분석을 추가하려면 이 인터페이스를 구현한 클래스를 하나 만들면 된다.
 */
public interface Analyzer<R> {

    String getTitle();

    R analyze(ChatRoom room);
}
