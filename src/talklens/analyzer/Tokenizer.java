package talklens.analyzer;

import java.util.ArrayList;
import java.util.StringTokenizer;

/**
 * 메시지 내용을 단어로 자른다. (6장 StringTokenizer, StringBuffer 활용)
 *
 * 처리 순서
 * 1. 공백으로 자르고, 링크(http...)는 버린다.
 * 2. 문장부호로 한 번 더 자른다.
 * 3. "가자가자ㅋㅋㅋ"처럼 붙어 있는 자음·모음(ㅋ, ㅎ, ㅠ…)을 따로 떼고, 반복은 두 글자로 줄인다. ("ㅋㅋㅋㅋ" → "ㅋㅋ")
 * 4. 끝에 붙은 흔한 조사를 뗀다. ("도서관에서" → "도서관")
 * 5. 한 글자 단어와 숫자만 있는 단어는 버린다.
 */
public class Tokenizer {
    private static final String PUNCTUATION = ".,!?~…·\"'()[]{}<>:;/^*+=-_|@#$%&`";
    /** 긴 조사를 먼저 검사해야 "에서"가 "서"로 잘못 잘리지 않는다. */
    private static final String[] JOSA = {
        "에서는", "에서", "으로", "까지", "부터", "한테", "에게", "처럼", "보다", "이랑", "하고",
        "은", "는", "이", "가", "을", "를", "에", "도", "로", "의", "랑", "와", "과", "만"
    };
    private static final int MIN_STEM_LENGTH = 2;

    public ArrayList<String> tokenize(String text) {
        ArrayList<String> words = new ArrayList<>();
        StringTokenizer bySpace = new StringTokenizer(text);
        while (bySpace.hasMoreTokens()) {
            String piece = bySpace.nextToken();
            if (piece.startsWith("http://") || piece.startsWith("https://")) {
                continue;
            }
            StringTokenizer byPunctuation = new StringTokenizer(piece, PUNCTUATION);
            while (byPunctuation.hasMoreTokens()) {
                for (String part : splitJamo(byPunctuation.nextToken().toLowerCase())) {
                    String word = isJamo(part.charAt(0)) ? part : removeJosa(part);
                    if (isMeaningful(word)) {
                        words.add(word);
                    }
                }
            }
        }
        return words;
    }

    /** "가자가자ㅋㅋㅋ" → ["가자가자", "ㅋㅋ"] */
    ArrayList<String> splitJamo(String token) {
        ArrayList<String> parts = new ArrayList<>();
        StringBuffer current = new StringBuffer();
        boolean currentIsJamo = false;
        char last = 0;
        int repeat = 0;
        for (int i = 0; i < token.length(); i++) {
            char c = token.charAt(i);
            boolean jamo = isJamo(c);
            if (current.length() > 0 && jamo != currentIsJamo) {
                parts.add(current.toString());
                current.setLength(0);
                last = 0;
            }
            currentIsJamo = jamo;
            repeat = (c == last) ? repeat + 1 : 1;
            last = c;
            if (!jamo || repeat <= 2) { // 같은 자음이 세 번 이상 반복되면 두 번까지만 남긴다
                current.append(c);
            }
        }
        if (current.length() > 0) {
            parts.add(current.toString());
        }
        return parts;
    }

    String removeJosa(String word) {
        for (String josa : JOSA) {
            if (word.endsWith(josa) && word.length() - josa.length() >= MIN_STEM_LENGTH) {
                return word.substring(0, word.length() - josa.length());
            }
        }
        return word;
    }

    private boolean isMeaningful(String word) {
        if (word.length() < 2) {
            return false;
        }
        for (int i = 0; i < word.length(); i++) {
            if (!Character.isDigit(word.charAt(i))) {
                return true;
            }
        }
        return false; // 숫자로만 된 단어
    }

    private static boolean isJamo(char c) {
        return c >= 'ㄱ' && c <= 'ㆎ';
    }
}
