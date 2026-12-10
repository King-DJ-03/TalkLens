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
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import talklens.exception.DataNotFoundException;
import talklens.exception.InvalidInputException;
import talklens.model.Bookmark;
import talklens.service.BookmarkManager;
import talklens.service.DataChangeListener;
import talklens.service.Workspace;
import talklens.ui.BookmarkDialog;
import talklens.ui.MainFrame;
import talklens.ui.RoomView;
import talklens.ui.chart.ChartColors;

/**
 * [북마크] 탭. 저장해 둔 북마크를 태그별로 보고, 수정·삭제한다. (CRUD의 R, U, D)
 * BookmarkManager의 데이터가 바뀌면 dataChanged()가 불려서 목록을 다시 그린다. (직접 만든 리스너 인터페이스)
 * 북마크는 대화 파일과 상관없이 bookmarks.csv에 저장되므로, 대화를 열지 않아도 볼 수 있다.
 */
public class BookmarkPanel extends JPanel implements RoomView, DataChangeListener {
    private static final long serialVersionUID = 1L;
    private static final String ALL_TAGS = "모든 태그";

    private final MainFrame frame;
    private final BookmarkManager bookmarks;
    private final JComboBox<String> tagFilter = new JComboBox<>();
    private final JList<Bookmark> list = new JList<>();
    private final JTextArea detail = new JTextArea(6, 40);
    private final JLabel countLabel = new JLabel(" ");
    private final JButton editButton = new JButton("수정");
    private final JButton deleteButton = new JButton("삭제");
    private boolean updating;

    public BookmarkPanel(MainFrame frame, BookmarkManager bookmarks) {
        this.frame = frame;
        this.bookmarks = bookmarks;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.add(new JLabel("태그"));
        top.add(tagFilter);
        top.add(countLabel);
        add(top, BorderLayout.NORTH);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setToolTipText("더블클릭: 수정, Delete 키: 삭제");
        add(new JScrollPane(list), BorderLayout.CENTER);

        detail.setEditable(false);
        detail.setLineWrap(true);
        JScrollPane detailScroll = new JScrollPane(detail);
        detailScroll.setBorder(BorderFactory.createTitledBorder("내용과 메모"));
        detailScroll.setPreferredSize(new Dimension(400, 150));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(editButton);
        buttons.add(deleteButton);
        JPanel south = new JPanel(new BorderLayout());
        south.add(detailScroll, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);

        countLabel.setForeground(ChartColors.SUBTEXT);
        tagFilter.setPrototypeDisplayValue("가나다라마바사");

        tagFilter.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!updating) {
                    refreshList();
                }
            }
        });
        list.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                showDetail();
            }
        });
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editSelected();
                }
            }
        });
        list.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    deleteSelected();
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    editSelected();
                }
            }
        });
        editButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                editSelected();
            }
        });
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelected();
            }
        });

        bookmarks.addListener(this); // 데이터가 바뀌면 알려 달라고 등록
        dataChanged();
    }

    @Override
    public void showRoom(Workspace workspace) {
        // 북마크 목록은 열린 대화와 관계없이 그대로 보여준다.
    }

    /** BookmarkManager에서 추가·수정·삭제·불러오기가 일어나면 불린다. */
    @Override
    public void dataChanged() {
        Object previous = tagFilter.getSelectedItem();
        updating = true;
        tagFilter.removeAllItems();
        tagFilter.addItem(ALL_TAGS);
        for (String tag : bookmarks.getTags()) {
            tagFilter.addItem(tag);
        }
        if (previous != null) {
            tagFilter.setSelectedItem(previous); // 사라진 태그였다면 무시되고 "모든 태그"가 남는다
        }
        updating = false;
        refreshList();
    }

    private void refreshList() {
        String selected = (String) tagFilter.getSelectedItem();
        String tag = selected == null || selected.equals(ALL_TAGS) ? null : selected;
        ArrayList<Bookmark> shown = bookmarks.getByTag(tag);
        list.setListData(new Vector<Bookmark>(shown));
        if (!shown.isEmpty()) {
            list.setSelectedIndex(0); // 첫 북마크의 내용을 바로 보여준다
        }
        countLabel.setText("   " + shown.size() + "개 표시 / 전체 " + bookmarks.size() + "개"
                + (bookmarks.size() == 0 ? "  ·  [검색] 탭에서 메시지를 더블클릭하면 북마크할 수 있습니다." : ""));
        showDetail();
    }

    private void showDetail() {
        Bookmark b = list.getSelectedValue();
        editButton.setEnabled(b != null);
        deleteButton.setEnabled(b != null);
        if (b == null) {
            detail.setText("");
            return;
        }
        StringBuffer sb = new StringBuffer();
        sb.append("대화방: ").append(b.getRoomName()).append('\n');
        sb.append(b.getMessageTimeText()).append("  ").append(b.getSender()).append('\n');
        sb.append(b.getContent()).append("\n\n");
        sb.append("태그: ").append(b.getTag()).append("   (").append(b.getCreatedAt()).append(" 저장)\n");
        sb.append("메모: ").append(b.getMemo().isEmpty() ? "(없음)" : b.getMemo());
        detail.setText(sb.toString());
        detail.setCaretPosition(0);
    }

    private void editSelected() {
        Bookmark b = list.getSelectedValue();
        if (b == null) {
            return;
        }
        int id = b.getId();
        BookmarkDialog dialog = new BookmarkDialog(frame, "북마크 수정",
                "[" + b.getMessageTimeText() + "] " + b.getSender() + ": " + b.getContent(),
                b.getTag(), b.getMemo(), bookmarks.getTags());
        dialog.setVisible(true);
        if (!dialog.isConfirmed()) {
            return;
        }
        try {
            bookmarks.update(id, dialog.getTag(), dialog.getMemo());
            reselect(id);
            frame.showStatus("북마크를 수정했습니다.");
        } catch (InvalidInputException | DataNotFoundException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "북마크 수정 실패", JOptionPane.WARNING_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "북마크 파일에 저장하지 못했습니다.\n" + e.getMessage(),
                    "저장 오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelected() {
        Bookmark b = list.getSelectedValue();
        if (b == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(frame, "이 북마크를 삭제할까요?\n\n" + b,
                "북마크 삭제", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            bookmarks.delete(b.getId());
            frame.showStatus("북마크를 삭제했습니다.");
        } catch (DataNotFoundException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "북마크 삭제 실패", JOptionPane.WARNING_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "북마크 파일에 저장하지 못했습니다.\n" + e.getMessage(),
                    "저장 오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 수정한 북마크를 목록에서 다시 선택해 둔다. (태그 필터에서 빠졌으면 선택하지 않음) */
    private void reselect(int id) {
        for (int i = 0; i < list.getModel().getSize(); i++) {
            if (list.getModel().getElementAt(i).getId() == id) {
                list.setSelectedIndex(i);
                return;
            }
        }
    }
}
