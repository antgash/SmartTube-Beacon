package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.text.style.ReplacementSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.beacon.BeaconCardText;

/**
 * beacon: the line under a card's title gets an eye before the view count and a clock before the time,
 * instead of dots. Both parts are a bit dimmer than the channel name.
 */
public final class BeaconCardIcons {
    private static final float DIM = 0.62f;

    private BeaconCardIcons() {
    }

    /**
     * @param text a line that went through {@link BeaconCardText#shorten}
     */
    public static CharSequence apply(CharSequence text) {
        int[] time = BeaconCardText.findTime(text);
        int[] views = BeaconCardText.findViews(text);

        if (time == null && views == null) {
            return text;
        }

        SpannableStringBuilder result = new SpannableStringBuilder(text);

        // From the end, so the positions stay right
        if (time != null) {
            addIcon(result, time, false);
        }
        if (views != null) {
            addIcon(result, views, true);
        }

        return result;
    }

    private static void addIcon(SpannableStringBuilder text, int[] part, boolean isEye) {
        text.setSpan(new DimSpan(), part[1], part[2], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        // The icon takes the place of the separator
        int start = part[0];
        int end = part[1];
        if (start == end) {
            text.insert(start, " ");
            end++;
        }
        text.setSpan(new IconSpan(isEye, start > 0), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static int dim(int color) {
        return (color & 0x00FFFFFF) | (Math.round((color >>> 24) * DIM) << 24);
    }

    /** Relative to the text color, which changes when the card is selected */
    private static final class DimSpan extends CharacterStyle {
        @Override
        public void updateDrawState(TextPaint paint) {
            paint.setColor(dim(paint.getColor()));
        }
    }

    /** All sizes are relative to the text size */
    private static final class IconSpan extends ReplacementSpan {
        private static final float GAP_BEFORE = 0.8f;
        private static final float GAP_AFTER = 0.24f;
        private static final float STROKE = 0.07f;
        private static final float CENTER = 0.355f; // half of a digit's height
        private static final float EYE_HALF_WIDTH = 0.38f;
        private static final float EYE_HALF_HEIGHT = 0.25f;
        private static final float EYE_PUPIL = 0.115f;
        private static final float CLOCK_RADIUS = 0.32f;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mPath = new Path();
        private final boolean mIsEye;
        private final boolean mHasGap;

        IconSpan(boolean isEye, boolean hasGap) {
            mIsEye = isEye;
            mHasGap = hasGap;
            mPaint.setStrokeCap(Paint.Cap.ROUND);
            mPaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        public int getSize(@NonNull Paint paint, CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt fm) {
            if (fm != null) { // same line height as without the icon
                paint.getFontMetricsInt(fm);
            }
            return Math.round(paint.getTextSize() * ((mHasGap ? GAP_BEFORE : 0) + getHalfWidth() * 2 + GAP_AFTER));
        }

        @Override
        public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom,
                         @NonNull Paint paint) {
            float size = paint.getTextSize();
            float centerX = x + size * ((mHasGap ? GAP_BEFORE : 0) + getHalfWidth());
            float centerY = y - size * CENTER;

            mPaint.setColor(dim(paint.getColor()));
            mPaint.setStrokeWidth(size * STROKE);
            mPaint.setStyle(Paint.Style.STROKE);
            mPath.rewind();

            if (mIsEye) {
                float halfWidth = size * (EYE_HALF_WIDTH - STROKE / 2);
                float control = size * EYE_HALF_HEIGHT * 2;
                mPath.moveTo(centerX - halfWidth, centerY);
                mPath.quadTo(centerX, centerY - control, centerX + halfWidth, centerY);
                mPath.quadTo(centerX, centerY + control, centerX - halfWidth, centerY);
                mPath.close();
                canvas.drawPath(mPath, mPaint);
                mPaint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(centerX, centerY, size * EYE_PUPIL, mPaint);
            } else {
                canvas.drawCircle(centerX, centerY, size * (CLOCK_RADIUS - STROKE / 2), mPaint);
                mPath.moveTo(centerX, centerY - size * 0.17f);
                mPath.lineTo(centerX, centerY + size * 0.02f);
                mPath.lineTo(centerX + size * 0.13f, centerY + size * 0.09f);
                canvas.drawPath(mPath, mPaint);
            }
        }

        private float getHalfWidth() {
            return mIsEye ? EYE_HALF_WIDTH : CLOCK_RADIUS;
        }
    }
}
