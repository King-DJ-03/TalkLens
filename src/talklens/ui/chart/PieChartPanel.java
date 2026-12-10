package talklens.ui.chart;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

/**
 * 원그래프. Graphics의 fillArc()로 조각을 칠하고, 오른쪽에 범례를 그린다. (12장 도형 칠하기)
 * 조각이 너무 많으면 읽기 어려우므로 상위 7개만 보여주고 나머지는 "기타"로 묶는다.
 */
public class PieChartPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int PAD = 16;
    private static final int MAX_SLICES = 7;

    private final ArrayList<String> labels = new ArrayList<>();
    private final ArrayList<Integer> values = new ArrayList<>();
    private String title = "";
    private String emptyMessage = "표시할 데이터가 없습니다.";

    public PieChartPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(420, 300));
    }

    /** values는 큰 순서로 정렬되어 있다고 가정한다. */
    public void setData(String title, List<String> newLabels, List<Integer> newValues) {
        labels.clear();
        values.clear();
        int others = 0;
        for (int i = 0; i < newLabels.size(); i++) {
            if (i < MAX_SLICES) {
                labels.add(newLabels.get(i));
                values.add(newValues.get(i));
            } else {
                others += newValues.get(i);
            }
        }
        if (others > 0) {
            labels.add("기타");
            values.add(others);
        }
        this.title = title;
        repaint();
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
        if (g instanceof Graphics2D) {
            ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        }
        Font base = getFont();
        int top = PAD;
        if (!title.isEmpty()) {
            g.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 2f));
            g.setColor(ChartColors.TEXT);
            g.drawString(title, PAD, top + g.getFontMetrics().getAscent());
            top += g.getFontMetrics().getHeight() + 10;
        }
        g.setFont(base);
        int total = 0;
        for (int v : values) {
            total += v;
        }
        if (total == 0) {
            g.setColor(ChartColors.SUBTEXT);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(emptyMessage, Math.max(PAD, (getWidth() - fm.stringWidth(emptyMessage)) / 2), getHeight() / 2);
            return;
        }

        int diameter = Math.max(40, Math.min((int) (getWidth() * 0.5), getHeight() - top - PAD));
        int x = PAD;
        int y = top;
        int cumulative = 0;
        for (int i = 0; i < values.size(); i++) {
            // 누적 비율로 시작·끝 각도를 계산해야 반올림 오차로 빈틈이 생기지 않는다. 12시 방향에서 시계 방향으로.
            int start = 90 - (int) Math.round(cumulative * 360.0 / total);
            cumulative += values.get(i);
            int end = 90 - (int) Math.round(cumulative * 360.0 / total);
            g.setColor(ChartColors.get(i));
            g.fillArc(x, y, diameter, diameter, start, end - start);
        }
        g.setColor(Color.WHITE); // 가운데를 비워 도넛 모양으로
        int hole = diameter / 2;
        g.fillOval(x + (diameter - hole) / 2, y + (diameter - hole) / 2, hole, hole);

        // 범례
        FontMetrics fm = g.getFontMetrics();
        int legendX = x + diameter + 24;
        int rowHeight = fm.getHeight() + 8;
        int legendY = y + Math.max(0, (diameter - rowHeight * values.size()) / 2);
        for (int i = 0; i < values.size(); i++) {
            int rowY = legendY + i * rowHeight;
            g.setColor(ChartColors.get(i));
            g.fillRect(legendX, rowY + (rowHeight - 12) / 2, 12, 12);
            g.setColor(ChartColors.TEXT);
            String text = labels.get(i) + "  " + String.format("%.1f%%", values.get(i) * 100.0 / total);
            g.drawString(text, legendX + 20, rowY + (rowHeight + fm.getAscent() - fm.getDescent()) / 2);
        }
    }
}
