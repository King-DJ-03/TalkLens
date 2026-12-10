package talklens.storage;

import java.io.File;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import talklens.model.Bookmark;
import talklens.util.CsvUtil;
import talklens.util.TextFiles;

/**
 * 북마크를 CSV 파일(data/bookmarks.csv)에 저장하고 불러온다.
 * 손상된 줄은 건너뛰고 경고로 남겨서, 파일 일부가 망가져도 나머지 북마크는 살린다.
 */
public class BookmarkRepository {
    private static final String HEADER = "id,roomName,sender,messageTime,content,tag,memo,createdAt";
    private static final int FIELD_COUNT = 8;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final File file;
    private final ArrayList<String> warnings = new ArrayList<>();

    public BookmarkRepository(File file) {
        this.file = file;
    }

    /** 파일이 없으면(처음 실행) 빈 목록을 돌려준다. */
    public ArrayList<Bookmark> loadAll() throws IOException {
        warnings.clear();
        ArrayList<Bookmark> bookmarks = new ArrayList<>();
        if (!file.exists()) {
            return bookmarks;
        }
        ArrayList<String> lines = TextFiles.readLines(file);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || line.replace("﻿", "").startsWith("id,")) {
                continue; // 빈 줄, 머리글 줄
            }
            try {
                bookmarks.add(parse(line));
            } catch (IllegalArgumentException | DateTimeException e) {
                warnings.add(file.getName() + " " + (i + 1) + "번째 줄을 읽지 못해 건너뛰었습니다. (" + e.getMessage() + ")");
            }
        }
        return bookmarks;
    }

    public void saveAll(List<Bookmark> bookmarks) throws IOException {
        ArrayList<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Bookmark b : bookmarks) {
            lines.add(CsvUtil.toLine(
                    String.valueOf(b.getId()), b.getRoomName(), b.getSender(), b.getMessageTime().format(TIME),
                    b.getContent(), b.getTag(), b.getMemo(), b.getCreatedAt().toString()));
        }
        TextFiles.writeLines(file, lines);
    }

    /** 마지막 loadAll()에서 건너뛴 줄에 대한 경고 */
    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }

    public File getFile() {
        return file;
    }

    private Bookmark parse(String line) {
        ArrayList<String> f = CsvUtil.parseLine(line);
        if (f.size() != FIELD_COUNT) {
            throw new IllegalArgumentException("열 개수가 " + f.size() + "개입니다");
        }
        int id = Integer.parseInt(f.get(0).strip()); // 숫자가 아니면 NumberFormatException (IllegalArgumentException의 자식)
        if (id <= 0) {
            throw new IllegalArgumentException("id가 올바르지 않습니다");
        }
        return new Bookmark(id, f.get(1), f.get(2), LocalDateTime.parse(f.get(3), TIME),
                f.get(4), f.get(5), f.get(6), LocalDate.parse(f.get(7)));
    }
}
