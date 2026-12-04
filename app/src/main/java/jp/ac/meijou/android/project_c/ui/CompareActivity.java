package jp.ac.meijou.android.project_c.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.temporal.ChronoUnit;

import jp.ac.meijou.android.project_c.data.CleaningRecord;
import jp.ac.meijou.android.project_c.data.RecordRepository;
import jp.ac.meijou.android.project_c.databinding.ActivityCompareBinding;
import jp.ac.meijou.android.project_c.util.Fmt;
import jp.ac.meijou.android.project_c.util.ImageLoader;
import jp.ac.meijou.android.project_c.util.Ui;

/**
 * 写真を2枚並べて見る画面。
 * ・1件の記録の 掃除前 / 掃除後
 * ・はじめての記録（掃除前）と 今（最新の掃除後）
 */
public class CompareActivity extends AppCompatActivity {
    private static final String EXTRA_A = "a", EXTRA_B = "b";

    public static Intent intentRecord(Context c, long id) {
        return new Intent(c, CompareActivity.class).putExtra(EXTRA_A, id);
    }

    public static Intent intentFirstVsNow(Context c, long firstId, long latestId) {
        return new Intent(c, CompareActivity.class).putExtra(EXTRA_A, firstId).putExtra(EXTRA_B, latestId);
    }

    private ActivityCompareBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCompareBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarPadding(binding.main);
        binding.topBar.back.setOnClickListener(v -> finish());

        RecordRepository repo = RecordRepository.get(this);
        CleaningRecord a = repo.findById(getIntent().getLongExtra(EXTRA_A, -1));
        if (a == null) {
            finish();
            return;
        }
        long bId = getIntent().getLongExtra(EXTRA_B, -1);
        CleaningRecord b = bId == -1 ? null : repo.findById(bId);

        if (b == null) {
            showRecord(repo, a);
        } else {
            showFirstVsNow(a, b);
        }
    }

    private void showRecord(RecordRepository repo, CleaningRecord r) {
        binding.topBar.title.setText(r.place + "・" + Fmt.monthDay(r.afterTime));
        bind(r.beforePath, "掃除前 " + Fmt.hm(r.beforeTime), r.afterPath, "掃除後 " + Fmt.hm(r.afterTime));
        StringBuilder sb = new StringBuilder();
        sb.append("かかった時間　").append(Fmt.duration(r.durationSec));
        sb.append("\n公開範囲　　　").append(r.isPublic ? "匿名で公開" : "自分だけ");
        if (!r.comment.isEmpty()) sb.append("\n\n").append(r.comment);
        binding.info.setText(sb);

        binding.delete.setVisibility(View.VISIBLE);
        binding.delete.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("記録を削除")
                .setMessage("この記録と写真を削除します。元に戻せません。")
                .setPositiveButton("削除", (d, w) -> {
                    repo.delete(r);
                    finish();
                })
                .setNegativeButton("キャンセル", null)
                .show());
    }

    private void showFirstVsNow(CleaningRecord first, CleaningRecord latest) {
        binding.topBar.title.setText("はじめての記録と今");
        bind(first.beforePath, "はじめて " + Fmt.monthDay(first.beforeTime),
                latest.afterPath, "いま " + Fmt.monthDay(latest.afterTime));
        long days = ChronoUnit.DAYS.between(
                RecordRepository.toDate(first.beforeTime), RecordRepository.toDate(latest.afterTime));
        binding.info.setText(days == 0
                ? "今日はじめて記録しました。続けると、ここで変化を見くらべられます。"
                : "はじめての記録から " + days + " 日。ここまでキレイを続けてきました。");
    }

    private void bind(String left, String leftLabel, String right, String rightLabel) {
        ImageLoader.load(binding.leftImage, left, 900);
        ImageLoader.load(binding.rightImage, right, 900);
        binding.leftLabel.setText(leftLabel);
        binding.rightLabel.setText(rightLabel);
        binding.leftImage.setOnClickListener(v -> Ui.showPhoto(this, left));
        binding.rightImage.setOnClickListener(v -> Ui.showPhoto(this, right));
    }
}
