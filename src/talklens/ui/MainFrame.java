package talklens.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

import talklens.exception.UnsupportedFormatException;
import talklens.model.ChatRoom;
import talklens.parser.ParseResult;
import talklens.service.DataChangeListener;
import talklens.service.Workspace;
import talklens.storage.ReportExporter;
import talklens.ui.chart.BarClickListener;
import talklens.ui.chart.ChartColors;
import talklens.ui.panel.AwardPanel;
import talklens.ui.panel.BookmarkPanel;
import talklens.ui.panel.FlowPanel;
import talklens.ui.panel.OverviewPanel;
import talklens.ui.panel.SearchPanel;
import talklens.ui.panel.SettingsPanel;
import talklens.ui.panel.TimePanel;
import talklens.ui.panel.WordPanel;

/**
 * TalkLens 메인 창. (9장 JFrame, BorderLayout / 14장 메뉴, 툴바, 팝업 다이얼로그, 파일 다이얼로그)
 *
 * 화면 구성
 *   NORTH  : 툴바 (열기 / 샘플 / 보고서 저장)
 *   CENTER : 탭 8개 (개요, 단어, 시간, 대화 흐름, 어워드, 검색, 북마크, 설정)
 *   SOUTH  : 상태 표시줄
 *
 * 큰 파일을 읽는 동안 화면이 멈추지 않도록 파일 읽기는 별도 스레드(LoadTask)에서 하고,
 * 끝나면 SwingUtilities.invokeLater()로 화면 갱신을 이벤트 분배 스레드에 넘긴다. (13장 스레드)
 */
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String APP_NAME = "TalkLens - 카카오톡 대화 분석기";
    private static final String DEFAULT_SAMPLE = "sample/demo_chat.txt";
    private static final int TAB_SEARCH = 5;

    private final Workspace workspace;
    private final ArrayList<RoomView> views = new ArrayList<>(); // 모든 탭을 RoomView 하나의 타입으로 관리
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel statusLabel = new JLabel(" 준비");
    private final JLabel bookmarkCountLabel = new JLabel();
    private final SearchPanel searchPanel;
    private final ArrayList<JMenuItem> loadMenuItems = new ArrayList<>();
    private final ArrayList<JButton> loadButtons = new ArrayList<>();
    private File lastDirectory = new File("sample");
    private boolean loading;

    public MainFrame(Workspace workspace) {
        super(APP_NAME);
        this.workspace = workspace;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // 단어 막대를 클릭하면 검색 탭으로 넘어가 그 단어를 검색한다.
        BarClickListener onWordClick = new BarClickListener() {
            @Override
            public void barClicked(String label, double value) {
                searchKeyword(label);
            }
        };
        searchPanel = new SearchPanel(this);
        addTab("개요", "메시지 수, 참여자별 비율", new OverviewPanel());
        addTab("단어", "많이 쓴 단어 순위 (막대 클릭 → 검색)", new WordPanel(onWordClick));
        addTab("시간", "시간대별·요일별 활동", new TimePanel());
        addTab("대화 흐름", "누가 대화를 시작하고 누가 빨리 답하나", new FlowPanel());
        addTab("어워드", "단톡방 어워드", new AwardPanel());
        addTab("검색", "키워드·사람·날짜로 메시지 찾기", searchPanel);
        addTab("북마크", "저장한 메시지 관리", new BookmarkPanel(this, workspace.getBookmarks()));
        addTab("설정", "불용어와 별명 병합 규칙", new SettingsPanel(this, workspace.getSettings(), workspace.getDataDir().getName()));

        setJMenuBar(createMenuBar());
        getContentPane().add(createToolBar(), BorderLayout.NORTH);
        getContentPane().add(tabs, BorderLayout.CENTER);
        getContentPane().add(createStatusBar(), BorderLayout.SOUTH);

        // 설정(불용어·별명)이 바뀌면 별명을 다시 적용하고 모든 탭을 다시 그린다.
        workspace.getSettings().addListener(new DataChangeListener() {
            @Override
            public void dataChanged() {
                workspace.reapplyAliases();
                refreshAll();
            }
        });
        workspace.getBookmarks().addListener(new DataChangeListener() {
            @Override
            public void dataChanged() {
                updateBookmarkCount();
            }
        });

        refreshAll();
        updateBookmarkCount();
        setMinimumSize(new Dimension(900, 600));
        setSize(1150, 760);
        setLocationRelativeTo(null);
    }

    private void addTab(String title, String tip, JPanel panel) {
        tabs.addTab(title, null, panel, tip);
        views.add((RoomView) panel);
    }

    // ------------------------------------------------------------------ 메뉴, 툴바, 상태 표시줄

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu fileMenu = new JMenu("파일");
        fileMenu.setMnemonic(KeyEvent.VK_F);
        JMenuItem open = new JMenuItem("대화 열기...");
        open.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
        JMenuItem sample = new JMenuItem("예제 대화 열기");
        JMenuItem report = new JMenuItem("분석 보고서 저장...");
        report.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
        JMenuItem exit = new JMenuItem("종료");
        fileMenu.add(open);
        fileMenu.add(sample);
        fileMenu.addSeparator();
        fileMenu.add(report);
        fileMenu.addSeparator();
        fileMenu.add(exit);
        loadMenuItems.add(open);
        loadMenuItems.add(sample);

        JMenu viewMenu = new JMenu("보기");
        for (int i = 0; i < tabs.getTabCount(); i++) {
            final int index = i;
            JMenuItem item = new JMenuItem(tabs.getTitleAt(i));
            item.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.CTRL_DOWN_MASK)); // Ctrl+1 ~ Ctrl+8
            item.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    tabs.setSelectedIndex(index);
                }
            });
            viewMenu.add(item);
        }

        JMenu helpMenu = new JMenu("도움말");
        JMenuItem usage = new JMenuItem("사용법");
        JMenuItem about = new JMenuItem("TalkLens 정보");
        helpMenu.add(usage);
        helpMenu.add(about);

        bar.add(fileMenu);
        bar.add(viewMenu);
        bar.add(helpMenu);

        open.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chooseAndLoad();
            }
        });
        sample.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadChat(new File(DEFAULT_SAMPLE));
            }
        });
        report.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportReport();
            }
        });
        exit.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
                System.exit(0);
            }
        });
        usage.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(MainFrame.this, USAGE, "사용법", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        about.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(MainFrame.this,
                        "TalkLens 1.0\n카카오톡 대화 내보내기 파일 분석기\n\n문제해결및실습: JAVA 개인 프로젝트\n"
                        + "대화 파일은 이 컴퓨터에서만 읽고, 어디에도 전송하지 않습니다.",
                        "TalkLens 정보", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        return bar;
    }

    private JToolBar createToolBar() {
        JToolBar toolBar = new JToolBar("TalkLens 도구");
        toolBar.setFloatable(false);
        JButton open = new JButton("대화 열기");
        open.setToolTipText("카카오톡에서 내보낸 대화 파일(.txt)을 엽니다 (Ctrl+O)");
        JButton sample = new JButton("예제 대화");
        sample.setToolTipText(DEFAULT_SAMPLE + " 를 엽니다");
        JButton report = new JButton("보고서 저장");
        report.setToolTipText("분석 결과를 텍스트 보고서로 저장합니다 (Ctrl+S)");
        toolBar.add(open);
        toolBar.addSeparator();
        toolBar.add(sample);
        toolBar.addSeparator();
        toolBar.add(report);
        loadButtons.add(open);
        loadButtons.add(sample);

        open.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chooseAndLoad();
            }
        });
        sample.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadChat(new File(DEFAULT_SAMPLE));
            }
        });
        report.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportReport();
            }
        });
        return toolBar;
    }

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ChartColors.GRID),
                BorderFactory.createEmptyBorder(3, 6, 3, 10)));
        bookmarkCountLabel.setForeground(ChartColors.SUBTEXT);
        bookmarkCountLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        bar.add(statusLabel, BorderLayout.CENTER);
        bar.add(bookmarkCountLabel, BorderLayout.EAST);
        return bar;
    }

    // ------------------------------------------------------------------ 다른 화면에서 부르는 메소드

    public void showStatus(String message) {
        statusLabel.setText(" " + message);
    }

    public void searchKeyword(String word) {
        tabs.setSelectedIndex(TAB_SEARCH);
        searchPanel.searchKeyword(word);
        showStatus("'" + word + "'이(가) 들어간 메시지를 검색했습니다.");
    }

    /** 모든 탭을 현재 데이터로 다시 그린다. 인터페이스 덕분에 탭 종류와 상관없이 같은 코드로 부를 수 있다. */
    public void refreshAll() {
        for (RoomView view : views) {
            view.showRoom(workspace);
        }
        ChatRoom room = workspace.getRoom();
        setTitle(room == null ? APP_NAME : room.getName() + " - TalkLens");
    }

    private void updateBookmarkCount() {
        bookmarkCountLabel.setText("북마크 " + workspace.getBookmarks().size() + "개");
    }

    // ------------------------------------------------------------------ 대화 불러오기 (스레드)

    private void chooseAndLoad() {
        JFileChooser chooser = new JFileChooser(lastDirectory);
        chooser.setDialogTitle("카카오톡 대화 파일 열기");
        chooser.setFileFilter(new FileNameExtensionFilter("텍스트 파일 (*.txt)", "txt"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            lastDirectory = file.getParentFile();
            loadChat(file);
        }
    }

    /** 파일 읽기를 새 스레드에 맡긴다. 이벤트 분배 스레드에서 불러야 한다. */
    public void loadChat(File file) {
        if (loading) {
            return;
        }
        loading = true;
        setLoadControlsEnabled(false);
        StatusAnimator animator = new StatusAnimator(statusLabel, "'" + file.getName() + "' 불러오는 중");
        animator.start();
        Thread worker = new Thread(new LoadTask(file, animator), "chat-loader");
        worker.start();
    }

    /**
     * 파일을 읽는 작업. Runnable을 구현한 내부 클래스로, 바깥 클래스(MainFrame)의 필드와 메소드를 그대로 쓸 수 있다.
     * run()은 작업 스레드에서 실행되므로 화면은 건드리지 않고, 결과만 invokeLater로 넘긴다.
     */
    private class LoadTask implements Runnable {
        private final File file;
        private final StatusAnimator animator;

        LoadTask(File file, StatusAnimator animator) {
            this.file = file;
            this.animator = animator;
        }

        @Override
        public void run() {
            try {
                final ParseResult result = workspace.loadChat(file);
                finish(new Runnable() {
                    @Override
                    public void run() {
                        onLoaded(file, result);
                    }
                });
            } catch (FileNotFoundException e) {
                fail("파일을 찾을 수 없습니다.\n" + file.getPath());
            } catch (UnsupportedFormatException e) {
                fail(e.getMessage());
            } catch (IOException e) {
                fail("파일을 읽는 중 오류가 났습니다.\n" + e.getMessage());
            }
        }

        private void fail(final String message) {
            finish(new Runnable() {
                @Override
                public void run() {
                    showStatus("불러오지 못했습니다: " + file.getName());
                    JOptionPane.showMessageDialog(MainFrame.this, message, "대화 파일 열기 실패", JOptionPane.ERROR_MESSAGE);
                }
            });
        }

        private void finish(final Runnable uiWork) {
            animator.finish();
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    loading = false;
                    setLoadControlsEnabled(true);
                    uiWork.run();
                }
            });
        }
    }

    private void onLoaded(File file, ParseResult result) {
        refreshAll();
        tabs.setSelectedIndex(0);
        ChatRoom room = workspace.getRoom();
        showStatus(String.format("'%s' 불러옴 · 메시지 %,d개 · 참여자 %d명 · %s 형식",
                file.getName(), room.getMessageCount(), room.getParticipants().size(), result.getFormatName()));

        List<Integer> failed = result.getFailedLineNumbers();
        if (room.isEmpty()) {
            JOptionPane.showMessageDialog(this, "파일에서 메시지를 하나도 찾지 못했습니다.\n카카오톡 PC 버전에서 내보낸 파일인지 확인하세요.",
                    "메시지 없음", JOptionPane.WARNING_MESSAGE);
        } else if (!failed.isEmpty()) {
            StringBuffer lines = new StringBuffer();
            for (int i = 0; i < failed.size() && i < 10; i++) {
                lines.append(i == 0 ? "" : ", ").append(failed.get(i));
            }
            if (failed.size() > 10) {
                lines.append(" 외 ").append(failed.size() - 10).append("줄");
            }
            JOptionPane.showMessageDialog(this, "해석하지 못한 줄이 " + failed.size() + "개 있어서 건너뛰었습니다.\n줄 번호: " + lines,
                    "일부 줄 건너뜀", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void setLoadControlsEnabled(boolean enabled) {
        for (JMenuItem item : loadMenuItems) {
            item.setEnabled(enabled);
        }
        for (JButton button : loadButtons) {
            button.setEnabled(enabled);
        }
    }

    // ------------------------------------------------------------------ 보고서 저장

    private void exportReport() {
        ChatRoom room = workspace.getRoom();
        if (room == null) {
            JOptionPane.showMessageDialog(this, "먼저 대화 파일을 불러오세요.", "보고서 저장", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "참여자 이름을 '참여자 A, B, ...'로 가려서 저장할까요?\n(다른 사람에게 보여줄 보고서라면 '예'를 권장합니다)",
                "익명 보고서", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer == JOptionPane.CANCEL_OPTION || answer == JOptionPane.CLOSED_OPTION) {
            return;
        }
        boolean anonymous = answer == JOptionPane.YES_OPTION;

        File reportDir = new File("reports");
        if (!reportDir.exists() && !reportDir.mkdirs()) {
            reportDir = new File(".");
        }
        JFileChooser chooser = new JFileChooser(reportDir);
        chooser.setDialogTitle("보고서 저장");
        chooser.setFileFilter(new FileNameExtensionFilter("텍스트 파일 (*.txt)", "txt"));
        chooser.setSelectedFile(new File(reportDir, anonymous ? "talklens_익명_report.txt" : safeFileName(room.getName()) + "_report.txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        if (!target.getName().toLowerCase().endsWith(".txt")) {
            target = new File(target.getParentFile(), target.getName() + ".txt");
        }
        if (target.exists()) {
            int overwrite = JOptionPane.showConfirmDialog(this, target.getName() + " 파일이 이미 있습니다. 덮어쓸까요?",
                    "덮어쓰기 확인", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (overwrite != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            HashSet<String> otherNames = new HashSet<>(workspace.getSettings().getAliases().keySet());
            otherNames.addAll(workspace.getSettings().getAliases().values());
            if (workspace.getLastResult() != null) {
                otherNames.addAll(workspace.getLastResult().getRoom().getParticipants()); // 병합 전 이름
            }
            new ReportExporter().export(room, workspace.getSettings().getStopwords(), target, anonymous, otherNames);
            showStatus("보고서를 저장했습니다: " + target.getPath());
            JOptionPane.showMessageDialog(this, "보고서를 저장했습니다.\n" + target.getAbsolutePath(),
                    "보고서 저장", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "보고서를 저장하지 못했습니다.\n" + e.getMessage(),
                    "저장 오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 파일 이름에 쓸 수 없는 글자(\ / : * ? " < > |)를 밑줄로 바꾼다. */
    private static String safeFileName(String name) {
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|]", "_").strip();
        return cleaned.isEmpty() ? "talklens" : cleaned;
    }

    private static final String USAGE =
            "1. 카카오톡 PC 버전에서 대화방 → 메뉴(≡) → '대화 내용 내보내기'로 .txt 파일을 저장합니다.\n"
            + "2. [파일 → 대화 열기] 또는 툴바의 '대화 열기'로 그 파일을 엽니다.\n"
            + "   (먼저 둘러보려면 '예제 대화'를 누르세요.)\n\n"
            + "개요      메시지 수, 참여자별 비율\n"
            + "단어      많이 쓴 단어 순위 (사람별, TOP N) · 막대를 클릭하면 검색\n"
            + "시간      시간대별·요일별 활동, 가장 바빴던 날\n"
            + "대화 흐름  누가 대화를 시작하나, 평균 답장 시간 (새 대화 기준 조절)\n"
            + "어워드     수다왕, 새벽 요정, ㅋㅋ 장인 등 7개 상\n"
            + "검색      키워드·사람·날짜로 찾기 · 더블클릭으로 북마크\n"
            + "북마크     태그별 보기, 수정, 삭제 (data/bookmarks.csv에 저장)\n"
            + "설정      불용어, 별명 병합 규칙 (data 폴더에 저장)\n\n"
            + "Ctrl+S로 분석 결과를 텍스트 보고서로 저장할 수 있습니다. (이름을 가린 익명 보고서 선택 가능)";
}
