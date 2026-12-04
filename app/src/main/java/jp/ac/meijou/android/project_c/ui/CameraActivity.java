package jp.ac.meijou.android.project_c.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import jp.ac.meijou.android.project_c.R;
import jp.ac.meijou.android.project_c.data.CleaningRecord;
import jp.ac.meijou.android.project_c.data.CleaningSession;
import jp.ac.meijou.android.project_c.data.RecordRepository;
import jp.ac.meijou.android.project_c.databinding.ActivityCameraBinding;
import jp.ac.meijou.android.project_c.util.Fmt;
import jp.ac.meijou.android.project_c.util.ImageLoader;
import jp.ac.meijou.android.project_c.util.Ui;

/**
 * 掃除前／掃除後の写真を撮る画面。
 * 掃除前：撮影と同時にタイマーが動きだす。
 * 掃除後：掃除前の写真を重ねて、同じ場所から撮れる。
 */
public class CameraActivity extends AppCompatActivity {
    private static final String EXTRA_MODE = "mode";
    private static final int MODE_BEFORE = 0, MODE_AFTER = 1;

    public static Intent intentBefore(Context c) {
        return new Intent(c, CameraActivity.class).putExtra(EXTRA_MODE, MODE_BEFORE);
    }

    public static Intent intentAfter(Context c) {
        return new Intent(c, CameraActivity.class).putExtra(EXTRA_MODE, MODE_AFTER);
    }

    private ActivityCameraBinding binding;
    private CleaningSession session;
    private RecordRepository repo;
    private int mode;
    private String place;
    private String ghostPath;
    private ImageCapture imageCapture;
    private ProcessCameraProvider cameraProvider;
    private int lens = CameraSelector.LENS_FACING_BACK;
    private boolean capturing;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            binding.topChip.setText(Fmt.duration(session.getElapsedMs() / 1000));
            handler.postDelayed(this, 500);
        }
    };

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    Toast.makeText(this, "写真を撮るにはカメラの許可が必要です", Toast.LENGTH_LONG).show();
                    finish();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCameraBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.applySystemBarPadding(binding.main);

        session = new CleaningSession(this);
        repo = RecordRepository.get(this);
        mode = getIntent().getIntExtra(EXTRA_MODE, MODE_BEFORE);
        if (mode == MODE_AFTER && !session.isActive()) {
            finish();
            return;
        }

        if (mode == MODE_BEFORE) setupBefore();
        else setupAfter();

        binding.close.setOnClickListener(v -> finish());
        binding.shutter.setOnClickListener(v -> takePhoto());
        binding.flip.setOnClickListener(v -> {
            lens = lens == CameraSelector.LENS_FACING_BACK
                    ? CameraSelector.LENS_FACING_FRONT : CameraSelector.LENS_FACING_BACK;
            bindCamera();
        });
        binding.thumbBox.setOnClickListener(v -> toggleGhost());

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void setupBefore() {
        place = repo.getLastPlace();
        binding.close.setImageResource(R.drawable.ic_close);
        binding.close.setContentDescription("閉じる");
        binding.guideTitle.setText("掃除前の状態を撮ります");
        binding.guideSub.setText("この角度をおぼえておいて、終わったら同じ場所から撮ります");
        binding.topChip.setCompoundDrawablesRelativeWithIntrinsicBounds(
                tinted(R.drawable.ic_tag), null, tinted(R.drawable.ic_expand_more), null);
        binding.topChip.setOnClickListener(v -> Ui.pickPlace(this, place, p -> {
            place = p;
            updatePlace();
        }));
        binding.bottomNote.setVisibility(View.VISIBLE);
        binding.thumbLabel.setText("前回");
        updatePlace();
    }

    /** 場所を変えたら、その場所の前回の写真をガイドに使う */
    private void updatePlace() {
        binding.topChip.setText(place);
        List<CleaningRecord> prev = repo.getByPlace(place);
        ghostPath = prev.isEmpty() ? null : prev.get(0).beforePath;
        binding.thumbBox.setVisibility(ghostPath == null ? View.INVISIBLE : View.VISIBLE);
        if (ghostPath != null) {
            ImageLoader.load(binding.thumb, ghostPath, 200);
            if (binding.ghost.getVisibility() == View.VISIBLE) ImageLoader.load(binding.ghost, ghostPath, 1200);
        } else {
            binding.ghost.setVisibility(View.GONE);
        }
    }

    private void setupAfter() {
        place = session.getPlace();
        ghostPath = session.getBeforePath();
        binding.close.setImageResource(R.drawable.ic_back);
        binding.close.setContentDescription("戻る");
        binding.guideTitle.setText("掃除後の状態を撮ります");
        binding.guideSub.setText("左下の掃除前の写真を見ながら、同じ位置から撮ってください（タップで重ねて表示）");
        binding.topChip.setCompoundDrawablesRelativeWithIntrinsicBounds(tinted(R.drawable.ic_clock), null, null, null);
        binding.topChip.setTypeface(android.graphics.Typeface.MONOSPACE);
        binding.bottomNote.setVisibility(View.GONE);
        binding.thumbLabel.setText("掃除前");
        ImageLoader.load(binding.thumb, ghostPath, 200);
    }

    private android.graphics.drawable.Drawable tinted(int res) {
        android.graphics.drawable.Drawable d = ContextCompat.getDrawable(this, res);
        if (d == null) return null;
        d = d.mutate();
        int size = Ui.dp(this, 16);
        d.setBounds(0, 0, size, size);
        d.setTint(0xFFFFFFFF);
        return d;
    }

    private void toggleGhost() {
        if (ghostPath == null) return;
        if (binding.ghost.getVisibility() == View.VISIBLE) {
            binding.ghost.setVisibility(View.GONE);
        } else {
            ImageLoader.load(binding.ghost, ghostPath, 1200);
            binding.ghost.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mode == MODE_AFTER) handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }

    // ---- CameraX ----

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                bindCamera();
            } catch (Exception e) {
                Toast.makeText(this, "カメラを起動できませんでした", Toast.LENGTH_LONG).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCamera() {
        if (cameraProvider == null) return;
        ResolutionSelector selector = new ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .build();
        Preview preview = new Preview.Builder().setResolutionSelector(selector).build();
        binding.preview.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        preview.setSurfaceProvider(binding.preview.getSurfaceProvider());
        imageCapture = new ImageCapture.Builder()
                .setResolutionSelector(selector)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build();

        CameraSelector cameraSelector = new CameraSelector.Builder().requireLensFacing(lens).build();
        try {
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);
        } catch (Exception e) {
            if (lens != CameraSelector.LENS_FACING_BACK) {
                lens = CameraSelector.LENS_FACING_BACK;
                bindCamera();
            } else {
                Toast.makeText(this, "カメラを起動できませんでした", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void takePhoto() {
        if (imageCapture == null || capturing) return;
        capturing = true;
        long shotTime = System.currentTimeMillis();
        binding.progress.setVisibility(View.VISIBLE);
        binding.shutter.setEnabled(false);
        boolean mirror = lens == CameraSelector.LENS_FACING_FRONT;

        imageCapture.takePicture(io, new ImageCapture.OnImageCapturedCallback() {
            @Override
            public void onCaptureSuccess(@NonNull ImageProxy image) {
                String path = null;
                try {
                    path = saveImage(image, mirror, shotTime);
                } catch (IOException e) {
                    e.printStackTrace();
                } finally {
                    image.close();
                }
                String saved = path;
                runOnUiThread(() -> onSaved(saved, shotTime));
            }

            @Override
            public void onError(@NonNull ImageCaptureException e) {
                runOnUiThread(() -> onSaved(null, shotTime));
            }
        });
    }

    /** 回転をなおして長辺1600pxのJPEGにする */
    private String saveImage(ImageProxy image, boolean mirror, long time) throws IOException {
        Bitmap src = image.toBitmap();
        int rotation = image.getImageInfo().getRotationDegrees();
        float scale = Math.min(1f, 1600f / Math.max(src.getWidth(), src.getHeight()));
        Matrix m = new Matrix();
        m.postRotate(rotation);
        m.postScale(mirror ? -scale : scale, scale);
        Bitmap bmp = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);

        File dir = new File(getFilesDir(), "photos");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("mkdir failed");
        File file = new File(dir, time + (mode == MODE_BEFORE ? "_before.jpg" : "_after.jpg"));
        try (FileOutputStream out = new FileOutputStream(file)) {
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, out);
        }
        return file.getAbsolutePath();
    }

    private void onSaved(String path, long shotTime) {
        capturing = false;
        binding.progress.setVisibility(View.GONE);
        binding.shutter.setEnabled(true);
        if (path == null) {
            Toast.makeText(this, "撮影に失敗しました。もう一度試してください", Toast.LENGTH_SHORT).show();
            return;
        }
        if (mode == MODE_BEFORE) {
            repo.setLastPlace(place);
            session.start(place, path, shotTime);
            startActivity(new Intent(this, CleaningActivity.class));
        } else {
            session.finish(path, shotTime);
            startActivity(new Intent(this, SaveRecordActivity.class));
        }
        finish();
    }
}
