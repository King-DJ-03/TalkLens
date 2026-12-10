package talklens;

import java.io.File;
import java.util.ArrayList;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import talklens.service.Workspace;
import talklens.ui.MainFrame;

/**
 * TalkLens 시작점.
 * 사용법: java -cp out talklens.Main [처음에 열 대화 파일]
 *
 * 스윙 화면은 이벤트 분배 스레드에서 만들어야 하므로 SwingUtilities.invokeLater()로 넘긴다.
 */
public class Main {
    private static final File DATA_DIR = new File("data");

    public static void main(String[] args) {
        final String initialPath = args.length > 0 ? args[0] : null;
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); // 운영체제 기본 모양
        } catch (Exception e) {
            // 실패해도 자바 기본 모양으로 그대로 실행된다.
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Workspace workspace = new Workspace(DATA_DIR);
                ArrayList<String> warnings = workspace.loadSavedData();
                MainFrame frame = new MainFrame(workspace);
                frame.setVisible(true);
                if (!warnings.isEmpty()) {
                    JOptionPane.showMessageDialog(frame, "저장된 데이터를 읽다가 문제가 있는 줄을 건너뛰었습니다.\n\n"
                            + String.join("\n", warnings), "저장 데이터 경고", JOptionPane.WARNING_MESSAGE);
                }
                if (initialPath != null) {
                    frame.loadChat(new File(initialPath));
                }
            }
        });
    }
}
