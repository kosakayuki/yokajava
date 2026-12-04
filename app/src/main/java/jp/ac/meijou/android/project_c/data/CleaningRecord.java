package jp.ac.meijou.android.project_c.data;

import org.json.JSONException;
import org.json.JSONObject;

/** 1回分の掃除記録（掃除前・掃除後の写真とかかった時間）。 */
public class CleaningRecord {
    public long id;
    public String place;
    public String beforePath;
    public String afterPath;
    /** 掃除前を撮影した時刻 (epoch ms) */
    public long beforeTime;
    /** 掃除後を撮影した時刻 (epoch ms) */
    public long afterTime;
    /** かかった時間（秒）。休憩時間は含まない。 */
    public long durationSec;
    public String comment = "";
    public boolean isPublic;

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("place", place);
        o.put("beforePath", beforePath);
        o.put("afterPath", afterPath);
        o.put("beforeTime", beforeTime);
        o.put("afterTime", afterTime);
        o.put("durationSec", durationSec);
        o.put("comment", comment);
        o.put("isPublic", isPublic);
        return o;
    }

    public static CleaningRecord fromJson(JSONObject o) {
        CleaningRecord r = new CleaningRecord();
        r.id = o.optLong("id");
        r.place = o.optString("place");
        r.beforePath = o.optString("beforePath");
        r.afterPath = o.optString("afterPath");
        r.beforeTime = o.optLong("beforeTime");
        r.afterTime = o.optLong("afterTime");
        r.durationSec = o.optLong("durationSec");
        r.comment = o.optString("comment", "");
        r.isPublic = o.optBoolean("isPublic");
        return r;
    }
}
