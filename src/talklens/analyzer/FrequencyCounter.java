package talklens.analyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

/**
 * 무엇이든 "몇 번 나왔는지" 세는 제네릭 클래스. (7장 제네릭 만들기)
 * FrequencyCounter&lt;String&gt; 으로 단어 수를, FrequencyCounter&lt;LocalDate&gt; 로 날짜별 메시지 수를 센다.
 *
 * @param <T> 셀 대상의 타입
 */
public class FrequencyCounter<T> {
    private final HashMap<T, Integer> counts = new HashMap<>();
    private int total;

    public void add(T key) {
        add(key, 1);
    }

    public void add(T key, int amount) {
        Integer current = counts.get(key); // 자동 언박싱을 위해 null 먼저 확인
        counts.put(key, current == null ? amount : current + amount);
        total += amount;
    }

    public int get(T key) {
        Integer count = counts.get(key);
        return count == null ? 0 : count;
    }

    public Set<T> keys() {
        return Collections.unmodifiableSet(counts.keySet());
    }

    public int size() {
        return counts.size();
    }

    public int getTotal() {
        return total;
    }

    public boolean isEmpty() {
        return counts.isEmpty();
    }

    /** 많이 나온 순서로 n개를 돌려준다. 개수가 같으면 이름 순서. */
    public List<Entry<T>> top(int n) {
        ArrayList<Entry<T>> entries = new ArrayList<>();
        for (T key : counts.keySet()) {
            entries.add(new Entry<>(key, counts.get(key)));
        }
        Collections.sort(entries); // Entry가 Comparable을 구현하므로 정렬 가능
        if (n < entries.size()) {
            return new ArrayList<>(entries.subList(0, n));
        }
        return entries;
    }

    /** (대상, 개수) 한 쌍. 정적 중첩 제네릭 클래스 */
    public static class Entry<T> implements Comparable<Entry<T>> {
        private final T key;
        private final int count;

        public Entry(T key, int count) {
            this.key = key;
            this.count = count;
        }

        public T getKey() {
            return key;
        }

        public int getCount() {
            return count;
        }

        @Override
        public int compareTo(Entry<T> other) {
            if (count != other.count) {
                return other.count - count; // 개수 내림차순
            }
            return key.toString().compareTo(other.key.toString()); // 같으면 이름 오름차순
        }

        @Override
        public String toString() {
            return key + " (" + count + ")";
        }
    }
}
