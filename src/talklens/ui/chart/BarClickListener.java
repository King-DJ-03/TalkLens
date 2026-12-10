package talklens.ui.chart;

/**
 * 막대그래프의 막대를 클릭했을 때 호출되는 리스너. (10장 이벤트 리스너를 직접 정의)
 * ActionListener처럼 인터페이스로 만들어 두면, 막대를 클릭했을 때 할 일을 그래프 밖에서 정할 수 있다.
 */
public interface BarClickListener {
    void barClicked(String label, double value);
}
