package jp.ac.meijou.android.project_c.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import jp.ac.meijou.android.project_c.data.RecordRepository;

/** 表示用フォーマット */
public final class Fmt {
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("M月d日（E）", Locale.JAPAN);
    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("M月d日", Locale.JAPAN);

    private Fmt() {}

    /** 22:04 のような「分:秒」 */
    public static String duration(long sec) {
        return String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60);
    }

    public static String hm(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(HM);
    }

    public static String range(long from, long to) {
        return hm(from) + " 〜 " + hm(to);
    }

    /** 今日 / 昨日 / 9月1日（火） */
    public static String dayHeader(LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.equals(today)) return "今日";
        if (date.equals(today.minusDays(1))) return "昨日";
        return date.format(DAY);
    }

    public static String monthDay(long millis) {
        return RecordRepository.toDate(millis).format(MD);
    }

    /** 2時間前 / 昨日 など */
    public static String relative(long millis) {
        long diff = System.currentTimeMillis() - millis;
        long min = diff / 60_000;
        if (min < 1) return "たった今";
        if (min < 60) return min + "分前";
        long hour = min / 60;
        if (hour < 24) return hour + "時間前";
        long days = java.time.temporal.ChronoUnit.DAYS.between(
                RecordRepository.toDate(millis), LocalDate.now());
        if (days <= 1) return "昨日";
        return days + "日前";
    }
}
