package talklens.ui.panel;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import talklens.exception.DataNotFoundException;
import talklens.exception.InvalidInputException;
import talklens.service.SettingsManager;
import talklens.service.Workspace;
import talklens.ui.MainFrame;
import talklens.ui.RoomView;
import talklens.ui.chart.ChartColors;

/**
 * [설정] 탭. 단어 순위에서 뺄 불용어와, 이름을 하나로 합칠 별명 규칙을 추가·삭제한다.
 * 바뀐 설정은 바로 data 폴더의 파일에 저장되고, 다음에 프로그램을 켜도 그대로 남는다.
 */
public class SettingsPanel extends JPanel implements RoomView {
    private static final long serialVersionUID = 1L;

    private final MainFrame frame;
    private final SettingsManager settings;

    private final JList<String> stopwordList = new JList<>();
    private final JTextField stopwordField = new JTextField(12);

    private final JList<String> aliasList = new JList<>();
    private final ArrayList<String> aliasKeys = new ArrayList<>(); // aliasList의 i번째 줄 = aliasKeys의 i번째 별명
    private final JComboBox<String> aliasBox = new JComboBox<>();
    private final JComboBox<String> realNameBox = new JComboBox<>();

    public SettingsPanel(MainFrame frame, SettingsManager settings, String dataPath) {
        this.frame = frame;
        this.settings = settings;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel columns = new JPanel(new GridLayout(1, 2, 12, 0));
        columns.add(makeStopwordSection());
        columns.add(makeAliasSection());
        add(columns, BorderLayout.CENTER);

        JLabel saved = new JLabel("설정은 바뀔 때마다 " + dataPath + " 폴더의 stopwords.txt, aliases.csv에 바로 저장됩니다.");
        saved.setForeground(ChartColors.SUBTEXT);
        add(saved, BorderLayout.SOUTH);
    }

    private JPanel makeStopwordSection() {
        JPanel section = new JPanel(new BorderLayout(0, 6));
        section.setBorder(BorderFactory.createTitledBorder("불용어 (단어 순위에서 뺄 단어)"));

        JLabel help = new JLabel("<html>\"그냥\", \"근데\"처럼 의미 없이 많이 나오는 단어를 등록하면<br>[단어] 탭과 보고서의 순위에서 빠집니다.</html>");
        help.setForeground(ChartColors.SUBTEXT);
        section.add(help, BorderLayout.NORTH);

        stopwordList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stopwordList.setToolTipText("Delete 키로 삭제");
        section.add(new JScrollPane(stopwordList), BorderLayout.CENTER);

        JButton add = new JButton("추가");
        JButton remove = new JButton("선택 삭제");
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.add(stopwordField);
        row.add(add);
        row.add(remove);
        section.add(row, BorderLayout.SOUTH);

        ActionListener addAction = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addStopword();
            }
        };
        add.addActionListener(addAction);
        stopwordField.addActionListener(addAction); // Enter
        remove.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                removeStopword();
            }
        });
        stopwordList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    removeStopword();
                }
            }
        });
        return section;
    }

    private JPanel makeAliasSection() {
        JPanel section = new JPanel(new BorderLayout(0, 6));
        section.setBorder(BorderFactory.createTitledBorder("별명 병합 (같은 사람의 다른 이름 합치기)"));

        JLabel help = new JLabel("<html>대화 중에 이름을 바꾼 사람을 한 사람으로 셉니다.<br>예: \"민수(폰)\" → \"민수\"</html>");
        help.setForeground(ChartColors.SUBTEXT);
        section.add(help, BorderLayout.NORTH);

        aliasList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        aliasList.setToolTipText("Delete 키로 삭제");
        section.add(new JScrollPane(aliasList), BorderLayout.CENTER);

        aliasBox.setEditable(true);
        aliasBox.setPrototypeDisplayValue("가나다라마바사아");
        realNameBox.setPrototypeDisplayValue("가나다라마바사아");
        realNameBox.setEditable(true);
        aliasBox.setToolTipText("파일에 적힌 다른 이름 (목록에서 고르거나 입력)");
        realNameBox.setToolTipText("합쳐서 보여줄 이름");
        JButton add = new JButton("추가");
        JButton remove = new JButton("선택 삭제");
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.add(aliasBox);
        row.add(new JLabel("→"));
        row.add(realNameBox);
        row.add(add);
        row.add(remove);
        section.add(row, BorderLayout.SOUTH);

        add.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addAlias();
            }
        });
        remove.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                removeAlias();
            }
        });
        aliasList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    removeAlias();
                }
            }
        });
        return section;
    }

    @Override
    public void showRoom(Workspace workspace) {
        stopwordList.setListData(new Vector<String>(settings.getSortedStopwords()));

        aliasKeys.clear();
        aliasKeys.addAll(settings.getAliases().keySet());
        Collections.sort(aliasKeys);
        Vector<String> rows = new Vector<>();
        for (String alias : aliasKeys) {
            rows.add(alias + "  →  " + settings.getAliases().get(alias));
        }
        aliasList.setListData(rows);

        // 별명 후보는 "병합 전" 원래 이름들이어야 하므로 파일에서 읽은 그대로의 대화방을 쓴다.
        aliasBox.removeAllItems();
        realNameBox.removeAllItems();
        if (workspace.getLastResult() != null) {
            for (String name : workspace.getLastResult().getRoom().getParticipants()) {
                aliasBox.addItem(name);
                realNameBox.addItem(name);
            }
        }
        aliasBox.setSelectedItem("");
        realNameBox.setSelectedItem("");
    }

    private void addStopword() {
        try {
            settings.addStopword(stopwordField.getText());
            stopwordField.setText("");
            frame.showStatus("불용어를 추가했습니다. 단어 순위를 다시 계산했습니다.");
        } catch (InvalidInputException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "불용어 추가", JOptionPane.WARNING_MESSAGE);
        } catch (IOException e) {
            showSaveError(e);
        }
        stopwordField.requestFocus();
    }

    private void removeStopword() {
        String word = stopwordList.getSelectedValue();
        if (word == null) {
            JOptionPane.showMessageDialog(frame, "삭제할 단어를 목록에서 고르세요.", "불용어 삭제", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            settings.removeStopword(word);
            frame.showStatus("'" + word + "'을(를) 불용어에서 뺐습니다.");
        } catch (DataNotFoundException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "불용어 삭제", JOptionPane.WARNING_MESSAGE);
        } catch (IOException e) {
            showSaveError(e);
        }
    }

    private void addAlias() {
        String alias = textOf(aliasBox);
        String realName = textOf(realNameBox);
        try {
            settings.addAlias(alias, realName);
            frame.showStatus("'" + alias + "'을(를) '" + realName + "'(으)로 합쳤습니다.");
        } catch (InvalidInputException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "별명 추가", JOptionPane.WARNING_MESSAGE);
        } catch (IOException e) {
            showSaveError(e);
        }
    }

    private void removeAlias() {
        int index = aliasList.getSelectedIndex();
        if (index < 0) {
            JOptionPane.showMessageDialog(frame, "삭제할 규칙을 목록에서 고르세요.", "별명 삭제", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String alias = aliasKeys.get(index);
        try {
            settings.removeAlias(alias);
            frame.showStatus("'" + alias + "' 병합 규칙을 지웠습니다.");
        } catch (DataNotFoundException e) {
            JOptionPane.showMessageDialog(frame, e.getMessage(), "별명 삭제", JOptionPane.WARNING_MESSAGE);
        } catch (IOException e) {
            showSaveError(e);
        }
    }

    private static String textOf(JComboBox<String> box) {
        Object item = box.getEditor().getItem();
        return item == null ? "" : item.toString();
    }

    private void showSaveError(IOException e) {
        JOptionPane.showMessageDialog(frame, "설정 파일에 저장하지 못했습니다. 변경은 취소되었습니다.\n" + e.getMessage(),
                "저장 오류", JOptionPane.ERROR_MESSAGE);
    }
}
