/* TestMode: translucent "jelly" button that springs on press. */
package com.swgram;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.TextView;
import androidx.dynamicanimation.animation.*;

public class JellyButton extends TextView {
    final SpringAnimation sx, sy;
    public JellyButton(Context c, CharSequence text, View.OnClickListener l) {
        super(c);
        setText(text); setTextColor(0xFFFFFFFF); setTextSize(15); setGravity(Gravity.CENTER); setPadding(40, 34, 40, 34);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0x40FFFFFF, 0x18FFFFFF});
        g.setCornerRadius(48); g.setStroke(2, 0x55FFFFFF); setBackground(g);
        setOnClickListener(l);
        sx = spring(SpringAnimation.SCALE_X); sy = spring(SpringAnimation.SCALE_Y);
    }
    SpringAnimation spring(DynamicAnimation.ViewProperty p) {
        SpringAnimation a = new SpringAnimation(this, p, 1f);
        a.getSpring().setDampingRatio(0.28f).setStiffness(420f); return a;
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (Sw.on("jelly")) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) { setScaleX(0.9f); setScaleY(1.08f); }
            else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                sx.setStartVelocity(6f).animateToFinalPosition(1f); sy.setStartVelocity(-6f).animateToFinalPosition(1f);
            }
        }
        return super.onTouchEvent(e);
    }
}
