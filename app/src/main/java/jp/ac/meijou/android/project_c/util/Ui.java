package jp.ac.meijou.android.project_c.util;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongConsumer;

import jp.ac.meijou.android.project_c.data.RecordRepository;

/** 画面共通の小さな部品 */
public final class Ui {
    private Ui() {}

    /** EdgeToEdge用：システムバーの分だけpaddingを足す */
    public static void applySystemBarPadding(View v) {
        int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(v, (view, insets) -> {
            Insets s = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(l + s.left, t + s.top, r + s.right, b + s.bottom);
            return insets;
        });
    }

    public static int dp(Context c, float dp) {
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }

    /** 場所を選ぶダイアログ（新しい場所の追加つき） */
    public static void pickPlace(Activity activity, String current, Consumer<String> onPicked) {
        RecordRepository repo = RecordRepository.get(activity);
        List<String> places = repo.getPlaces();
        String[] items = new String[places.size() + 1];
        for (int i = 0; i < places.size(); i++) items[i] = places.get(i);
        items[places.size()] = "＋ 新しい場所を追加";
        int checked = places.indexOf(current);
        new MaterialAlertDialogBuilder(activity)
                .setTitle("場所")
                .setSingleChoiceItems(items, checked, (d, which) -> {
                    d.dismiss();
                    if (which < places.size()) {
                        onPicked.accept(places.get(which));
                    } else {
                        addPlace(activity, onPicked);
                    }
                })
                .setNegativeButton("キャンセル", null)
                .show();
    }

    private static void addPlace(Activity activity, Consumer<String> onPicked) {
        EditText input = new EditText(activity);
        input.setHint("例：本棚");
        input.setSingleLine();
        FrameLayout box = new FrameLayout(activity);
        int p = dp(activity, 24);
        box.setPadding(p, dp(activity, 8), p, 0);
        box.addView(input);
        new MaterialAlertDialogBuilder(activity)
                .setTitle("新しい場所")
                .setView(box)
                .setPositiveButton("追加", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    RecordRepository.get(activity).addPlace(name);
                    onPicked.accept(name);
                })
                .setNegativeButton("キャンセル", null)
                .show();
    }

    /** かかった時間を直すダイアログ（分・秒） */
    public static void editDuration(Activity activity, long currentSec, LongConsumer onSet) {
        NumberPicker min = new NumberPicker(activity);
        min.setMinValue(0);
        min.setMaxValue(300);
        min.setValue((int) Math.min(300, currentSec / 60));
        NumberPicker sec = new NumberPicker(activity);
        sec.setMinValue(0);
        sec.setMaxValue(59);
        sec.setValue((int) (currentSec % 60));

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER);
        row.addView(min);
        row.addView(label(activity, "分"));
        row.addView(sec);
        row.addView(label(activity, "秒"));

        new MaterialAlertDialogBuilder(activity)
                .setTitle("かかった時間を直す")
                .setView(row)
                .setPositiveButton("OK", (d, w) -> onSet.accept(min.getValue() * 60L + sec.getValue()))
                .setNegativeButton("キャンセル", null)
                .show();
    }

    private static TextView label(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(16);
        t.setPadding(dp(c, 8), 0, dp(c, 16), 0);
        return t;
    }

    /** 写真を全画面で見る */
    public static void showPhoto(Activity activity, String path) {
        Dialog dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(activity);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackgroundColor(Color.BLACK);
        iv.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ImageLoader.load(iv, path, 1600);
        iv.setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(iv);
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        dialog.show();
    }

}
