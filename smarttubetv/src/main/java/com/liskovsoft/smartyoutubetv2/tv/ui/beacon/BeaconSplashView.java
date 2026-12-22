package com.liskovsoft.smartyoutubetv2.tv.ui.beacon;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

/**
 * beacon build: draws and animates the LumiTube logo (the TV banner layout) for {@link BeaconSplash}.
 * <p>
 * Everything is drawn with paths and gradients, so it stays sharp at any screen size and costs no bitmaps.
 * Coordinates follow the 960x540 banner artwork (before centring): mark centred at (227, 270), wordmark at x 496.
 * The mark is the soft-glow version: thinner, dimmer rings, rounder play corners and a blurred copy behind it
 * (pre-drawn once into a small bitmap, faded in after the ripple).
 * Timeline: play button pops in (centred), star twinkles, the three rings ripple out, the mark glides left as the
 * divider grows and "Lumi" then "Tube" slide in; then it holds still until Home is ready.
 */
public class BeaconSplashView extends View {
    private static final int[] BG = {0xFF0A0D12, 0xFF170A14, 0xFF45122E}; // black fading to wine, corner to corner (icon/banner 7)
    private static final float MARK_X = 227f, MARK_Y = 270f, MARK_SCALE = 0.6018f; // banner: 0.415 * 1.45
    private static final float PLAY_SCALE = 1.6f, PLAY_CX = (462f + 462f + 616f) / 3f;
    private static final float[] RING_R = {175f, 250f, 320f};
    private static final float[] RING_ALPHA = {0.85f, 0.45f, 0.2f};
    private static final float RING_W = 14f;
    private static final float PLAY_STROKE = 22f; // rounds the play button's corners
    private static final float GLOW_SIGMA = 20f, GLOW_ALPHA = 0.7f; // blur in mark units, like the artwork
    private static final float DIVIDER_X = 448f;
    private static final float TEXT_X = 496f, TEXT_SIZE = 130f, LINE1_Y = 256f, LINE2_Y = 374f;
    private static final int[] WARM = {0xFFFF6A5C, 0xFFE52D50, 0xFFA855D8, 0xFFC070E0};
    private static final float[] WARM_POS = {0f, 0.45f, 0.8f, 1f};
    private static final int[] TUBE = {0xFFFF6A5C, 0xFFE52D50, 0xFFC070E0};
    private static Typeface sFont;

    private final Paint mBgPaint = new Paint();
    private final Paint mRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mPlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mStarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlowPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private Bitmap mGlow;
    private final Paint mLumiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTubePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPlay = new Path();
    private final Path mStar = new Path();
    private final Path mStarSmall = new Path();
    private final long mStart = SystemClock.uptimeMillis();
    private float mTextRight;
    private boolean mRunning = true;

    public BeaconSplashView(Context context) {
        super(context);
        setFocusable(false);
        setClickable(false);

        if (sFont == null) {
            try {
                sFont = Typeface.createFromAsset(context.getAssets(), "beacon/Outfit-SemiBold.ttf");
            } catch (RuntimeException e) {
                sFont = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
            }
        }

        // Rings: one stroke paint, warm gradient in mark space mapped to banner space
        mRingPaint.setStyle(Paint.Style.STROKE);
        mRingPaint.setStrokeWidth(RING_W * MARK_SCALE);
        mRingPaint.setShader(new LinearGradient(markX(330), markY(230), markX(700), markY(800), WARM, WARM_POS, Shader.TileMode.CLAMP));

        // Play button: artwork path in play space -> mark space -> banner space; same gradient seen through that transform
        mPlay.moveTo(470, 420);
        mPlay.quadTo(462, 415, 462, 425);
        mPlay.lineTo(462, 599);
        mPlay.quadTo(462, 609, 471, 604);
        mPlay.lineTo(616, 520);
        mPlay.quadTo(625, 512, 616, 504);
        mPlay.close();
        Matrix playToBanner = new Matrix();
        playToBanner.setTranslate(-PLAY_CX, -512);
        playToBanner.postScale(PLAY_SCALE * MARK_SCALE, PLAY_SCALE * MARK_SCALE);
        playToBanner.postTranslate(MARK_X, MARK_Y);
        mPlay.transform(playToBanner);
        float[] g = {330, 230, 700, 800};
        playToBanner.mapPoints(g);
        mPlayPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        mPlayPaint.setStrokeJoin(Paint.Join.ROUND);
        mPlayPaint.setStrokeWidth(PLAY_STROKE * PLAY_SCALE * MARK_SCALE);
        mPlayPaint.setShader(new LinearGradient(g[0], g[1], g[2], g[3], WARM, WARM_POS, Shader.TileMode.CLAMP));

        // White 4-point star (+ faint 45-degree star behind), centred on the play button, around (0,0)
        float r = 64f * MARK_SCALE;
        starPath(mStar, r, 0.12f, -90);
        starPath(mStarSmall, r * 0.68f, 0.15f / 0.68f, -45);
        mStarPaint.setColor(Color.WHITE);

        mDividerPaint.setShader(new LinearGradient(0, 160, 0, 380, 0xFF7CF0EE, 0xFFC070E0, Shader.TileMode.CLAMP));

        mLumiPaint.setTypeface(sFont);
        mLumiPaint.setTextSize(TEXT_SIZE);
        mLumiPaint.setColor(Color.WHITE);
        mTubePaint.setTypeface(sFont);
        mTubePaint.setTextSize(TEXT_SIZE);
        Rect b = new Rect();
        mTubePaint.getTextBounds("Tube", 0, 4, b);
        mTubePaint.setShader(new LinearGradient(TEXT_X + b.left, LINE2_Y + b.top, TEXT_X + b.right, LINE2_Y + b.bottom, TUBE, null, Shader.TileMode.CLAMP));
        mTextRight = TEXT_X + Math.max(mLumiPaint.measureText("Lumi"), mTubePaint.measureText("Tube"));

        mGlow = buildGlow();
    }

    /** The whole mark, blurred, drawn once in banner units (soft and blurry, so it scales up fine). */
    private Bitmap buildGlow() {
        float blur = GLOW_SIGMA * MARK_SCALE; // sigma in banner units
        float half = (RING_R[2] + RING_W) * MARK_SCALE + blur * 3f;
        int size = (int) Math.ceil(half * 2);
        try {
            Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bm);
            c.translate(size / 2f - MARK_X, size / 2f - MARK_Y);
            BlurMaskFilter mf = new BlurMaskFilter(Math.max(1f, (blur - 0.5f) / 0.57735f), BlurMaskFilter.Blur.NORMAL);
            Paint ring = new Paint(mRingPaint);
            ring.setMaskFilter(mf);
            for (int i = 0; i < 3; i++) {
                ring.setAlpha((int) (255 * RING_ALPHA[i]));
                c.drawCircle(MARK_X, MARK_Y, RING_R[i] * MARK_SCALE, ring);
            }
            Paint play = new Paint(mPlayPaint);
            play.setMaskFilter(mf);
            c.drawPath(mPlay, play);
            Paint star = new Paint(mStarPaint);
            star.setMaskFilter(mf);
            c.translate(MARK_X + 4 * PLAY_SCALE * MARK_SCALE, MARK_Y);
            c.drawPath(mStar, star);
            return bm;
        } catch (OutOfMemoryError | RuntimeException e) {
            return null; // no glow, still a splash
        }
    }

    private static float markX(float x) { return MARK_X + (x - 512) * MARK_SCALE; }
    private static float markY(float y) { return MARK_Y + (y - 512) * MARK_SCALE; }

    /** Curved 4-point star: tips at radius r, pinched through k*r between tips (as in the artwork). */
    private static void starPath(Path p, float r, float k, float startDeg) {
        for (int i = 0; i <= 4; i++) {
            double a = Math.toRadians(startDeg + 90 * i);
            float tx = (float) (r * Math.cos(a)), ty = (float) (r * Math.sin(a));
            if (i == 0) {
                p.moveTo(tx, ty);
            } else {
                double m = Math.toRadians(startDeg + 90 * i - 45);
                p.quadTo((float) (k * r * Math.cos(m)), (float) (k * r * Math.sin(m)), tx, ty);
            }
        }
        p.close();
    }

    void stop() {
        mRunning = false;
        mGlow = null;
    }

    // --- timing helpers ---
    private static float prog(long t, long start, long dur) {
        return Math.max(0f, Math.min(1f, (t - start) / (float) dur));
    }
    private static float easeOut(float x) { return 1f - (1f - x) * (1f - x) * (1f - x); }
    private static float easeInOut(float x) { return x < 0.5f ? 4f * x * x * x : 1f - (float) Math.pow(-2f * x + 2f, 3) / 2f; }
    private static float overshoot(float x) { // back-out, peaks ~1.08
        float s = 1.7f, y = x - 1f;
        return y * y * ((s + 1f) * y + s) + 1f;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        mBgPaint.setShader(new LinearGradient(0, 0, w, h, BG, null, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long t = SystemClock.uptimeMillis() - mStart;
        canvas.drawRect(0, 0, getWidth(), getHeight(), mBgPaint);

        // Fit the composition (mark left edge .. wordmark right edge) to ~62% of the width, centred
        float left = MARK_X - (RING_R[2] + RING_W) * MARK_SCALE;
        float compW = mTextRight - left;
        float compH = 2 * (RING_R[2] + RING_W) * MARK_SCALE;
        float s = Math.min(getWidth() * 0.62f / compW, getHeight() * 0.6f / compH);
        canvas.save();
        // The mark starts centred on its own, then glides left to make room as the wordmark comes in
        float glide = easeInOut(prog(t, 480, 520));
        float centre = MARK_X + (left + compW / 2f - MARK_X) * glide;
        canvas.translate(getWidth() / 2f - centre * s, getHeight() / 2f - 270f * s);
        canvas.scale(s, s);

        // Soft glow behind the mark fades in as the ripple settles
        Bitmap glow = mGlow;
        float gp = easeOut(prog(t, 500, 500));
        if (glow != null && gp > 0) {
            mGlowPaint.setAlpha((int) (255 * GLOW_ALPHA * gp));
            canvas.drawBitmap(glow, MARK_X - glow.getWidth() / 2f, MARK_Y - glow.getHeight() / 2f, mGlowPaint);
        }

        // Rings ripple out once, inner first; no further pulsing rings afterwards (Anthony, Dec 21)
        for (int i = 0; i < 3; i++) {
            float p = prog(t, 260 + i * 110L, 420);
            if (p <= 0) continue;
            float e = easeOut(p);
            mRingPaint.setAlpha((int) (255 * RING_ALPHA[i] * e));
            canvas.drawCircle(MARK_X, MARK_Y, RING_R[i] * MARK_SCALE * (0.82f + 0.18f * e), mRingPaint);
        }

        // Play button pops in
        float pp = prog(t, 0, 420);
        if (pp > 0) {
            float sc = 0.6f + 0.4f * overshoot(pp);
            mPlayPaint.setAlpha((int) (255 * Math.min(1f, pp * 1.7f)));
            canvas.save();
            canvas.scale(sc, sc, MARK_X, MARK_Y);
            canvas.drawPath(mPlay, mPlayPaint);
            canvas.restore();
        }

        // Star twinkles in, centred on the play button
        float sp = prog(t, 180, 380);
        if (sp > 0) {
            canvas.save();
            canvas.translate(MARK_X + 4 * PLAY_SCALE * MARK_SCALE, MARK_Y);
            canvas.rotate(-90f * (1f - easeOut(sp)));
            float sc = overshoot(sp);
            canvas.scale(sc, sc);
            mStarPaint.setAlpha((int) (255 * 0.55f * Math.min(1f, sp * 2f)));
            canvas.drawPath(mStarSmall, mStarPaint);
            mStarPaint.setAlpha((int) (255 * Math.min(1f, sp * 2f)));
            canvas.drawPath(mStar, mStarPaint);
            canvas.restore();
        }

        // Divider grows from its middle
        float dp = easeOut(prog(t, 520, 300));
        if (dp > 0) {
            float half = 110f * dp;
            canvas.drawRect(DIVIDER_X, 270 - half, DIVIDER_X + 2, 270 + half, mDividerPaint);
        }

        // "Lumi" then "Tube" slide in
        float lp = easeOut(prog(t, 600, 350));
        if (lp > 0) {
            mLumiPaint.setAlpha((int) (255 * lp));
            canvas.drawText("Lumi", TEXT_X - 28f * (1f - lp), LINE1_Y, mLumiPaint);
        }
        float tp = easeOut(prog(t, 700, 350));
        if (tp > 0) {
            mTubePaint.setAlpha((int) (255 * tp));
            canvas.save();
            canvas.translate(-28f * (1f - tp), 0);
            canvas.drawText("Tube", TEXT_X, LINE2_Y, mTubePaint);
            canvas.restore();
        }
        canvas.restore();

        if (mRunning) {
            postInvalidateOnAnimation();
        }
    }
}
