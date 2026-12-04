package jp.ac.meijou.android.project_c.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import jp.ac.meijou.android.project_c.R;

/**
 * 「みんな」タブのデータ。
 * サーバーがまだ無いので、サンプル投稿＋自分が「匿名で公開」にした記録を表示する。
 */
public class FeedRepository {
    private static final String[] ADJ = {"ぬるい", "しずかな", "ねむい", "まるい", "ちいさな", "やさしい", "ふわふわ", "あたらしい", "のんびり"};
    private static final String[] NOUN = {"コーヒー", "ほうき", "ぞうきん", "バケツ", "スポンジ", "ねこ", "まど", "せっけん", "ゆうぐれ"};

    private final Context context;
    private final SharedPreferences prefs;

    public FeedRepository(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences("feed", Context.MODE_PRIVATE);
    }

    /** 自動生成された自分のニックネーム（初回に決まる） */
    public String getMyNickname() {
        String n = prefs.getString("nickname", null);
        if (n == null) {
            Random r = new Random();
            n = ADJ[r.nextInt(ADJ.length)] + NOUN[r.nextInt(NOUN.length)];
            prefs.edit().putString("nickname", n).apply();
        }
        return n;
    }

    public List<FeedPost> getPosts() {
        List<FeedPost> list = new ArrayList<>();
        long now = System.currentTimeMillis();
        long base = prefs.getLong("sample_base", 0);
        if (base == 0) {
            base = now;
            prefs.edit().putLong("sample_base", base).apply();
        }
        list.add(sample("s1", "ぬるいコーヒー", "浴室", base - 2 * 3600_000L, 24 * 60 + 10,
                R.drawable.test_image0, R.drawable.test_image1, 12, "カビ取りがんばった"));
        list.add(sample("s2", "たたみかけ", "ベランダ", base - 5 * 3600_000L, 8 * 60 + 45,
                R.drawable.test_image2, R.drawable.test_image3, 5, ""));
        list.add(sample("s3", "ゆうぐれ", "廊下", base - 26 * 3600_000L, 15 * 60 + 2,
                R.drawable.test_image4, R.drawable.test_image5, 8, "ワックスまでかけた"));

        String me = getMyNickname();
        for (CleaningRecord r : RecordRepository.get(context).getAll()) {
            if (!r.isPublic) continue;
            FeedPost p = new FeedPost();
            p.id = "r" + r.id;
            p.nickname = me;
            p.place = r.place;
            p.time = r.afterTime;
            p.durationSec = r.durationSec;
            p.comment = r.comment;
            p.beforePath = r.beforePath;
            p.afterPath = r.afterPath;
            p.mine = true;
            applyOtsukare(p);
            list.add(p);
        }
        list.sort((a, b) -> Long.compare(b.time, a.time));
        return list;
    }

    private FeedPost sample(String id, String nick, String place, long time, long sec,
                            int before, int after, int count, String comment) {
        FeedPost p = new FeedPost();
        p.id = id;
        p.nickname = nick;
        p.place = place;
        p.time = time;
        p.durationSec = sec;
        p.beforeRes = before;
        p.afterRes = after;
        p.otsukare = count;
        p.comment = comment;
        applyOtsukare(p);
        return p;
    }

    private void applyOtsukare(FeedPost p) {
        p.otsukareByMe = prefs.getBoolean("otsu_" + p.id, false);
        if (p.otsukareByMe) p.otsukare++;
    }

    /** おつかれボタン（もう一度押すと取り消し） */
    public void toggleOtsukare(FeedPost p) {
        p.otsukareByMe = !p.otsukareByMe;
        p.otsukare += p.otsukareByMe ? 1 : -1;
        prefs.edit().putBoolean("otsu_" + p.id, p.otsukareByMe).apply();
    }
}
