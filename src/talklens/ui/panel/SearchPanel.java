package talklens.ui.panel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import talklens.exception.InvalidInputException;
import talklens.model.ChatRoom;
import talklens.model.Message;
import talklens.search.SearchEngine;
import talklens.search.SearchQuery;
import talklens.service.BookmarkManager;
import talklens.service.Workspace;
import talklens.ui.BookmarkDialog;
import talklens.ui.MainFrame;
import talklens.ui.RoomView;
import talklens.ui.chart.ChartColors;

/**
 * [검색] 탭. 키워드·보낸 사람·날짜로 메시지를 찾고, 고른 메시지를 북마크한다.
 * - JTextField에서 Enter를 누르면 검색 (10장 Action 이벤트)
 * - 결과는 JList.setListData(Vector)로 보여준다. (11장 JList)
 * - 결과를 고르면 앞뒤 대화를 아래에 보여주고, 더블클릭이나 Enter로 북마크한다. (10장 MouseAdapter, KeyAdapter)
 */
public class SearchPanel extends JPanel implements RoomView {
    private static final long serialVersionUID = 1L;
    private static final String ALL = "전체";
    private static final int CONTEXT_AROUND = 3;

    private final MainFrame frame;
    private final SearchEngine engine = new SearchEngine();
    private final JTextField keywordField = new JTextField(14);
    private final JComboBox<String> senderBox = new JComboBox<>();
    private final JTextField fromField = new JTextField(9);
    private final JTextField toField = new JTextField(9);
    private final JButton searchButton = new JButton("검색");
    private final JButton bookmarkButton = new JButton("북마크 추가");
    private final JList<Message> resultList = new JList<>();
    private final JTextArea contextArea = new JTextArea(7, 40);
    private final JLabel countLabel = new JLabel(" ");
    private Workspace workspace;

    public SearchPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        keywordField.setToolTipText("찾을 낱말 (대소문자 구분 없음)");
        fromField.setToolTipText("시작 날짜, 예: 2026-12-01 (비워도 됩니다)");
        toField.setToolTipText("끝 날짜, 예: 2026-12-31 (비워도 됩니다)");
        senderBox.setPrototypeDisplayValue("가나다라마바사");

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        form.add(new JLabel("키워드"));
        form.add(keywordField);
        form.add(new JLabel("보낸 사람"));
        form.add(senderBox);
        form.add(new JLabel("날짜"));
        form.add(fromField);
        form.add(new JLabel("~"));
        form.add(toField);
        form.add(searchButton);
        add(form, BorderLayout.NORTH);

        resultList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultList.setToolTipText("더블클릭하거나 Enter를 누르면 북마크에 추가합니다");
        JScrollPane resultScroll = new JScrollPane(resultList);
        resultScroll.setBorder(BorderFactory.createTitledBorder("검색 결과"));

        contextArea.setEditable(false);
        contextArea.setLineWrap(true);
        JScrollPane contextScroll = new JScrollPane(contextArea);
        contextScroll.setBorder(BorderFactory.createTitledBorder("앞뒤 대화 (▶ 표시가 고른 메시지)"));
        contextScroll.setPreferredSize(new Dimension(400, 170));

        JPanel bottomBar = new JPanel(new BorderLayout());
        countLabel.setForeground(ChartColors.SUBTEXT);
        bottomBar.add(countLabel, BorderLayout.CENTER);
        bottomBar.add(bookmarkButton, BorderLayout.EAST);

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.add(contextScroll, BorderLayout.CENTER);
        south.add(bottomBar, BorderLayout.SOUTH);

        add(resultScroll, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        // 검색 버튼과 세 입력칸의 Enter는 같은 일을 하므로 리스너 객체 하나를 같이 쓴다.
        ActionListener doSearch = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                runSearch(true);
            }
        };
        searchButton.addActionListener(doSearch);
        keywordField.addActionListener(doSearch);
        fromField.addActionListener(doSearch);
        toField.addActionListener(doSearch);

        bookmarkButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addBookmark();
            }
        });
        resultList.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    showContext();
                }
            }
        });
        resultList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && resultList.getSelectedValue() != null) {
                    addBookmark();
                }
            }
        });
        resultList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && resultList.getSelectedValue() != null) {
                    addBookmark();
                }
            }
        });
        setControlsEnabled(false);
    }

    @Override
    public void showRoom(Workspace workspace) {
        this.workspace = workspace;
        Object previous = senderBox.getSelectedItem();
        senderBox.removeAllItems();
        senderBox.addItem(ALL);
        ChatRoom room = workspace.getRoom();
        if (room != null) {
            for (String name : room.getParticipants()) {
                senderBox.addItem(name);
            }
            if (previous != null) {
                senderBox.setSelectedItem(previous);
            }
        }
        setControlsEnabled(room != null);
        resultList.setListData(new Vector<Message>());
        contextArea.setText("");
        countLabel.setText(room == null ? "대화를 불러오면 검색할 수 있습니다." : "키워드, 보낸 사람, 날짜 중 하나 이상을 입력하고 Enter를 누르세요.");
    }

    /** [단어] 탭에서 막대를 클릭했을 때 MainFrame이 부른다. */
    public void searchKeyword(String word) {
        keywordField.setText(word);
        senderBox.setSelectedIndex(senderBox.getItemCount() > 0 ? 0 : -1);
        fromField.setText("");
        toField.setText("");
        runSearch(false);
    }

    private void runSearch(boolean showErrors) {
        ChatRoom room = workspace == null ? null : workspace.getRoom();
        if (room == null) {
            return;
        }
        try {
            LocalDate from = SearchQuery.parseDate(fromField.getText(), "시작 날짜");
            LocalDate to = SearchQuery.parseDate(toField.getText(), "끝 날짜");
            String selected = (String) senderBox.getSelectedItem();
            String sender = selected == null || selected.equals(ALL) ? null : selected;
            SearchQuery query = new SearchQuery(keywordField.getText(), sender, from, to);

            ArrayList<Message> found = engine.search(room, query);
            resultList.setListData(new Vector<Message>(found));
            contextArea.setText("");
            countLabel.setText("검색 결과 " + found.size() + "건" + (found.isEmpty() ? "" : " · 메시지를 고르면 앞뒤 대화가 보입니다."));
            if (!found.isEmpty()) {
                resultList.setSelectedIndex(0);
            }
        } catch (InvalidInputException e) {
            if (showErrors) {
                JOptionPane.showMessageDialog(frame, e.getMessage(), "검색 조건 확인", JOptionPane.WARNING_MESSAGE);
            }
            countLabel.setText(e.getMessage());
        }
    }

    private void showContext() {
        Message target = resultList.getSelectedValue();
        if (target == null || workspace.getRoom() == null) {
            contextArea.setText("");
            return;
        }
        StringBuffer sb = new StringBuffer();
        for (Message m : engine.context(workspace.getRoom(), target, CONTEXT_AROUND)) {
            sb.append(m == target ? "▶ " : "    ");
            sb.append(m.getTimeText()).append("  ").append(m.getSender()).append(": ");
            sb.append(m.getContent().replace("\n", "\n        ")).append('\n');
        }
        contextArea.setText(sb.toString());
        contextArea.setCaretPosition(0);
    }

    private void addBookmark() {
        Message message = resultList.getSelectedValue();
        if (message == null) {
            JOptionPane.showMessageDialog(frame, "북마크할 메시지를 먼저 고르세요.", "북마크", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        BookmarkManager bookmarks = workspace.getBookmarks();
        BookmarkDialog dialog = new BookmarkDialog(frame, "북마크 추가", message.toString(),
                BookmarkManager.DEFAULT_TAG, "", bookmarks.getTags());
        dialog.setVisible(true); // 모달: 사용자가 닫을 때까지 여기서 기다린다
        if (!dialog.isConfirmed()) {
            return;
        }
        try {
            bookmarks.add(workspace.getRoom().getName(), message, dialog.getTag(), dialog.getMemo());
            frame.showStatus("북마크에 추가했습니다. [북마크] 탭에서 볼 수 있습니다.");
        } catch (InvalidInputException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "북마크 추가 실패", JOptionPane.WARNING_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "북마크 파일에 저장하지 못했습니다.\n" + e.getMessage(),
                    "저장 오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setControlsEnabled(boolean enabled) {
        keywordField.setEnabled(enabled);
        senderBox.setEnabled(enabled);
        fromField.setEnabled(enabled);
        toField.setEnabled(enabled);
        searchButton.setEnabled(enabled);
        bookmarkButton.setEnabled(enabled);
    }
}
