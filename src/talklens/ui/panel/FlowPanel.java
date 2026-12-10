package talklens.ui.panel;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import talklens.analyzer.ConversationFlow;
import talklens.analyzer.ConversationFlowAnalyzer;
import talklens.analyzer.FrequencyCounter;
import talklens.analyzer.award.AwardAnalyzer;
import talklens.model.ChatRoom;
import talklens.service.Workspace;
import talklens.ui.RoomView;
import talklens.ui.chart.BarChartPanel;
import talklens.ui.chart.ChartColors;

/**
 * [대화 흐름] 탭. 메시지 사이 간격이 N분 이상 벌어지면 "새 대화"로 보고,
 * 누가 대화를 자주 시작하는지, 누가 답장을 빨리 하는지 보여준다.
 * N은 JSlider로 바꿀 수 있고, 슬라이더를 놓는 순간 다시 계산한다. (11장 JSlider, getValueIsAdjusting)
 */
public class FlowPanel extends JPanel implements RoomView {
    private static final long serialVersionUID = 1L;

    private final JSlider gapSlider = new JSlider(JSlider.HORIZONTAL, 10, 180, AwardAnalyzer.DEFAULT_GAP_MINUTES);
    private final JLabel gapLabel = new JLabel();
    private final JLabel infoLabel = new JLabel(" ");
    private final BarChartPanel starterChart = new BarChartPanel(true);
    private final BarChartPanel replyChart = new BarChartPanel(true);
    private Workspace workspace;

    public FlowPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        gapSlider.setMajorTickSpacing(30);
        gapSlider.setMinorTickSpacing(10);
        gapSlider.setPaintTicks(true);
        gapSlider.setPaintLabels(true);
        gapSlider.setSnapToTicks(true);
        gapSlider.setToolTipText("메시지 사이가 이 시간 이상 비면 새 대화로 봅니다");
        gapSlider.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                updateGapLabel();
                if (!gapSlider.getValueIsAdjusting()) { // 끌고 있는 동안은 글자만 바꾸고, 놓으면 계산
                    redraw();
                }
            }
        });

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JLabel gapTitle = new JLabel("새 대화 기준 (메시지 사이 공백)");
        gapTitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6)); // 마지막 글자가 잘리지 않게 여백
        controls.add(gapTitle);
        controls.add(gapSlider);
        controls.add(gapLabel);
        add(controls, BorderLayout.NORTH);

        JPanel charts = new JPanel(new GridLayout(1, 2, 10, 0));
        charts.add(starterChart);
        charts.add(replyChart);
        replyChart.setHighlightLowest(true); // 답장은 빠를수록 좋으므로 가장 짧은 사람을 강조
        add(charts, BorderLayout.CENTER);

        infoLabel.setForeground(ChartColors.SUBTEXT);
        add(infoLabel, BorderLayout.SOUTH);
        updateGapLabel();
    }

    @Override
    public void showRoom(Workspace workspace) {
        this.workspace = workspace;
        redraw();
    }

    private void updateGapLabel() {
        gapLabel.setText(gapSlider.getValue() + "분 이상");
    }

    private void redraw() {
        ChatRoom room = workspace == null ? null : workspace.getRoom();
        if (room == null) {
            starterChart.clear("대화를 불러오면 누가 대화를 시작하는지 보여줍니다.");
            replyChart.clear("대화를 불러오면 평균 답장 시간을 보여줍니다.");
            infoLabel.setText(" ");
            return;
        }
        final ConversationFlow flow = new ConversationFlowAnalyzer(gapSlider.getValue()).analyze(room);

        List<String> names = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (FrequencyCounter.Entry<String> entry : flow.getStarters().top(10)) {
            names.add(entry.getKey());
            counts.add(entry.getCount());
        }
        starterChart.setData("대화를 먼저 시작한 횟수", names, counts, "회");

        // 답장을 한 번이라도 한 사람만, 평균 답장 시간이 짧은 순서로
        ArrayList<String> repliers = new ArrayList<>(flow.getRepliers());
        Collections.sort(repliers, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Double.compare(flow.getAverageReplyMinutes(a), flow.getAverageReplyMinutes(b));
            }
        });
        List<String> replyNames = new ArrayList<>();
        List<Double> minutes = new ArrayList<>();
        for (String name : repliers) {
            replyNames.add(name + " (" + flow.getReplyCount(name) + "회)");
            minutes.add(Math.round(flow.getAverageReplyMinutes(name) * 10) / 10.0);
        }
        if (replyNames.isEmpty()) {
            replyChart.clear("답장으로 볼 수 있는 메시지가 없습니다.");
        } else {
            replyChart.setData("평균 답장 시간 (짧을수록 빠름)", replyNames, minutes, "분");
        }
        infoLabel.setText(String.format("대화 %,d개로 나뉘었습니다. 다른 사람 메시지 뒤 %d분 안에 보낸 메시지를 답장으로 셉니다. (괄호 안은 답장 횟수)",
                flow.getConversationCount(), flow.getGapMinutes()));
    }
}
