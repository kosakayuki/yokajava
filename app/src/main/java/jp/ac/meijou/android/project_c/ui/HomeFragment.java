package jp.ac.meijou.android.project_c.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.project_c.R;
import jp.ac.meijou.android.project_c.data.CleaningRecord;
import jp.ac.meijou.android.project_c.data.CleaningSession;
import jp.ac.meijou.android.project_c.data.RecordRepository;
import jp.ac.meijou.android.project_c.databinding.FragmentHomeBinding;
import jp.ac.meijou.android.project_c.databinding.ItemEmptyBinding;
import jp.ac.meijou.android.project_c.databinding.ItemHomeStatsBinding;
import jp.ac.meijou.android.project_c.databinding.ItemRecordBinding;
import jp.ac.meijou.android.project_c.databinding.ItemSectionHeaderBinding;
import jp.ac.meijou.android.project_c.util.Fmt;
import jp.ac.meijou.android.project_c.util.ImageLoader;

/** 掃除ログ（ホーム） */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private RecordRepository repo;
    private CleaningSession session;
    private final Adapter adapter = new Adapter();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateStartButton();
            handler.postDelayed(this, 1000);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        repo = RecordRepository.get(requireContext());
        session = new CleaningSession(requireContext());

        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);

        binding.searchButton.setOnClickListener(v -> toggleSearch());
        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { refresh(); }
        });

        binding.startButton.setOnClickListener(v -> {
            if (session.isActive()) {
                startActivity(new Intent(requireContext(), session.getAfterPath() != null
                        ? SaveRecordActivity.class : CleaningActivity.class));
            } else {
                startActivity(CameraActivity.intentBefore(requireContext()));
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
        handler.post(tick);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void toggleSearch() {
        InputMethodManager imm = ContextCompat.getSystemService(requireContext(), InputMethodManager.class);
        if (binding.searchInput.getVisibility() == View.VISIBLE) {
            binding.searchInput.setText("");
            binding.searchInput.setVisibility(View.GONE);
            if (imm != null) imm.hideSoftInputFromWindow(binding.searchInput.getWindowToken(), 0);
        } else {
            binding.searchInput.setVisibility(View.VISIBLE);
            binding.searchInput.requestFocus();
            if (imm != null) imm.showSoftInput(binding.searchInput, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void updateStartButton() {
        if (binding == null) return;
        if (session.isActive()) {
            String label = session.getAfterPath() != null ? "記録を保存する"
                    : "掃除中 " + Fmt.duration(session.getElapsedMs() / 1000);
            binding.startButton.setText(label);
            binding.startButton.setIconResource(R.drawable.ic_clock);
        } else {
            binding.startButton.setText("掃除を始める");
            binding.startButton.setIconResource(R.drawable.ic_camera);
        }
    }

    private void refresh() {
        if (binding == null) return;
        String query = binding.searchInput.getText().toString().trim();
        List<Object> items = new ArrayList<>();
        if (query.isEmpty()) items.add(new Stats());

        LocalDate lastDay = null;
        int count = 0;
        for (CleaningRecord r : repo.getAll()) {
            if (!query.isEmpty() && !r.place.contains(query) && !r.comment.contains(query)) continue;
            LocalDate day = RecordRepository.toDate(r.afterTime);
            if (!day.equals(lastDay)) {
                items.add(Fmt.dayHeader(day));
                lastDay = day;
            }
            items.add(r);
            count++;
        }
        if (count == 0) {
            items.add(new Empty(query.isEmpty()
                    ? "まだ記録がありません。\n「掃除を始める」から掃除前の写真を撮ってみましょう。"
                    : "「" + query + "」に一致する記録はありません。"));
        }
        adapter.setItems(items);
        updateStartButton();
    }

    private void confirmDelete(CleaningRecord r) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("記録を削除")
                .setMessage(r.place + "（" + Fmt.monthDay(r.afterTime) + "）の記録と写真を削除します。元に戻せません。")
                .setPositiveButton("削除", (d, w) -> {
                    repo.delete(r);
                    refresh();
                })
                .setNegativeButton("キャンセル", null)
                .show();
    }

    private static class Stats {}

    private static class Empty {
        final String message;
        Empty(String m) { message = m; }
    }

    // ---- RecyclerView ----

    private static final int TYPE_STATS = 0, TYPE_HEADER = 1, TYPE_RECORD = 2, TYPE_EMPTY = 3;

    private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private List<Object> items = new ArrayList<>();

        @android.annotation.SuppressLint("NotifyDataSetChanged")
        void setItems(List<Object> items) {
            this.items = items;
            notifyDataSetChanged();
        }

        @Override
        public int getItemViewType(int position) {
            Object o = items.get(position);
            if (o instanceof Stats) return TYPE_STATS;
            if (o instanceof String) return TYPE_HEADER;
            if (o instanceof Empty) return TYPE_EMPTY;
            return TYPE_RECORD;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inf = LayoutInflater.from(parent.getContext());
            switch (viewType) {
                case TYPE_STATS:
                    return new Holder(ItemHomeStatsBinding.inflate(inf, parent, false).getRoot());
                case TYPE_HEADER:
                    return new Holder(ItemSectionHeaderBinding.inflate(inf, parent, false).getRoot());
                case TYPE_EMPTY:
                    return new Holder(ItemEmptyBinding.inflate(inf, parent, false).getRoot());
                default:
                    return new Holder(ItemRecordBinding.inflate(inf, parent, false).getRoot());
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Object o = items.get(position);
            View v = holder.itemView;
            switch (getItemViewType(position)) {
                case TYPE_STATS: {
                    ItemHomeStatsBinding b = ItemHomeStatsBinding.bind(v);
                    b.streak.setText(numberWithUnit(String.valueOf(repo.getStreakDays()), " 日"));
                    long[] week = repo.getThisWeek();
                    b.week.setText(numberWithUnit(String.valueOf(week[0]), " 分 / " + week[1] + "回"));
                    break;
                }
                case TYPE_HEADER:
                    ItemSectionHeaderBinding.bind(v).header.setText((String) o);
                    break;
                case TYPE_EMPTY:
                    ItemEmptyBinding.bind(v).message.setText(((Empty) o).message);
                    break;
                default: {
                    CleaningRecord r = (CleaningRecord) o;
                    ItemRecordBinding b = ItemRecordBinding.bind(v);
                    b.place.setText(r.place);
                    b.duration.setText(Fmt.duration(r.durationSec));
                    b.range.setText(Fmt.range(r.beforeTime, r.afterTime));
                    b.visibility.setImageResource(r.isPublic ? R.drawable.ic_public : R.drawable.ic_lock);
                    b.visibility.setContentDescription(r.isPublic ? "匿名で公開" : "自分だけ");
                    ImageLoader.load(v.findViewById(R.id.before), r.beforePath, 200);
                    ImageLoader.load(v.findViewById(R.id.after), r.afterPath, 200);
                    v.setOnClickListener(x -> startActivity(PlaceDetailActivity.intent(requireContext(), r.place)));
                    v.setOnLongClickListener(x -> {
                        confirmDelete(r);
                        return true;
                    });
                }
            }
        }
    }

    /** 「7 日」の数字だけ大きく */
    private CharSequence numberWithUnit(String number, String unit) {
        SpannableStringBuilder sb = new SpannableStringBuilder(number);
        int start = sb.length();
        sb.append(unit);
        sb.setSpan(new AbsoluteSizeSpan(13, true), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_sub)),
                start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    private static class Holder extends RecyclerView.ViewHolder {
        Holder(View v) { super(v); }
    }
}
