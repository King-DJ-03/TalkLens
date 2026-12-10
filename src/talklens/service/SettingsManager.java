package talklens.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import talklens.exception.DataNotFoundException;
import talklens.exception.InvalidInputException;
import talklens.storage.SettingsRepository;

/** 불용어와 별명 병합 규칙의 추가·조회·삭제를 담당하고, 바뀔 때마다 파일에 저장한다. */
public class SettingsManager {
    public static final int MAX_WORD_LENGTH = 20;

    private final SettingsRepository repository;
    private final HashSet<String> stopwords = new HashSet<>();
    private final HashMap<String, String> aliases = new HashMap<>(); // 바뀐 이름 → 원래 이름
    private final ArrayList<DataChangeListener> listeners = new ArrayList<>();

    public SettingsManager(SettingsRepository repository) {
        this.repository = repository;
    }

    public void load() throws IOException {
        stopwords.clear();
        stopwords.addAll(repository.loadStopwords());
        aliases.clear();
        aliases.putAll(repository.loadAliases());
        notifyListeners();
    }

    public void addStopword(String word) throws InvalidInputException, IOException {
        String clean = word == null ? "" : word.strip().toLowerCase();
        if (clean.isEmpty()) {
            throw new InvalidInputException("추가할 단어를 입력하세요.");
        }
        if (clean.contains(" ")) {
            throw new InvalidInputException("불용어는 띄어쓰기 없는 한 단어로 입력하세요.");
        }
        if (clean.length() > MAX_WORD_LENGTH) {
            throw new InvalidInputException("단어는 " + MAX_WORD_LENGTH + "자 이하로 입력하세요.");
        }
        if (!stopwords.add(clean)) { // HashSet.add()는 이미 있으면 false
            throw new InvalidInputException("'" + clean + "'은(는) 이미 불용어 목록에 있습니다.");
        }
        try {
            repository.saveStopwords(stopwords);
        } catch (IOException e) {
            stopwords.remove(clean);
            throw e;
        }
        notifyListeners();
    }

    public void removeStopword(String word) throws DataNotFoundException, IOException {
        if (word == null || !stopwords.remove(word)) {
            throw new DataNotFoundException("불용어 목록에 '" + word + "'이(가) 없습니다.");
        }
        try {
            repository.saveStopwords(stopwords);
        } catch (IOException e) {
            stopwords.add(word);
            throw e;
        }
        notifyListeners();
    }

    /** alias(바뀐 이름)로 보낸 메시지를 realName(원래 이름)으로 합친다. */
    public void addAlias(String alias, String realName) throws InvalidInputException, IOException {
        String from = alias == null ? "" : alias.strip();
        String to = realName == null ? "" : realName.strip();
        if (from.isEmpty() || to.isEmpty()) {
            throw new InvalidInputException("바뀐 이름과 원래 이름을 모두 입력하세요.");
        }
        if (from.equals(to)) {
            throw new InvalidInputException("바뀐 이름과 원래 이름이 같습니다.");
        }
        if (aliases.containsKey(from)) {
            throw new InvalidInputException("'" + from + "'에 대한 규칙이 이미 있습니다. 삭제 후 다시 추가하세요.");
        }
        if (aliases.containsKey(to) || aliases.containsValue(from)) {
            throw new InvalidInputException("규칙을 연결해서 쓸 수 없습니다. (A→B, B→C 대신 A→C, B→C로 입력하세요)");
        }
        aliases.put(from, to);
        try {
            repository.saveAliases(aliases);
        } catch (IOException e) {
            aliases.remove(from);
            throw e;
        }
        notifyListeners();
    }

    public void removeAlias(String alias) throws DataNotFoundException, IOException {
        String realName = aliases.remove(alias);
        if (realName == null) {
            throw new DataNotFoundException("'" + alias + "'에 대한 별명 규칙이 없습니다.");
        }
        try {
            repository.saveAliases(aliases);
        } catch (IOException e) {
            aliases.put(alias, realName);
            throw e;
        }
        notifyListeners();
    }

    public Set<String> getStopwords() {
        return Collections.unmodifiableSet(stopwords);
    }

    public ArrayList<String> getSortedStopwords() {
        ArrayList<String> sorted = new ArrayList<>(stopwords);
        Collections.sort(sorted);
        return sorted;
    }

    public Map<String, String> getAliases() {
        return Collections.unmodifiableMap(aliases);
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
}
