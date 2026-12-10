package talklens.analyzer;

import java.time.LocalDate;
import java.util.List;

import talklens.model.Message;

/** 시간 패턴 분석 결과: 시간대별, 요일별, 날짜별 메시지 수 */
public class TimeActivity {
    public static final String[] WEEKDAY_NAMES = {"월", "화", "수", "목", "금", "토", "일"};

    private final int[] byHour = new int[24];
    private final int[] byWeekday = new int[7]; // 0 = 월요일
    private final FrequencyCounter<LocalDate> byDate = new FrequencyCounter<>();

    void add(Message message) {
        byHour[message.getTime().getHour()]++;
        byWeekday[message.getTime().getDayOfWeek().getValue() - 1]++; // 월요일=1 ~ 일요일=7
        byDate.add(message.getTime().toLocalDate());
    }

    public int getHourCount(int hour) {
        return byHour[hour];
    }

    public int getWeekdayCount(int weekdayIndex) {
        return byWeekday[weekdayIndex];
    }

    /** 메시지가 가장 많은 시(0~23). 메시지가 없으면 -1 */
    public int getPeakHour() {
        return indexOfMax(byHour);
    }

    /** 메시지가 가장 많은 요일 인덱스(0=월). 메시지가 없으면 -1 */
    public int getPeakWeekday() {
        return indexOfMax(byWeekday);
    }

    public List<FrequencyCounter.Entry<LocalDate>> getBusiestDays(int n) {
        return byDate.top(n);
    }

    public int getActiveDayCount() {
        return byDate.size();
    }

    private static int indexOfMax(int[] values) {
        int best = -1;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > 0 && (best < 0 || values[i] > values[best])) {
                best = i;
            }
        }
        return best;
    }
}
