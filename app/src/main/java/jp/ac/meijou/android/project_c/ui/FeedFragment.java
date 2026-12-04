package jp.ac.meijou.android.project_c.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.project_c.R;
import jp.ac.meijou.android.project_c.data.FeedPost;
import jp.ac.meijou.android.project_c.data.FeedRepository;
import jp.ac.meijou.android.project_c.databinding.FragmentFeedBinding;
import jp.ac.meijou.android.project_c.databinding.ItemFeedBinding;
import jp.ac.meijou.android.project_c.util.Fmt;
import jp.ac.meijou.android.project_c.util.ImageLoader;

/** みんなの掃除（匿名で公開された記録） */
public class FeedFragment extends Fragment {
    private static final int[] AVATAR_COLORS = {
            0xFFCFE5D6, 0xFFECE3D2, 0xFFF6D9C9, 0xFFD9E1EE, 0xFFEADCF0};

    private FragmentFeedBinding binding;
    private FeedRepository repo;
    private final Adapter adapter = new Adapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentFeedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        repo = new FeedRepository(requireContext());
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        adapter.setPosts(repo.getPosts());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.Holder> {
        private List<FeedPost> posts = new ArrayList<>();

        @android.annotation.SuppressLint("NotifyDataSetChanged")
        void setPosts(List<FeedPost> posts) {
            this.posts = posts;
            notifyDataSetChanged();
        }

        @Override
        public int getItemCount() {
            return posts.size();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemFeedBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            FeedPost p = posts.get(position);
            ItemFeedBinding b = h.b;
            b.avatar.setText(p.nickname.substring(0, 1));
            b.avatar.setBackgroundTintList(ColorStateList.valueOf(
                    AVATAR_COLORS[Math.abs(p.nickname.hashCode()) % AVATAR_COLORS.length]));
            b.nickname.setText(p.mine ? p.nickname + "（あなた）" : p.nickname);
            b.meta.setText(p.place + "・" + Fmt.relative(p.time));
            b.duration.setText(Fmt.duration(p.durationSec));
            b.comment.setText(p.comment);
            b.comment.setVisibility(p.comment.isEmpty() ? View.GONE : View.VISIBLE);

            ImageView before = b.getRoot().findViewById(R.id.before);
            ImageView after = b.getRoot().findViewById(R.id.after);
            if (p.beforePath != null) {
                ImageLoader.load(before, p.beforePath, 600);
                ImageLoader.load(after, p.afterPath, 600);
            } else {
                before.setTag(null);
                after.setTag(null);
                before.setImageResource(p.beforeRes);
                after.setImageResource(p.afterRes);
            }

            bindOtsukare(b, p);
            b.otsukare.setOnClickListener(v -> {
                repo.toggleOtsukare(p);
                bindOtsukare(b, p);
            });
        }

        private void bindOtsukare(ItemFeedBinding b, FeedPost p) {
            b.otsukare.setText("おつかれ " + p.otsukare);
            b.otsukare.setIconResource(p.otsukareByMe ? R.drawable.ic_star : R.drawable.ic_star_outline);
            int bg = p.otsukareByMe ? R.color.primary_light : R.color.chip_bg;
            b.otsukare.setBackgroundTintList(ColorStateList.valueOf(requireContext().getColor(bg)));
            // 自分の投稿にはおつかれを押せない
            b.otsukare.setEnabled(!p.mine);
            b.otsukare.setAlpha(p.mine ? 0.6f : 1f);
        }

        class Holder extends RecyclerView.ViewHolder {
            final ItemFeedBinding b;

            Holder(ItemFeedBinding b) {
                super(b.getRoot());
                this.b = b;
            }
        }
    }

}
