package talklens.ui.panel;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import talklens.analyzer.FrequencyCounter;
import talklens.analyzer.Tokenizer;
import talklens.analyzer.WordFrequencyAnalyzer;
import talklens.model.ChatRoom;
import talklens.service.Workspace;
import talklens.ui.RoomView;
import talklens.ui.chart.BarChartPanel;
import talklens.ui.chart.BarClickListener;
import talklens.ui.chart.ChartColors;

/**
 * [단어] 탭. 많이 쓴 단어 순위를 가로 막대그래프로 보여준다.
 * - JComboBox로 사람을 고르면 그 사람이 쓴 단어만 센다. (11장 JComboBox, ActionListener)
 * - JSlider로 몇 위까지 볼지 정한다. (11장 JSlider, ChangeListener)
 * - 막대를 클릭하면 그 단어로 [검색] 탭이 열린다. (BarClickListener)
 */
public class WordPanel extends JPanel implements RoomView {
    private static final long serialVersionUID = 1L;
    private static final String ALL = "전체";

    private final Tokenizer tokenizer = new Tokenizer();
    private final JComboBox<String> senderBox = new JComboBox<>();
    private final JSlider topSlider = new JSlider(JSlider.HORIZONTAL, 5, 30, 15);
    private final JLabel topLabel = new JLabel();
    private final JLabel infoLabel = new JLabel(" ");
    private final BarChartPanel chart = new BarChartPanel(true);

    private Workspace workspace;
    private FrequencyCounter<String> counter; // 사람이 바뀔 때만 다시 센다. 슬라이더는 이 결과를 잘라서 보여줄 뿐
    private boolean updating; // 콤보박스 항목을 채우는 동안에는 이벤트를 무시

    public WordPanel(BarClickListener onWordClick) {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        topSlider.setMajorTickSpacing(5);
        topSlider.setMinorTickSpacing(1);
        topSlider.setPaintTicks(true);
        topSlider.setPaintLabels(true);
        topSlider.setSnapToTicks(true);
        topSlider.setToolTipText("몇 위까지 볼지 정합니다");
        senderBox.setToolTipText("이 사람이 쓴 단어만 셉니다");
        senderBox.setPrototypeDisplayValue("가나다라마바사"); // 콤보박스 폭을 이름 7글자 정도로

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.add(new JLabel("사람"));
        controls.add(senderBox);
        controls.add(new JLabel("    "));
        controls.add(topLabel);
        controls.add(topSlider);
        add(controls, BorderLayout.NORTH);

        chart.setBarClickListener(onWordClick);
        add(chart, BorderLayout.CENTER);

        infoLabel.setForeground(ChartColors.SUBTEXT);
        add(infoLabel, BorderLayout.SOUTH);

        senderBox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!updating) {
                    recount();
                }
            }
        });
        topSlider.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                redraw();
            }
        });
        updateTopLabel();
    }

    @Override
    public void showRoom(Workspace workspace) {
        this.workspace = workspace;
        Object previous = senderBox.getSelectedItem();
        updating = true;
        senderBox.removeAllItems();
        senderBox.addItem(ALL);
        ChatRoom room = workspace.getRoom();
        if (room != null) {
            for (String name : room.getParticipants()) {
                senderBox.addItem(name);
            }
        }
        if (previous != null) {
            senderBox.setSelectedItem(previous); // 목록에 없는 이름이면 무시되고 "전체"가 남는다
        }
        updating = false;
        recount();
    }

    private void recount() {
        ChatRoom room = workspace == null ? null : workspace.getRoom();
        if (room == null) {
            counter = null;
        } else {
            String selected = (String) senderBox.getSelectedItem();
            String sender = selected == null || selected.equals(ALL) ? null : selected;
            counter = new WordFrequencyAnalyzer(tokenizer, workspace.getSettings().getStopwords(), sender).analyze(room);
        }
        redraw();
    }

    private void redraw() {
        updateTopLabel();
        if (counter == null) {
            chart.clear("대화를 불러오면 많이 쓴 단어 순위가 나타납니다.");
            infoLabel.setText(" ");
            return;
        }
        if (counter.isEmpty()) {
            chart.clear("셀 수 있는 단어가 없습니다.");
            infoLabel.setText(" ");
            return;
        }
        List<String> words = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (FrequencyCounter.Entry<String> entry : counter.top(topSlider.getValue())) {
            words.add(entry.getKey());
            counts.add(entry.getCount());
        }
        String who = senderBox.getSelectedIndex() <= 0 ? "전체" : (String) senderBox.getSelectedItem();
        chart.setData("많이 쓴 단어 TOP " + words.size() + " (" + who + ")", words, counts, "회");
        infoLabel.setText(String.format("서로 다른 단어 %,d개 · 모두 %,d번 등장 · 불용어 %d개 제외 · 막대를 클릭하면 그 단어가 나온 메시지를 검색합니다",
                counter.size(), counter.getTotal(), workspace.getSettings().getStopwords().size()));
    }

    private void updateTopLabel() {
        topLabel.setText("TOP " + topSlider.getValue());
    }
}
