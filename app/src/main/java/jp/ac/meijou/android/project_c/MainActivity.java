package jp.ac.meijou.android.project_c;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import jp.ac.meijou.android.project_c.databinding.ActivityMainBinding;
import jp.ac.meijou.android.project_c.ui.FeedFragment;
import jp.ac.meijou.android.project_c.ui.HomeFragment;

/** ホーム（掃除ログ）と みんな をボトムナビで切り替える */
public class MainActivity extends AppCompatActivity {


    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets s = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(s.left, s.top, s.right, 0);
            binding.bottomNav.setPadding(0, 0, 0, s.bottom);
            return insets;
        });

        binding.bottomNav.setOnItemSelectedListener(item -> {
            show(item.getItemId());
            return true;
        });
        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    private void show(int itemId) {
        String tag = itemId == R.id.nav_feed ? "feed" : "home";
        Fragment f = getSupportFragmentManager().findFragmentByTag(tag);
        if (f == null) {
            f = itemId == R.id.nav_feed ? new FeedFragment() : new HomeFragment();
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.container, f, tag)
                .commit();
    }
}
