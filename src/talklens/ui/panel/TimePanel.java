package talklens.ui.panel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import talklens.analyzer.FrequencyCounter;
import talklens.analyzer.TimeActivity;
import talklens.analyzer.TimeActivityAnalyzer;
import talklens.model.ChatRoom;
import talklens.service.Workspace;
import talklens.ui.RoomView;
import talklens.ui.chart.BarChartPanel;

/**
 * [시간] 탭. 시간대별/요일별 메시지 수를 세로 막대그래프로 보여준다.
 * 라디오버튼 두 개를 ButtonGroup으로 묶어서 하나만 선택되게 했다. (11장 JRadioButton, ItemListener)
 */
public class TimePanel extends JPanel implements RoomView {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd (E)", Locale.KOREAN);
    private static final int BUSIEST_DAYS = 5;

    private final JRadioButton byHour = new JRadioButton("시간대별", true);
    private final JRadioButton byWeekday = new JRadioButton("요일별");
    private final BarChartPanel chart = new BarChartPanel(false);
    private final JTextArea summary = new JTextArea();
    private TimeActivity activity;

    public TimePanel() {
        setLayout(new BorderLayout(10, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        ButtonGroup group = new ButtonGroup();
        group.add(byHour);
        group.add(byWeekday);
        ItemListener listener = new ItemListener() {
            @Override
            public void itemStateChanged(ItemEvent e) {
                if (e.getStateChange() == ItemEvent.SELECTED) {
                    redraw();
                }
            }
        };
        byHour.addItemListener(listener);
        byWeekday.addItemListener(listener);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.add(new JLabel("보기"));
        controls.add(byHour);
        controls.add(byWeekday);
        add(controls, BorderLayout.NORTH);
        add(chart, BorderLayout.CENTER);

        summary.setEditable(false);
        summary.setLineWrap(true);
        summary.setWrapStyleWord(true);
        summary.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane scroll = new JScrollPane(summary);
        scroll.setBorder(BorderFactory.createTitledBorder("요약"));
        scroll.setPreferredSize(new Dimension(250, 200));
        add(scroll, BorderLayout.EAST);
    }

    @Override
    public void showRoom(Workspace workspace) {
        ChatRoom room = workspace.getRoom();
        activity = room == null ? null : new TimeActivityAnalyzer().analyze(room);
        redraw();
        updateSummary();
    }

    private void redraw() {
        if (activity == null) {
            chart.clear("대화를 불러오면 언제 대화가 많은지 보여줍니다.");
            return;
        }
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        if (byHour.isSelected()) {
            for (int h = 0; h < 24; h++) {
                labels.add(String.valueOf(h));
                values.add(activity.getHourCount(h));
            }
            chart.setData("시간대별 메시지 수 (0~23시)", labels, values, "개");
        } else {
            for (int d = 0; d < 7; d++) {
                labels.add(TimeActivity.WEEKDAY_NAMES[d]);
                values.add(activity.getWeekdayCount(d));
            }
            chart.setData("요일별 메시지 수", labels, values, "개");
        }
    }

    private void updateSummary() {
        if (activity == null) {
            summary.setText("");
            return;
        }
        StringBuffer sb = new StringBuffer();
        int peakHour = activity.getPeakHour();
        int peakDay = activity.getPeakWeekday();
        if (peakHour >= 0) {
            sb.append("가장 활발한 시간\n  ").append(peakHour).append("시 ~ ").append(peakHour + 1).append("시 (")
              .append(activity.getHourCount(peakHour)).append("개)\n\n");
        }
        if (peakDay >= 0) {
            sb.append("가장 활발한 요일\n  ").append(TimeActivity.WEEKDAY_NAMES[peakDay]).append("요일 (")
              .append(activity.getWeekdayCount(peakDay)).append("개)\n\n");
        }
        sb.append("대화한 날  ").append(activity.getActiveDayCount()).append("일\n\n");
        sb.append("가장 바빴던 날 TOP ").append(BUSIEST_DAYS).append("\n");
        int rank = 1;
        for (FrequencyCounter.Entry<LocalDate> entry : activity.getBusiestDays(BUSIEST_DAYS)) {
            sb.append("  ").append(rank++).append(". ").append(entry.getKey().format(DAY))
              .append("  ").append(entry.getCount()).append("개\n");
        }
        summary.setText(sb.toString());
        summary.setCaretPosition(0);
    }
}
