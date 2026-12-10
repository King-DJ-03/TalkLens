package talklens.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import talklens.service.BookmarkManager;

/**
 * 북마크의 태그와 메모를 입력받는 모달 다이얼로그. (14장 JDialog, 예제 14-7)
 * 모달이므로 setVisible(true)는 사용자가 확인/취소를 누를 때까지 돌아오지 않는다.
 * 그 뒤 isConfirmed(), getTag(), getMemo()로 입력값을 꺼낸다.
 */
public class BookmarkDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final JComboBox<String> tagBox;
    private final JTextArea memoArea = new JTextArea(4, 32);
    private boolean confirmed;

    public BookmarkDialog(JFrame owner, String title, String messageText, String tag, String memo, List<String> tags) {
        super(owner, title, true); // true = 모달

        JTextArea preview = new JTextArea(messageText, 3, 32);
        preview.setEditable(false);
        preview.setLineWrap(true);
        preview.setBackground(new Color(0xF2, 0xF2, 0xF2));

        tagBox = new JComboBox<>(new Vector<>(tags));
        tagBox.setEditable(true); // 목록에서 고르거나 새 태그를 직접 입력
        tagBox.setSelectedItem(tag == null || tag.isBlank() ? BookmarkManager.DEFAULT_TAG : tag);
        tagBox.setToolTipText("목록에서 고르거나 새 태그를 입력하세요 (" + BookmarkManager.MAX_TAG_LENGTH + "자 이하)");

        memoArea.setText(memo == null ? "" : memo);
        memoArea.setLineWrap(true);
        memoArea.setToolTipText("메모 (" + BookmarkManager.MAX_MEMO_LENGTH + "자 이하, 비워도 됩니다)");

        JPanel messagePanel = new JPanel(new BorderLayout(0, 4));
        messagePanel.add(new JLabel("메시지"), BorderLayout.NORTH);
        messagePanel.add(new JScrollPane(preview), BorderLayout.CENTER);

        JPanel tagRow = new JPanel(new BorderLayout(8, 0));
        tagRow.add(new JLabel("태그"), BorderLayout.WEST);
        tagRow.add(tagBox, BorderLayout.CENTER);

        JPanel memoRow = new JPanel(new BorderLayout(0, 4));
        memoRow.add(new JLabel("메모"), BorderLayout.NORTH);
        memoRow.add(new JScrollPane(memoArea), BorderLayout.CENTER);

        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.add(tagRow, BorderLayout.NORTH);
        form.add(memoRow, BorderLayout.CENTER);

        JButton okButton = new JButton("확인");
        JButton cancelButton = new JButton("취소");
        okButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                confirmed = true;
                setVisible(false);
            }
        });
        cancelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                confirmed = false;
                setVisible(false);
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(okButton);
        buttons.add(cancelButton);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBorder(BorderFactory.createEmptyBorder(14, 14, 10, 14));
        body.add(messagePanel, BorderLayout.NORTH);
        body.add(form, BorderLayout.CENTER);
        body.add(buttons, BorderLayout.SOUTH);
        getContentPane().add(body);

        getRootPane().setDefaultButton(okButton);
        pack();
        setLocationRelativeTo(owner);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getTag() {
        Object item = tagBox.getEditor().getItem(); // 편집 가능한 콤보박스: 직접 입력한 글자
        return item == null ? "" : item.toString();
    }

    public String getMemo() {
        return memoArea.getText();
    }
}
