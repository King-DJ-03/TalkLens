package talklens.util;

/**
 * 텍스트 리포트의 표 정렬 도구.
 * 한글은 고정폭 글꼴에서 영문 두 글자 너비를 차지하므로 String.format("%-10s")로는 줄이 맞지 않는다.
 */
public final class Text {

    private Text() {
    }

    public static int displayWidth(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            width += isWide(text.charAt(i)) ? 2 : 1;
        }
        return width;
    }

    public static String padRight(String text, int width) {
        return text + " ".repeat(Math.max(0, width - displayWidth(text)));
    }

    public static String padLeft(String text, int width) {
        return " ".repeat(Math.max(0, width - displayWidth(text))) + text;
    }

    private static boolean isWide(char c) {
        return (c >= '가' && c <= '힣')    // 한글 음절
                || (c >= 'ㄱ' && c <= 'ㆎ') // 한글 자모 (ㅋ, ㅎ 등)
                || (c >= '一' && c <= '鿿'); // 한자
    }
}
