package jp.ac.meijou.android.project_c.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 進行中の掃除（掃除前を撮ってから保存するまで）。
 * 時刻をSharedPreferencesに保存するので、アプリを閉じても計測は続く。
 */
public class CleaningSession {
    private final SharedPreferences prefs;

    public CleaningSession(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    public boolean isActive() {
        return prefs.getBoolean("active", false);
    }

    public void start(String place, String beforePath, long now) {
        prefs.edit().clear()
                .putBoolean("active", true)
                .putString("place", place)
                .putString("beforePath", beforePath)
                .putLong("beforeTime", now)
                .putLong("accumulated", 0)
                .putLong("runningSince", now)
                .apply();
    }

    public String getPlace() { return prefs.getString("place", ""); }
    public void setPlace(String place) { prefs.edit().putString("place", place).apply(); }
    public String getBeforePath() { return prefs.getString("beforePath", null); }
    public long getBeforeTime() { return prefs.getLong("beforeTime", 0); }
    public String getAfterPath() { return prefs.getString("afterPath", null); }
    public long getAfterTime() { return prefs.getLong("afterTime", 0); }

    public boolean isPaused() {
        return prefs.getLong("runningSince", 0) == 0;
    }

    /** 休憩を除いた経過時間 (ms) */
    public long getElapsedMs() {
        long acc = prefs.getLong("accumulated", 0);
        long since = prefs.getLong("runningSince", 0);
        return since == 0 ? acc : acc + (System.currentTimeMillis() - since);
    }

    public void pause() {
        if (isPaused()) return;
        prefs.edit()
                .putLong("accumulated", getElapsedMs())
                .putLong("runningSince", 0)
                .apply();
    }

    public void resume() {
        if (!isPaused()) return;
        prefs.edit().putLong("runningSince", System.currentTimeMillis()).apply();
    }

    /** 掃除後を撮影した：タイマーを止めて写真を記録 */
    public void finish(String afterPath, long now) {
        pause();
        prefs.edit().putString("afterPath", afterPath).putLong("afterTime", now).apply();
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
