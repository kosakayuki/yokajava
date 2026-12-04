package jp.ac.meijou.android.project_c.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;

import jp.ac.meijou.android.project_c.R;
import jp.ac.meijou.android.project_c.data.CleaningSession;
import jp.ac.meijou.android.project_c.databinding.ActivityCleaningBinding;
import jp.ac.meijou.android.project_c.util.Fmt;
import jp.ac.meijou.android.project_c.util.ImageLoader;
import jp.ac.meijou.android.project_c.util.Ui;

/** 掃除中（タイマー）画面 */
public class CleaningActivity extends AppCompatActivity {

    private ActivityCleaningBinding binding;
    private CleaningSession session;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            binding.timer.setText(Fmt.duration(session.getElapsedMs() / 1000));
            handler.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCleaningBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarPadding(binding.main);

        session = new CleaningSession(this);
        if (!session.isActive()) {
            finish();
            return;
        }

        // 下向きの矢印：ホームに戻る（計測は続く）
        binding.topBar.back.setImageResource(R.drawable.ic_expand_more);
        binding.topBar.back.setContentDescription("ホームに戻る");
        binding.topBar.back.setOnClickListener(v -> finish());
        binding.topBar.title.setText("掃除中");
        binding.topBar.action.setText("やめる");
        binding.topBar.action.setVisibility(View.VISIBLE);
        binding.topBar.action.setOnClickListener(v -> confirmCancel());

        ImageLoader.load(binding.beforeThumb, session.getBeforePath(), 200);
        binding.beforeTime.setText(Fmt.hm(session.getBeforeTime()) + " に掃除前を撮影");
        binding.viewBefore.setOnClickListener(v -> Ui.showPhoto(this, session.getBeforePath()));
        binding.beforeThumb.setOnClickListener(v -> Ui.showPhoto(this, session.getBeforePath()));
        binding.placeBox.setOnClickListener(v -> Ui.pickPlace(this, session.getPlace(), p -> {
            session.setPlace(p);
            binding.place.setText(p);
        }));

        binding.pause.setOnClickListener(v -> {
            if (session.isPaused()) session.resume();
            else session.pause();
            updatePauseState();
        });
        binding.finish.setOnClickListener(v -> startActivity(CameraActivity.intentAfter(this)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!session.isActive()) {
            finish();
            return;
        }
        binding.place.setText(session.getPlace());
        updatePauseState();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private void updatePauseState() {
        boolean paused = session.isPaused();
        binding.status.setText(paused ? "休憩中" : "計測中");
        int color = ContextCompat.getColor(this, paused ? R.color.text_sub : R.color.primary);
        binding.status.setTextColor(color);
        binding.statusDot.getBackground().mutate().setTint(color);
        binding.pause.setText(paused ? "再開する" : "一時停止（休憩する）");
        binding.pause.setIconResource(paused ? R.drawable.ic_play : R.drawable.ic_pause);
        binding.timer.setTextColor(ContextCompat.getColor(this, paused ? R.color.text_sub : R.color.text_main));
    }

    private void confirmCancel() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("掃除の記録をやめますか？")
                .setMessage("撮影した写真と計測した時間は保存されません。")
                .setPositiveButton("やめる", (d, w) -> {
                    deleteIfExists(session.getBeforePath());
                    deleteIfExists(session.getAfterPath());
                    session.clear();
                    finish();
                })
                .setNegativeButton("つづける", null)
                .show();
    }

    private static void deleteIfExists(String path) {
        if (path != null) new File(path).delete();
    }
}
