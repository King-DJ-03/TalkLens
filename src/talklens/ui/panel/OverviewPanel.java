package talklens.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import talklens.analyzer.ParticipantAnalyzer;
import talklens.analyzer.ParticipantStat;
import talklens.analyzer.TimeActivity;
import talklens.analyzer.TimeActivityAnalyzer;
import talklens.model.ChatRoom;
import talklens.model.MessageType;
import talklens.parser.ParseResult;
import talklens.service.Workspace;
import talklens.ui.RoomView;
import talklens.ui.chart.ChartColors;
import talklens.ui.chart.PieChartPanel;

/**
 * [개요] 탭. 위쪽에 요약 카드 4개, 가운데에 원그래프와 참여자 표, 아래에 파일 해석 결과를 보여준다.
 * 표는 JTable 대신 GridLayout에 JLabel을 칸마다 넣어서 만들었다. (9장 GridLayout)
 */
public class OverviewPanel extends JPanel implements RoomView {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MM.dd");
    private static final String[] HEADERS = {"이름", "메시지", "비율", "글자 수", "사진", "이모티콘", "링크"};

    private final JLabel messageCard = new JLabel();
    private final JLabel peopleCard = new JLabel();
    private final JLabel periodCard = new JLabel();
    private final JLabel dayCard = new JLabel();
    private final PieChartPanel pie = new PieChartPanel();
    private final JPanel table = new JPanel();
    private final JLabel parseInfo = new JLabel();

    public OverviewPanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel cards = new JPanel(new GridLayout(1, 4, 10, 0));
        cards.add(makeCard("메시지", messageCard));
        cards.add(makeCard("참여자", peopleCard));
        cards.add(makeCard("기간", periodCard));
        cards.add(makeCard("대화한 날", dayCard));
        add(cards, BorderLayout.NORTH);

        JPanel tableHolder = new JPanel(new BorderLayout());
        tableHolder.setBackground(Color.WHITE);
        tableHolder.add(table, BorderLayout.NORTH); // NORTH에 두어야 행이 위로 붙는다
        table.setBackground(Color.WHITE);
        JScrollPane tableScroll = new JScrollPane(tableHolder);
        tableScroll.setBorder(BorderFactory.createTitledBorder("참여자별 통계"));

        JPanel center = new JPanel(new GridLayout(1, 2, 10, 0));
        center.add(pie);
        center.add(tableScroll);
        add(center, BorderLayout.CENTER);

        parseInfo.setForeground(ChartColors.SUBTEXT);
        add(parseInfo, BorderLayout.SOUTH);
    }

    private static JPanel makeCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(ChartColors.CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ChartColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(ChartColors.SUBTEXT);
        Font base = valueLabel.getFont();
        valueLabel.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 7f));
        valueLabel.setForeground(ChartColors.TEXT);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void showRoom(Workspace workspace) {
        ChatRoom room = workspace.getRoom();
        table.removeAll();
        if (room == null || room.isEmpty()) {
            messageCard.setText("-");
            peopleCard.setText("-");
            periodCard.setText("-");
            dayCard.setText("-");
            pie.clear("파일 → 대화 열기(Ctrl+O)로 카카오톡 대화 파일을 불러오세요.");
            parseInfo.setText(" ");
            table.revalidate();
            table.repaint();
            return;
        }
        ArrayList<ParticipantStat> stats = new ParticipantAnalyzer().analyze(room);
        TimeActivity activity = new TimeActivityAnalyzer().analyze(room);

        messageCard.setText(String.format("%,d개", room.getMessageCount()));
        peopleCard.setText(room.getParticipants().size() + "명");
        periodCard.setText(room.getFirstTime().format(DATE) + " ~ " + room.getLastTime().format(SHORT_DATE));
        periodCard.setToolTipText(room.getFirstTime().format(DATE) + " ~ " + room.getLastTime().format(DATE));
        dayCard.setText(activity.getActiveDayCount() + "일");

        List<String> names = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (ParticipantStat s : stats) {
            names.add(s.getName());
            counts.add(s.getMessageCount());
        }
        pie.setData("누가 가장 많이 말했나", names, counts);

        table.setLayout(new GridLayout(stats.size() + 1, HEADERS.length, 6, 6));
        for (String header : HEADERS) {
            JLabel label = new JLabel(header, SwingConstants.CENTER);
            label.setFont(label.getFont().deriveFont(Font.BOLD));
            table.add(label);
        }
        for (int i = 0; i < stats.size(); i++) {
            ParticipantStat s = stats.get(i);
            JLabel name = new JLabel("■ " + s.getName());
            name.setForeground(i < 7 ? ChartColors.get(i) : ChartColors.SUBTEXT);
            table.add(name);
            table.add(cell(String.format("%,d", s.getMessageCount())));
            table.add(cell(String.format("%.1f%%", s.getShare() * 100)));
            table.add(cell(String.format("%,d", s.getCharCount())));
            table.add(cell(String.valueOf(s.getPhotoCount())));
            table.add(cell(String.valueOf(s.getTypeCount(MessageType.EMOTICON))));
            table.add(cell(String.valueOf(s.getTypeCount(MessageType.LINK))));
        }
        table.revalidate(); // 컴포넌트를 새로 붙였으니 배치를 다시 하라고 알린다
        table.repaint();

        ParseResult result = workspace.getLastResult();
        StringBuffer info = new StringBuffer();
        info.append("파일: ").append(workspace.getChatFile().getName());
        info.append("   형식: ").append(result.getFormatName());
        info.append("   입장/퇴장 안내 ").append(result.getSystemLineCount()).append("줄");
        info.append("   삭제 안내 ").append(result.getDeletedNoticeCount()).append("줄");
        info.append("   해석 실패 ").append(result.getFailedLineNumbers().size()).append("줄");
        if (!workspace.getSettings().getAliases().isEmpty()) {
            info.append("   별명 병합 규칙 ").append(workspace.getSettings().getAliases().size()).append("개 적용");
        }
        parseInfo.setText(info.toString());
    }

    /**
     * 오른쪽 정렬 칸. 화면 배율(125% 등)에 따라 마지막 글자가 1~2픽셀 잘리는 문제가 있어서
     * 오른쪽에 여백을 둔다. ("0"이 "C"처럼 보이던 버그)
     */
    private static JLabel cell(String text) {
        JLabel label = new JLabel(text, SwingConstants.RIGHT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        return label;
    }
}
