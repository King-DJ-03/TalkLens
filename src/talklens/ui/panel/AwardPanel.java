package talklens.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import talklens.analyzer.award.AwardAnalyzer;
import talklens.analyzer.award.AwardResult;
import talklens.model.ChatRoom;
import talklens.service.Workspace;
import talklens.ui.RoomView;
import talklens.ui.chart.ChartColors;

/**
 * [어워드] 탭. 상마다 카드 하나를 만들어 GridLayout으로 2열 배치한다.
 * 어떤 상이든 Award 타입으로 다루므로, 상을 새로 추가해도 이 화면은 고칠 필요가 없다.
 */
public class AwardPanel extends JPanel implements RoomView {
    private static final long serialVersionUID = 1L;
    private static final Color GOLD = new Color(0xC2, 0x8B, 0x00);

    private final JPanel grid = new JPanel(new GridLayout(0, 2, 12, 12));
    private final JLabel guide = new JLabel(" ");

    public AwardPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        guide.setForeground(ChartColors.SUBTEXT);
        add(guide, BorderLayout.NORTH);
        JPanel holder = new JPanel(new BorderLayout());
        holder.add(grid, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public void showRoom(Workspace workspace) {
        grid.removeAll();
        ChatRoom room = workspace.getRoom();
        if (room == null) {
            guide.setText("대화를 불러오면 단톡방 어워드 수상자를 뽑습니다.");
        } else {
            guide.setText("대화 기록으로 뽑은 단톡방 어워드입니다. 동점이면 이름순으로 앞선 사람이 받습니다.");
            for (AwardResult result : new AwardAnalyzer().analyze(room)) {
                grid.add(makeCard(result));
            }
        }
        grid.revalidate();
        grid.repaint();
    }

    private static JPanel makeCard(AwardResult result) {
        JPanel card = new JPanel(new GridLayout(4, 1, 0, 2));
        card.setBackground(ChartColors.CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ChartColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));

        JLabel title = new JLabel("★ " + result.getAward().getTitle());
        title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 3f));
        title.setForeground(GOLD);

        JLabel winner = new JLabel(result.hasWinner() ? result.getWinner() : "수상자 없음");
        winner.setFont(winner.getFont().deriveFont(Font.BOLD, winner.getFont().getSize2D() + 8f));
        winner.setForeground(result.hasWinner() ? ChartColors.TEXT : ChartColors.SUBTEXT);

        JLabel score = new JLabel(result.hasWinner() ? result.getScoreText() : "조건을 만족하는 사람이 없습니다");
        JLabel description = new JLabel(result.getAward().getDescription());
        description.setForeground(ChartColors.SUBTEXT);

        card.add(title);
        card.add(winner);
        card.add(score);
        card.add(description);
        return card;
    }
}
