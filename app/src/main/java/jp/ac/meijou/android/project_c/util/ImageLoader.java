package jp.ac.meijou.android.project_c.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 保存した写真を縮小してImageViewに読み込む簡易ローダー */
public final class ImageLoader {
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(
            (int) (Runtime.getRuntime().maxMemory() / 8)) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private ImageLoader() {}

    /** @param reqPx だいたいの表示サイズ（長辺px） */
    public static void load(ImageView view, String path, int reqPx) {
        if (path == null) {
            view.setTag(null);
            view.setImageDrawable(null);
            return;
        }
        String key = path + "@" + reqPx;
        view.setTag(key);
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        view.setImageDrawable(null);
        EXECUTOR.execute(() -> {
            Bitmap bmp = decode(path, reqPx);
            if (bmp == null) return;
            CACHE.put(key, bmp);
            MAIN.post(() -> {
                if (key.equals(view.getTag())) view.setImageBitmap(bmp);
            });
        });
    }

    /** ファイルから写真を読み込む */
    public static void load(ImageView view, String path) {
        load(view, path, 480);
    }

    public static Bitmap decode(String path, int reqPx) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        int sample = 1;
        int longSide = Math.max(o.outWidth, o.outHeight);
        while (longSide / (sample * 2) >= reqPx) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, o);
    }
}
