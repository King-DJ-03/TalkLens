package talklens.service;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;

import talklens.exception.DataNotFoundException;
import talklens.exception.InvalidInputException;
import talklens.model.Bookmark;
import talklens.model.Message;
import talklens.storage.BookmarkRepository;

/**
 * 북마크 추가·조회·수정·삭제(CRUD)를 담당한다.
 * 바뀔 때마다 파일에 바로 저장하고, 저장에 실패하면 메모리의 변경도 되돌린다.
 */
public class BookmarkManager {
    public static final int MAX_TAG_LENGTH = 20;
    public static final int MAX_MEMO_LENGTH = 200;
    public static final String DEFAULT_TAG = "기타";

    private final BookmarkRepository repository;
    private final ArrayList<Bookmark> bookmarks = new ArrayList<>();
    private final ArrayList<DataChangeListener> listeners = new ArrayList<>();
    private int nextId = 1;

    public BookmarkManager(BookmarkRepository repository) {
        this.repository = repository;
    }

    public void load() throws IOException {
        bookmarks.clear();
        bookmarks.addAll(repository.loadAll());
        nextId = 1;
        for (Bookmark b : bookmarks) {
            nextId = Math.max(nextId, b.getId() + 1);
        }
        notifyListeners();
    }

    /** Create */
    public Bookmark add(String roomName, Message message, String tag, String memo)
            throws InvalidInputException, IOException {
        String cleanTag = validateTag(tag);
        String cleanMemo = validateMemo(memo);
        for (Bookmark b : bookmarks) {
            if (b.isSameMessage(roomName, message)) {
                throw new InvalidInputException("이미 북마크한 메시지입니다. (태그: " + b.getTag() + ")");
            }
        }
        Bookmark bookmark = new Bookmark(nextId, roomName, message.getSender(), message.getTime(),
                message.getContent(), cleanTag, cleanMemo, LocalDate.now());
        bookmarks.add(bookmark);
        try {
            repository.saveAll(bookmarks);
        } catch (IOException e) {
            bookmarks.remove(bookmark); // 저장 실패 → 되돌리기
            throw e;
        }
        nextId++;
        notifyListeners();
        return bookmark;
    }

    /** Read */
    public Bookmark find(int id) throws DataNotFoundException {
        for (Bookmark b : bookmarks) {
            if (b.getId() == id) {
                return b;
            }
        }
        throw new DataNotFoundException(id + "번 북마크가 없습니다.");
    }

    /** Update */
    public void update(int id, String tag, String memo)
            throws DataNotFoundException, InvalidInputException, IOException {
        Bookmark bookmark = find(id);
        String cleanTag = validateTag(tag);
        String cleanMemo = validateMemo(memo);
        String oldTag = bookmark.getTag();
        String oldMemo = bookmark.getMemo();
        bookmark.setTag(cleanTag);
        bookmark.setMemo(cleanMemo);
        try {
            repository.saveAll(bookmarks);
        } catch (IOException e) {
            bookmark.setTag(oldTag);
            bookmark.setMemo(oldMemo);
            throw e;
        }
        notifyListeners();
    }

    /** Delete: Iterator로 순회하면서 안전하게 삭제한다. (7장 Iterator) */
    public void delete(int id) throws DataNotFoundException, IOException {
        Iterator<Bookmark> it = bookmarks.iterator();
        int index = 0;
        while (it.hasNext()) {
            Bookmark b = it.next();
            if (b.getId() == id) {
                it.remove();
                try {
                    repository.saveAll(bookmarks);
                } catch (IOException e) {
                    bookmarks.add(index, b);
                    throw e;
                }
                notifyListeners();
                return;
            }
            index++;
        }
        throw new DataNotFoundException(id + "번 북마크가 없습니다.");
    }

    public ArrayList<Bookmark> getAll() {
        return new ArrayList<>(bookmarks);
    }

    /** tag가 null이면 전체 */
    public ArrayList<Bookmark> getByTag(String tag) {
        ArrayList<Bookmark> result = new ArrayList<>();
        for (Bookmark b : bookmarks) {
            if (tag == null || b.getTag().equals(tag)) {
                result.add(b);
            }
        }
        return result;
    }

    /** 사용 중인 태그 목록 (중복 없이, 가나다순) */
    public ArrayList<String> getTags() {
        HashSet<String> unique = new HashSet<>();
        for (Bookmark b : bookmarks) {
            unique.add(b.getTag());
        }
        ArrayList<String> tags = new ArrayList<>(unique);
        Collections.sort(tags);
        return tags;
    }

    public int size() {
        return bookmarks.size();
    }

    public List<String> getWarnings() {
        return repository.getWarnings();
    }

    public void addListener(DataChangeListener listener) {
        listeners.add(listener);
    }

    private void notifyListeners() {
        for (DataChangeListener listener : listeners) {
            listener.dataChanged();
        }
    }

    private static String validateTag(String tag) throws InvalidInputException {
        String clean = tag == null ? "" : tag.strip();
        if (clean.isEmpty()) {
            return DEFAULT_TAG;
        }
        if (clean.length() > MAX_TAG_LENGTH) {
            throw new InvalidInputException("태그는 " + MAX_TAG_LENGTH + "자 이하로 입력하세요.");
        }
        return clean;
    }

    private static String validateMemo(String memo) throws InvalidInputException {
        String clean = memo == null ? "" : memo.strip();
        if (clean.length() > MAX_MEMO_LENGTH) {
            throw new InvalidInputException("메모는 " + MAX_MEMO_LENGTH + "자 이하로 입력하세요. (현재 " + clean.length() + "자)");
        }
        return clean;
    }
}
