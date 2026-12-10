package talklens.storage;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import talklens.util.CsvUtil;
import talklens.util.TextFiles;

/**
 * 사용자 설정 파일을 읽고 쓴다.
 * - data/stopwords.txt : 불용어, 한 줄에 하나 (# 으로 시작하는 줄은 주석)
 * - data/aliases.csv   : 별명 병합 규칙 "바뀐이름,원래이름"
 */
public class SettingsRepository {
    private final File stopwordsFile;
    private final File aliasesFile;
    private final ArrayList<String> warnings = new ArrayList<>();

    public SettingsRepository(File dataDir) {
        this.stopwordsFile = new File(dataDir, "stopwords.txt");
        this.aliasesFile = new File(dataDir, "aliases.csv");
    }

    public HashSet<String> loadStopwords() throws IOException {
        HashSet<String> stopwords = new HashSet<>();
        if (!stopwordsFile.exists()) {
            return stopwords;
        }
        for (String line : TextFiles.readLines(stopwordsFile)) {
            String word = line.replace("﻿", "").strip();
            if (!word.isEmpty() && !word.startsWith("#")) {
                stopwords.add(word.toLowerCase());
            }
        }
        return stopwords;
    }

    public void saveStopwords(Set<String> stopwords) throws IOException {
        ArrayList<String> sorted = new ArrayList<>(stopwords);
        Collections.sort(sorted);
        ArrayList<String> lines = new ArrayList<>();
        lines.add("# 단어 순위에서 제외할 단어 (한 줄에 하나, #으로 시작하는 줄은 무시)");
        lines.addAll(sorted);
        TextFiles.writeLines(stopwordsFile, lines);
    }

    public HashMap<String, String> loadAliases() throws IOException {
        warnings.clear();
        HashMap<String, String> aliases = new HashMap<>();
        if (!aliasesFile.exists()) {
            return aliases;
        }
        ArrayList<String> lines = TextFiles.readLines(aliasesFile);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).replace("﻿", "").strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            ArrayList<String> fields = CsvUtil.parseLine(line);
            if (fields.size() == 2 && !fields.get(0).isBlank() && !fields.get(1).isBlank()) {
                aliases.put(fields.get(0).strip(), fields.get(1).strip());
            } else {
                warnings.add(aliasesFile.getName() + " " + (i + 1) + "번째 줄 형식이 올바르지 않아 건너뛰었습니다.");
            }
        }
        return aliases;
    }

    public void saveAliases(Map<String, String> aliases) throws IOException {
        ArrayList<String> names = new ArrayList<>(aliases.keySet());
        Collections.sort(names);
        ArrayList<String> lines = new ArrayList<>();
        lines.add("# 별명 병합 규칙: 바뀐이름,원래이름 (카톡 이름을 바꾼 친구를 한 사람으로 합쳐서 집계)");
        for (String alias : names) {
            lines.add(CsvUtil.toLine(alias, aliases.get(alias)));
        }
        TextFiles.writeLines(aliasesFile, lines);
    }

    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }
}
