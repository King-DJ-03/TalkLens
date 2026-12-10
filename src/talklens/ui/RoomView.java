package talklens.ui;

import talklens.service.Workspace;

/**
 * 대화를 새로 불러오거나 설정이 바뀌었을 때 다시 그려야 하는 화면.
 * MainFrame은 모든 탭을 RoomView 타입 하나의 리스트로 관리하고 showRoom()을 똑같이 호출한다. (인터페이스로 다형성)
 */
public interface RoomView {
    /** workspace.getRoom()이 null이면 "대화를 열어주세요" 상태를 보여준다. */
    void showRoom(Workspace workspace);
}
