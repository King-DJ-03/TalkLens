package talklens.service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

import talklens.exception.UnsupportedFormatException;
import talklens.model.ChatRoom;
import talklens.parser.ChatFileLoader;
import talklens.parser.ParseResult;
import talklens.storage.BookmarkRepository;
import talklens.storage.SettingsRepository;

/**
 * 프로그램 전체의 상태(불러온 대화, 북마크, 설정)를 한곳에서 관리한다.
 * 화면(ui 패키지)은 이 클래스를 통해서만 데이터에 접근하므로, 화면과 로직이 분리된다.
 *
 * 대화 파일은 별도 스레드에서 불러오고 화면은 이벤트 분배 스레드에서 읽으므로,
 * 대화 관련 필드를 읽고 쓰는 메소드는 synchronized로 동기화했다. (13장 스레드 동기화)
 */
public class Workspace {
    private final File dataDir;
    private final ChatFileLoader loader = new ChatFileLoader();
    private final BookmarkManager bookmarks;
    private final SettingsManager settings;

    private ParseResult lastResult; // 파일에서 읽은 그대로의 결과
    private ChatRoom room;          // 별명 병합 규칙을 적용한 대화방
    private File chatFile;

    public Workspace(File dataDir) {
        this.dataDir = dataDir;
        this.bookmarks = new BookmarkManager(new BookmarkRepository(new File(dataDir, "bookmarks.csv")));
        this.settings = new SettingsManager(new SettingsRepository(dataDir));
    }

    /** 저장해 둔 북마크와 설정을 불러온다. 문제가 있으면 경고 메시지 목록을 돌려준다. */
    public ArrayList<String> loadSavedData() {
        ArrayList<String> warnings = new ArrayList<>();
        try {
            settings.load();
            warnings.addAll(settings.getWarnings());
        } catch (IOException e) {
            warnings.add("설정 파일을 읽지 못했습니다: " + e.getMessage());
        }
        try {
            bookmarks.load();
            warnings.addAll(bookmarks.getWarnings());
        } catch (IOException e) {
            warnings.add("북마크 파일을 읽지 못했습니다: " + e.getMessage());
        }
        return warnings;
    }

    public synchronized ParseResult loadChat(File file) throws IOException, UnsupportedFormatException {
        ParseResult result = loader.load(file); // 실패하면 예외가 나가고, 이전 대화는 그대로 남는다
        lastResult = result;
        chatFile = file;
        room = result.getRoom().withAliases(settings.getAliases());
        return result;
    }

    /** 별명 규칙이 바뀌었을 때 다시 적용한다. */
    public synchronized void reapplyAliases() {
        if (lastResult != null) {
            room = lastResult.getRoom().withAliases(settings.getAliases());
        }
    }

    public synchronized boolean hasRoom() {
        return room != null;
    }

    /** 별명 병합을 적용한 현재 대화방. 불러온 대화가 없으면 null */
    public synchronized ChatRoom getRoom() {
        return room;
    }

    public synchronized ParseResult getLastResult() {
        return lastResult;
    }

    public synchronized File getChatFile() {
        return chatFile;
    }

    public BookmarkManager getBookmarks() {
        return bookmarks;
    }

    public SettingsManager getSettings() {
        return settings;
    }

    public File getDataDir() {
        return dataDir;
    }
}
