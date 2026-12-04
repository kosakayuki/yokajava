package jp.ac.meijou.android.project_c.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import jp.ac.meijou.android.project_c.MainActivity;
import jp.ac.meijou.android.project_c.R;
import jp.ac.meijou.android.project_c.data.CleaningRecord;
import jp.ac.meijou.android.project_c.data.CleaningSession;
import jp.ac.meijou.android.project_c.data.FeedRepository;
import jp.ac.meijou.android.project_c.data.RecordRepository;
import jp.ac.meijou.android.project_c.databinding.ActivitySaveRecordBinding;
import jp.ac.meijou.android.project_c.util.Fmt;
import jp.ac.meijou.android.project_c.util.ImageLoader;
import jp.ac.meijou.android.project_c.util.Ui;

/** 記録を保存（時間の修正・場所・ひとこと・公開範囲） */
public class SaveRecordActivity extends AppCompatActivity {
    private static final String STATE_DURATION = "duration";
    private static final String STATE_PLACE = "place";

    private ActivitySaveRecordBinding binding;
    private CleaningSession session;
    private long durationSec;
    private String place;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySaveRecordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarPadding(binding.main);

        session = new CleaningSession(this);
        if (!session.isActive() || session.getAfterPath() == null) {
            finish();
            return;
        }
        durationSec = savedInstanceState != null
                ? savedInstanceState.getLong(STATE_DURATION) : session.getElapsedMs() / 1000;
        place = savedInstanceState != null
                ? savedInstanceState.getString(STATE_PLACE) : session.getPlace();

        binding.topBar.title.setText("記録を保存");
        binding.topBar.back.setOnClickListener(v -> finish());

        ImageLoader.load(binding.beforeImage, session.getBeforePath(), 800);
        ImageLoader.load(binding.afterImage, session.getAfterPath(), 800);
        binding.beforeLabel.setText("BEFORE " + Fmt.hm(session.getBeforeTime()));
        binding.afterLabel.setText("AFTER " + Fmt.hm(session.getAfterTime()));
        binding.beforeImage.setOnClickListener(v -> Ui.showPhoto(this, session.getBeforePath()));
        binding.afterImage.setOnClickListener(v -> Ui.showPhoto(this, session.getAfterPath()));

        binding.editDuration.setOnClickListener(v -> Ui.editDuration(this, durationSec, sec -> {
            durationSec = sec;
            updateViews();
        }));
        binding.placeCard.setOnClickListener(v -> Ui.pickPlace(this, place, p -> {
            place = p;
            updateViews();
        }));

        String nickname = new FeedRepository(this).getMyNickname();
        binding.visibilityGroup.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;
            binding.visibilityNote.setText(id == R.id.public_button
                    ? "掃除前・掃除後の2枚と、かかった時間が「みんな」に公開されます。表示名は自動生成のニックネーム（" + nickname + "）になります。"
                    : "この記録はあなたの端末の中だけに保存されます。");
        });
        binding.visibilityGroup.check(R.id.private_button);
        binding.visibilityNote.setText("この記録はあなたの端末の中だけに保存されます。");

        binding.save.setOnClickListener(v -> save());
        updateViews();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_DURATION, durationSec);
        outState.putString(STATE_PLACE, place);
    }

    private void updateViews() {
        binding.duration.setText(Fmt.duration(durationSec));
        binding.place.setText(place);
    }

    private void save() {
        CleaningRecord r = new CleaningRecord();
        r.place = place;
        r.beforePath = session.getBeforePath();
        r.afterPath = session.getAfterPath();
        r.beforeTime = session.getBeforeTime();
        r.afterTime = session.getAfterTime();
        r.durationSec = durationSec;
        r.comment = binding.comment.getText().toString().trim();
        r.isPublic = binding.visibilityGroup.getCheckedButtonId() == R.id.public_button;
        RecordRepository.get(this).add(r);
        session.clear();

        Intent home = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(home);
        finish();
    }
}
