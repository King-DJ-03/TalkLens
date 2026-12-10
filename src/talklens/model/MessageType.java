package talklens.model;

/**
 * 메시지 종류.
 * 카카오톡 내보내기 파일에서는 사진, 이모티콘 등이 실제 파일 대신 "사진", "이모티콘" 같은 글자로 남는다.
 */
public enum MessageType {
    TEXT("텍스트"),
    PHOTO("사진"),
    EMOTICON("이모티콘"),
    VIDEO("동영상"),
    FILE("파일"),
    LINK("링크"),
    DELETED("삭제된 메시지");

    private final String label;

    MessageType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 메시지 내용을 보고 종류를 판정한다. */
    public static MessageType classify(String content) {
        String text = content.strip();
        if (text.equals("사진") || text.matches("사진 \\d+장")) {
            return PHOTO;
        }
        if (text.equals("이모티콘")) {
            return EMOTICON;
        }
        if (text.equals("동영상")) {
            return VIDEO;
        }
        if (text.equals("삭제된 메시지입니다.")) {
            return DELETED;
        }
        if (text.startsWith("파일: ")) {
            return FILE;
        }
        if (text.contains("http://") || text.contains("https://")) {
            return LINK;
        }
        return TEXT;
    }
}
