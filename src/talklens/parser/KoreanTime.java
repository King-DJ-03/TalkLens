package talklens.parser;

import java.time.LocalTime;

import talklens.exception.ChatParseException;

/**
 * "오전/오후 h:mm" 표기를 24시간 시각으로 바꾼다.
 * 주의: 오전 12:30 은 00:30, 오후 12:30 은 12:30 이다.
 */
final class KoreanTime {

    private KoreanTime() {
    }

    static LocalTime of(String amPm, int hour, int minute) throws ChatParseException {
        if (hour < 1 || hour > 12 || minute < 0 || minute > 59) {
            throw new ChatParseException("잘못된 시각: " + amPm + " " + hour + ":" + minute);
        }
        int hour24 = hour % 12; // 12시는 0으로
        if ("오후".equals(amPm)) {
            hour24 += 12;
        } else if (!"오전".equals(amPm)) {
            throw new ChatParseException("오전/오후 표기가 아닙니다: " + amPm);
        }
        return LocalTime.of(hour24, minute);
    }
}
