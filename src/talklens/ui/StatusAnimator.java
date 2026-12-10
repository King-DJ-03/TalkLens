package talklens.ui;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

/**
 * 파일을 불러오는 동안 상태 표시줄에 "불러오는 중..." 점을 움직이는 스레드. (13장 Thread 상속)
 * finish()는 flag를 내리고 interrupt()로 sleep 중인 스레드를 깨워 종료시킨다. (예제 13-5, 13-6)
 *
 * 스윙 컴포넌트는 이벤트 분배 스레드에서만 바꾸는 것이 안전하므로,
 * 레이블 글자를 바꿀 때는 SwingUtilities.invokeLater()로 이벤트 분배 스레드에 부탁한다.
 */
public class StatusAnimator extends Thread {
    private static final int INTERVAL_MS = 300;

    private final JLabel label;
    private final String text;
    private volatile boolean running = true;

    public StatusAnimator(JLabel label, String text) {
        this.label = label;
        this.text = text;
        setDaemon(true); // 프로그램이 끝날 때 이 스레드가 종료를 막지 않도록
    }

    @Override
    public void run() {
        int dots = 0;
        while (running) {
            final String message = " " + text + ".".repeat(dots % 4);
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    if (running) { // 이미 끝났으면 최종 상태 문구를 덮어쓰지 않는다
                        label.setText(message);
                    }
                }
            });
            dots++;
            try {
                Thread.sleep(INTERVAL_MS);
            } catch (InterruptedException e) {
                return; // finish()가 interrupt()를 호출하면 바로 종료
            }
        }
    }

    public void finish() {
        running = false;
        interrupt();
    }
}
