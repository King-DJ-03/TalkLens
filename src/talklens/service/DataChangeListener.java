package talklens.service;

/**
 * 북마크나 설정이 바뀌었을 때 알림을 받는 리스너. (10장 이벤트 리스너와 같은 구조)
 * 화면(패널)이 이 인터페이스를 구현해 등록해 두면, 데이터가 바뀔 때마다 dataChanged()가 호출된다.
 */
public interface DataChangeListener {
    void dataChanged();
}
