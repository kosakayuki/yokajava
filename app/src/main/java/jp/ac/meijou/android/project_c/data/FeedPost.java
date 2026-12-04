package jp.ac.meijou.android.project_c.data;

/** 「みんな」に表示する投稿 */
public class FeedPost {
    public String id;
    public String nickname;
    public String place;
    public long time;
    public long durationSec;
    public String comment = "";
    /** 画像：ファイルパス or drawableリソース */
    public String beforePath, afterPath;
    public int beforeRes, afterRes;
    public int otsukare;
    public boolean otsukareByMe;
    public boolean mine;
}
