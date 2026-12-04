package jp.ac.meijou.android.project_c.ui;

import android.content.Context;
import android.util.AttributeSet;

import com.google.android.material.imageview.ShapeableImageView;

/** 幅に合わせて高さを決める画像（既定は 縦4:横3 の写真比率） */
public class RatioImageView extends ShapeableImageView {
    private float ratio = 4f / 3f;

    public RatioImageView(Context context) { super(context); }
    public RatioImageView(Context context, AttributeSet attrs) { super(context, attrs); }
    public RatioImageView(Context context, AttributeSet attrs, int defStyle) { super(context, attrs, defStyle); }

    /** 高さ / 幅 */
    public void setRatio(float ratio) {
        this.ratio = ratio;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = Math.round(w * ratio);
        super.onMeasure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }
}
