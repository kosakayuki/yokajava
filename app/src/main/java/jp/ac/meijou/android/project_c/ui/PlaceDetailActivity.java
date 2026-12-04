package jp.ac.meijou.android.project_c.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.project_c.data.CleaningRecord;
import jp.ac.meijou.android.project_c.data.RecordRepository;
import jp.ac.meijou.android.project_c.databinding.ActivityPlaceDetailBinding;
import jp.ac.meijou.android.project_c.databinding.ItemAfterGridBinding;
import jp.ac.meijou.android.project_c.databinding.ItemPlaceSummaryBinding;
import jp.ac.meijou.android.project_c.databinding.ViewStatCardBinding;
import jp.ac.meijou.android.project_c.util.Fmt;
import jp.ac.meijou.android.project_c.util.ImageLoader;
import jp.ac.meijou.android.project_c.util.Ui;

/** 場所ごとの記録（通算・平均・前回との間隔、これまでの掃除後） */
public class PlaceDetailActivity extends AppCompatActivity {
    private static final String EXTRA_PLACE = "place";

    public static Intent intent(Context c, String place) {
        return new Intent(c, PlaceDetailActivity.class).putExtra(EXTRA_PLACE, place);
    }

    private ActivityPlaceDetailBinding binding;
    private String place;
    private List<CleaningRecord> records = new ArrayList<>();
    private final Adapter adapter = new Adapter();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityPlaceDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarPadding(binding.main);

        place = getIntent().getStringExtra(EXTRA_PLACE);
        binding.topBar.title.setText(place);
        binding.topBar.back.setOnClickListener(v -> finish());

        GridLayoutManager lm = new GridLayoutManager(this, 2);
        lm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return position == 0 ? 2 : 1;
            }
        });
        binding.list.setLayoutManager(lm);
        binding.list.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        records = RecordRepository.get(this).getByPlace(place);
        if (records.isEmpty()) {
            finish();
            return;
        }
        adapter.notifyDataSetChanged();
    }

    private void bindSummary(ItemPlaceSummaryBinding b) {
        long total = 0;
        for (CleaningRecord r : records) total += r.durationSec;
        setStat(b.statTotal, "通算", records.size() + "", "回");
        setStat(b.statAverage, "平均", String.valueOf(Math.round(total / 60.0 / records.size())), "分");
        if (records.size() >= 2) {
            long days = ChronoUnit.DAYS.between(
                    RecordRepository.toDate(records.get(1).afterTime),
                    RecordRepository.toDate(records.get(0).afterTime));
            setStat(b.statInterval, "前回との間隔", String.valueOf(days), "日");
        } else {
            setStat(b.statInterval, "前回との間隔", "—", "");
        }

        CleaningRecord first = records.get(records.size() - 1);
        CleaningRecord latest = records.get(0);
        b.compare.setOnClickListener(v -> startActivity(CompareActivity.intentFirstVsNow(this, first.id, latest.id)));
    }

    private void setStat(ViewStatCardBinding card, String label, String value, String unit) {
        card.label.setText(label);
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(value);
        int start = sb.length();
        sb.append(unit);
        sb.setSpan(new android.text.style.AbsoluteSizeSpan(12, true), start, sb.length(), 0);
        card.value.setText(sb);
    }

    private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @Override
        public int getItemViewType(int position) {
            return position == 0 ? 0 : 1;
        }

        @Override
        public int getItemCount() {
            return records.isEmpty() ? 0 : records.size() + 1;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inf = LayoutInflater.from(parent.getContext());
            View v = viewType == 0
                    ? ItemPlaceSummaryBinding.inflate(inf, parent, false).getRoot()
                    : ItemAfterGridBinding.inflate(inf, parent, false).getRoot();
            return new RecyclerView.ViewHolder(v) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (position == 0) {
                bindSummary(ItemPlaceSummaryBinding.bind(holder.itemView));
                return;
            }
            CleaningRecord r = records.get(position - 1);
            ItemAfterGridBinding b = ItemAfterGridBinding.bind(holder.itemView);
            ImageLoader.load(b.image, r.afterPath, 500);
            b.badge.setVisibility(position == 1 ? View.VISIBLE : View.GONE);
            b.date.setText(Fmt.monthDay(r.afterTime));
            b.duration.setText(Fmt.duration(r.durationSec));
            holder.itemView.setOnClickListener(v ->
                    startActivity(CompareActivity.intentRecord(PlaceDetailActivity.this, r.id)));
        }
    }
}
