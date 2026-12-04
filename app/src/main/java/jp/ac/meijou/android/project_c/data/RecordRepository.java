package jp.ac.meijou.android.project_c.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 掃除記録をアプリ内のJSONファイルに保存・読み込みする。 */
public class RecordRepository {
    private static final String FILE_NAME = "records.json";
    private static final List<String> DEFAULT_PLACES = Arrays.asList(
            "机の上", "キッチンのシンク", "洗面台", "冷蔵庫", "玄関", "浴室", "トイレ", "ベランダ");

    private static RecordRepository instance;

    private final Context context;
    private final List<CleaningRecord> records = new ArrayList<>();

    public static synchronized RecordRepository get(Context context) {
        if (instance == null) instance = new RecordRepository(context.getApplicationContext());
        return instance;
    }

    private RecordRepository(Context context) {
        this.context = context;
        load();
    }

    /** 新しい順の全記録 */
    public synchronized List<CleaningRecord> getAll() {
        List<CleaningRecord> list = new ArrayList<>(records);
        list.sort((a, b) -> Long.compare(b.afterTime, a.afterTime));
        return list;
    }

    /** ある場所の記録（新しい順） */
    public synchronized List<CleaningRecord> getByPlace(String place) {
        List<CleaningRecord> list = new ArrayList<>();
        for (CleaningRecord r : getAll()) if (r.place.equals(place)) list.add(r);
        return list;
    }

    public synchronized CleaningRecord findById(long id) {
        for (CleaningRecord r : records) if (r.id == id) return r;
        return null;
    }

    public synchronized void add(CleaningRecord r) {
        if (r.id == 0) r.id = System.currentTimeMillis();
        records.add(r);
        addPlace(r.place);
        save();
    }

    public synchronized void delete(CleaningRecord r) {
        records.remove(r);
        new File(r.beforePath).delete();
        new File(r.afterPath).delete();
        save();
    }

    // ---- 場所 ----

    public List<String> getPlaces() {
        Set<String> set = new LinkedHashSet<>(DEFAULT_PLACES);
        set.addAll(prefs().getStringSet("custom_places", Collections.emptySet()));
        for (CleaningRecord r : records) set.add(r.place);
        return new ArrayList<>(set);
    }

    public void addPlace(String place) {
        if (DEFAULT_PLACES.contains(place)) return;
        Set<String> set = new HashSet<>(prefs().getStringSet("custom_places", Collections.emptySet()));
        set.add(place);
        prefs().edit().putStringSet("custom_places", set).apply();
    }

    public String getLastPlace() {
        return prefs().getString("last_place", DEFAULT_PLACES.get(0));
    }

    public void setLastPlace(String place) {
        prefs().edit().putString("last_place", place).apply();
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences("kirei", Context.MODE_PRIVATE);
    }

    // ---- 集計 ----

    /** 今日（または昨日）から何日連続で掃除しているか */
    public synchronized int getStreakDays() {
        Set<LocalDate> days = new HashSet<>();
        for (CleaningRecord r : records) days.add(toDate(r.afterTime));
        LocalDate d = LocalDate.now();
        if (!days.contains(d)) d = d.minusDays(1);
        int streak = 0;
        while (days.contains(d)) {
            streak++;
            d = d.minusDays(1);
        }
        return streak;
    }

    /** 今週（月曜はじまり）の {合計分, 回数} */
    public synchronized long[] getThisWeek() {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        long sec = 0, count = 0;
        for (CleaningRecord r : records) {
            if (!toDate(r.afterTime).isBefore(monday)) {
                sec += r.durationSec;
                count++;
            }
        }
        return new long[]{sec / 60, count};
    }

    public static LocalDate toDate(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    // ---- 永続化 ----

    private void load() {
        File f = new File(context.getFilesDir(), FILE_NAME);
        if (!f.exists()) return;
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) f.length()];
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n < 0) break;
                off += n;
            }
            JSONArray arr = new JSONArray(new String(buf, StandardCharsets.UTF_8));
            for (int i = 0; i < arr.length(); i++) {
                records.add(CleaningRecord.fromJson(arr.getJSONObject(i)));
            }
        } catch (IOException | JSONException e) {
            e.printStackTrace();
        }
    }

    private void save() {
        try {
            JSONArray arr = new JSONArray();
            for (CleaningRecord r : records) arr.put(r.toJson());
            File tmp = new File(context.getFilesDir(), FILE_NAME + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(arr.toString().getBytes(StandardCharsets.UTF_8));
            }
            tmp.renameTo(new File(context.getFilesDir(), FILE_NAME));
        } catch (IOException | JSONException e) {
            e.printStackTrace();
        }
    }
}
