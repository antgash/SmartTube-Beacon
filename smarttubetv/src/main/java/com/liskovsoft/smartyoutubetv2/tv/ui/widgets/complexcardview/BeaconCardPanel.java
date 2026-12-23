package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * beacon: the shaded panel behind a card's text. It starts underneath the thumbnail, so it shows through
 * the thumbnail's rounded bottom corners and looks like one piece coming out from behind it.
 */
final class BeaconCardPanel {
    private static final int SHADOW_COLOR = 0x73000000;
    private final Paint mPanelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mShadowPaint = new Paint();
    private final Paint mLeftCornerPaint = new Paint();
    private final Paint mRightCornerPaint = new Paint();
    private final RectF mRect = new RectF();
    private final float mRadius;
    private final float mShadowHeight;
    private float mShadowEdge = -1;
    private float mShadowLeft = -1;
    private float mShadowRight = -1;

    BeaconCardPanel(Resources res) {
        mRadius = res.getDimension(R.dimen.beacon_thumb_radius);
        mShadowHeight = res.getDimension(R.dimen.beacon_card_panel_shadow);
        mPanelPaint.setColor(0);
    }

    /** @return true if the color has changed */
    boolean setColor(int color) {
        if (mPanelPaint.getColor() == color) {
            return false;
        }
        mPanelPaint.setColor(color);
        return true;
    }

    /** Call before the thumbnail and the text are drawn. */
    void draw(Canvas canvas, View thumb, View info) {
        // The text (and its panel) is hidden on rows that aren't active
        if (mPanelPaint.getAlpha() == 0 || thumb == null || info == null
                || info.getVisibility() != View.VISIBLE || info.getHeight() == 0) {
            return;
        }

        float edge = thumb.getBottom();

        // Everything above the thumbnail's bottom corners stays hidden behind the picture
        canvas.save();
        canvas.clipRect(info.getLeft(), edge - mRadius, info.getRight(), info.getBottom());

        mRect.set(info.getLeft(), edge - mRadius * 3, info.getRight(), info.getBottom());
        canvas.drawRoundRect(mRect, mRadius, mRadius, mPanelPaint);

        drawShadow(canvas, info.getLeft(), info.getRight(), edge, info.getBottom() - mRadius);
        canvas.restore();
    }

    /** Soft shadow of the thumbnail. It follows the curve of the thumbnail's bottom corners. */
    private void drawShadow(Canvas canvas, float left, float right, float edge, float maxBottom) {
        if (mShadowEdge != edge || mShadowLeft != left || mShadowRight != right) {
            mShadowEdge = edge;
            mShadowLeft = left;
            mShadowRight = right;
            mShadowPaint.setShader(new LinearGradient(0, edge, 0, edge + mShadowHeight,
                    SHADOW_COLOR, SHADOW_COLOR & 0x00FFFFFF, Shader.TileMode.CLAMP));
            mLeftCornerPaint.setShader(createCornerShader(left + mRadius, edge - mRadius));
            mRightCornerPaint.setShader(createCornerShader(right - mRadius, edge - mRadius));
        }

        float top = edge - mRadius;
        float bottom = Math.min(edge + mShadowHeight, maxBottom);
        canvas.drawRect(left, top, left + mRadius, bottom, mLeftCornerPaint);
        canvas.drawRect(left + mRadius, top, right - mRadius, bottom, mShadowPaint);
        canvas.drawRect(right - mRadius, top, right, bottom, mRightCornerPaint);
    }

    private Shader createCornerShader(float centerX, float centerY) {
        float reach = mRadius + mShadowHeight;
        return new RadialGradient(centerX, centerY, reach,
                new int[] {SHADOW_COLOR, SHADOW_COLOR, SHADOW_COLOR & 0x00FFFFFF},
                new float[] {0, mRadius / reach, 1}, Shader.TileMode.CLAMP);
    }
}
