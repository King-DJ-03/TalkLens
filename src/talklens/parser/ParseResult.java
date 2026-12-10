package talklens.parser;

import java.util.Collections;
import java.util.List;

import talklens.model.ChatRoom;

/** 파싱 결과: 대화방과 함께, 읽지 못한 줄 번호, 건너뛴 시스템 메시지 수, 삭제 알림 수를 담는다. */
public class ParseResult {
    private final ChatRoom room;
    private final String formatName;
    private final List<Integer> failedLineNumbers;
    private final int systemLineCount;
    private final int deletedNoticeCount;

    public ParseResult(ChatRoom room, String formatName, List<Integer> failedLineNumbers,
                       int systemLineCount, int deletedNoticeCount) {
        this.room = room;
        this.formatName = formatName;
        this.failedLineNumbers = List.copyOf(failedLineNumbers);
        this.systemLineCount = systemLineCount;
        this.deletedNoticeCount = deletedNoticeCount;
    }

    /** "메시지가 삭제되었습니다." 알림 수 (누가 삭제했는지는 파일에 남지 않는다) */
    public int getDeletedNoticeCount() {
        return deletedNoticeCount;
    }

    public ChatRoom getRoom() {
        return room;
    }

    public String getFormatName() {
        return formatName;
    }

    public List<Integer> getFailedLineNumbers() {
        return Collections.unmodifiableList(failedLineNumbers);
    }

    public int getSystemLineCount() {
        return systemLineCount;
    }
}
