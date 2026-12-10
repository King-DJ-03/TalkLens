package talklens.ui.chart;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

/**
 * 막대그래프. JPanel을 상속받아 paintComponent()를 오버라이딩하고 Graphics로 직접 그린다. (12장 그래픽)
 * - horizontal=true : 가로 막대 (단어 순위처럼 이름이 긴 항목)
 * - horizontal=false: 세로 막대 (0~23시처럼 항목이 순서대로 있는 경우)
 * 가장 큰 값(setHighlightLowest(true)면 가장 작은 값)은 주황색으로 강조하고, 마우스를 올리면 툴팁으로 값을 보여준다. (10장 마우스 이벤트)
 */
public class BarChartPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int PAD = 16;
    private static final int MAX_LABEL_WIDTH = 180;

    private final boolean horizontal;
    private final ArrayList<String> labels = new ArrayList<>();
    private final ArrayList<Double> values = new ArrayList<>();
    private final ArrayList<Rectangle> barAreas = new ArrayList<>(); // 클릭 판정용, paintComponent에서 계산
    private String title = "";
    private String unit = "";
    private String emptyMessage = "표시할 데이터가 없습니다.";
    private BarClickListener clickListener;
    private boolean highlightLowest; // true면 가장 작은 값을 강조 (예: 답장 시간은 짧을수록 좋다)

    public BarChartPanel(boolean horizontal) {
        this.horizontal = horizontal;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(420, 300));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int index = findBar(e.getX(), e.getY());
                if (index >= 0 && clickListener != null) {
                    clickListener.barClicked(labels.get(index), values.get(index));
                }
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int index = findBar(e.getX(), e.getY());
                if (index >= 0) {
                    String hint = clickListener != null ? "  (클릭하면 검색)" : "";
                    setToolTipText(labels.get(index) + ": " + formatValue(values.get(index)) + unit + hint);
                    setCursor(Cursor.getPredefinedCursor(clickListener != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                } else {
                    setToolTipText(null);
                    setCursor(Cursor.getDefaultCursor());
                }
            }
        });
    }

    public void setHighlightLowest(boolean highlightLowest) {
        this.highlightLowest = highlightLowest;
        repaint();
    }

    public void setBarClickListener(BarClickListener listener) {
        this.clickListener = listener;
    }

    public void setData(String title, List<String> newLabels, List<? extends Number> newValues, String unit) {
        labels.clear();
        values.clear();
        for (int i = 0; i < newLabels.size(); i++) {
            labels.add(newLabels.get(i));
            values.add(newValues.get(i).doubleValue());
        }
        this.title = title;
        this.unit = unit;
        repaint(); // 데이터가 바뀌었으니 다시 그려 달라고 요청 (paintComponent를 직접 부르지 않는다)
    }

    public void clear(String message) {
        labels.clear();
        values.clear();
        title = "";
        emptyMessage = message;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (g instanceof Graphics2D) { // 글자와 선을 부드럽게
            ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        }
        barAreas.clear();
        Font base = getFont();
        int top = PAD;
        if (!title.isEmpty()) {
            g.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 2f));
            g.setColor(ChartColors.TEXT);
            g.drawString(title, PAD, top + g.getFontMetrics().getAscent());
            top += g.getFontMetrics().getHeight() + 10;
        }
        g.setFont(base);
        if (labels.isEmpty()) {
            g.setColor(ChartColors.SUBTEXT);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(emptyMessage, Math.max(PAD, (getWidth() - fm.stringWidth(emptyMessage)) / 2), getHeight() / 2);
            return;
        }
        double max = 0;
        int maxIndex = 0;
        int minIndex = 0;
        for (int i = 0; i < values.size(); i++) {
            if (values.get(i) > max) {
                max = values.get(i);
                maxIndex = i;
            }
            if (values.get(i) < values.get(minIndex)) {
                minIndex = i;
            }
        }
        if (max <= 0) {
            max = 1;
            maxIndex = -1;
        }
        int highlight = highlightLowest ? minIndex : maxIndex;
        if (horizontal) {
            paintHorizontal(g, top, max, highlight);
        } else {
            paintVertical(g, top, max, highlight);
        }
    }

    private void paintHorizontal(Graphics g, int top, double max, int maxIndex) {
        FontMetrics fm = g.getFontMetrics();
        int labelWidth = 0;
        for (String label : labels) {
            labelWidth = Math.max(labelWidth, fm.stringWidth(label));
        }
        labelWidth = Math.min(labelWidth, MAX_LABEL_WIDTH);
        int valueWidth = fm.stringWidth(formatValue(max) + unit) + 10;
        int left = PAD + labelWidth + 10;
        int chartWidth = Math.max(10, getWidth() - left - valueWidth - PAD);
        int rowHeight = Math.max(16, Math.min(30, (getHeight() - top - PAD) / labels.size()));
        int barHeight = Math.max(8, rowHeight - 8);

        for (int i = 0; i < labels.size(); i++) {
            int y = top + i * rowHeight;
            if (y + rowHeight > getHeight()) {
                break; // 공간이 모자라면 나머지 막대는 생략
            }
            int length = (int) Math.round(values.get(i) / max * chartWidth);
            if (values.get(i) > 0 && length < 2) {
                length = 2;
            }
            g.setColor(i == maxIndex ? ChartColors.BAR_HIGHLIGHT : ChartColors.BAR);
            g.fillRoundRect(left, y + (rowHeight - barHeight) / 2, length, barHeight, 4, 4);
            barAreas.add(new Rectangle(0, y, getWidth(), rowHeight));

            int textY = y + (rowHeight + fm.getAscent() - fm.getDescent()) / 2;
            String label = fit(labels.get(i), fm, labelWidth);
            g.setColor(ChartColors.TEXT);
            g.drawString(label, left - 10 - fm.stringWidth(label), textY);
            g.setColor(ChartColors.SUBTEXT);
            g.drawString(formatValue(values.get(i)) + unit, left + length + 6, textY);
        }
    }

    private void paintVertical(Graphics g, int top, double max, int maxIndex) {
        FontMetrics fm = g.getFontMetrics();
        int bottom = getHeight() - PAD - fm.getHeight();
        int left = PAD + fm.stringWidth(formatValue(max)) + 10;
        int chartHeight = Math.max(10, bottom - top - fm.getHeight());
        int n = labels.size();
        int slot = Math.max(4, (getWidth() - left - PAD) / n);
        int barWidth = Math.max(3, (int) (slot * 0.68));

        // 눈금선과 축
        g.setColor(ChartColors.GRID);
        for (int k = 1; k <= 4; k++) {
            int gridY = bottom - chartHeight * k / 4;
            g.drawLine(left, gridY, left + slot * n, gridY);
        }
        g.setColor(ChartColors.SUBTEXT);
        g.drawLine(left, bottom, left + slot * n, bottom);
        g.drawString(formatValue(max), PAD, bottom - chartHeight + fm.getAscent() / 2);
        g.drawString("0", left - 10 - fm.stringWidth("0"), bottom);

        boolean roomForValues = slot >= fm.stringWidth(formatValue(max)) + 2;
        for (int i = 0; i < n; i++) {
            int height = (int) Math.round(values.get(i) / max * chartHeight);
            if (values.get(i) > 0 && height < 2) {
                height = 2;
            }
            int x = left + i * slot + (slot - barWidth) / 2;
            g.setColor(i == maxIndex ? ChartColors.BAR_HIGHLIGHT : ChartColors.BAR);
            g.fillRect(x, bottom - height, barWidth, height);
            barAreas.add(new Rectangle(left + i * slot, top, slot, bottom - top));

            String label = labels.get(i);
            int labelWidth = fm.stringWidth(label);
            if (labelWidth <= slot + 2 || i % 2 == 0) { // 칸이 좁으면 한 칸 걸러 표시
                g.setColor(ChartColors.TEXT);
                g.drawString(label, x + (barWidth - labelWidth) / 2, bottom + fm.getAscent() + 3);
            }
            if (roomForValues && values.get(i) > 0) {
                String value = formatValue(values.get(i));
                g.setColor(ChartColors.SUBTEXT);
                g.drawString(value, x + (barWidth - fm.stringWidth(value)) / 2, bottom - height - 4);
            }
        }
    }

    private int findBar(int x, int y) {
        for (int i = 0; i < barAreas.size(); i++) {
            if (barAreas.get(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    private static String formatValue(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format("%.1f", value);
    }

    /** 라벨이 너무 길면 뒤를 "…"로 줄인다. */
    private static String fit(String text, FontMetrics fm, int width) {
        if (fm.stringWidth(text) <= width) {
            return text;
        }
        String shortened = text;
        while (shortened.length() > 1 && fm.stringWidth(shortened + "…") > width) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened + "…";
    }
}
