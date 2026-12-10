package talklens.ui.chart;

import java.awt.Color;

/** 그래프에서 쓰는 색. 화면 전체가 같은 색 규칙을 쓰도록 한곳에 모았다. (12장 Color) */
public final class ChartColors {
    public static final Color TEXT = new Color(0x33, 0x33, 0x33);
    public static final Color SUBTEXT = new Color(0x75, 0x75, 0x75);
    public static final Color GRID = new Color(0xE4, 0xE4, 0xE4);
    public static final Color BAR = new Color(0x4C, 0x78, 0xA8);
    public static final Color BAR_HIGHLIGHT = new Color(0xF5, 0x85, 0x18);
    public static final Color CARD = new Color(0xF6, 0xF8, 0xFB);
    public static final Color CARD_BORDER = new Color(0xD5, 0xDD, 0xE8);

    /** 원그래프 조각 색 (서로 잘 구분되는 8색) */
    private static final Color[] PALETTE = {
        new Color(0x4C, 0x78, 0xA8), new Color(0xF5, 0x85, 0x18), new Color(0x54, 0xA2, 0x4B),
        new Color(0xE4, 0x57, 0x56), new Color(0x72, 0xB7, 0xB2), new Color(0xEE, 0xCA, 0x3B),
        new Color(0xB2, 0x79, 0xA2), new Color(0x9D, 0x75, 0x5D)
    };

    private ChartColors() {
    }

    public static Color get(int index) {
        return PALETTE[index % PALETTE.length];
    }
}
