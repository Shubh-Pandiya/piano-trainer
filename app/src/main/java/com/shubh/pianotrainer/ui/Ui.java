package com.shubh.pianotrainer.ui;

import android.app.Activity;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.shubh.pianotrainer.R;

/** Layout helpers shared by screens. */
public final class Ui {
    private Ui() {}

    public static int dp(Activity a, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, a.getResources().getDisplayMetrics()));
    }

    /** Edge-to-edge: adds system bar / cutout / IME insets on top of the view's own padding. */
    public static void insets(View v, boolean top, boolean bottom) {
        final int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(v, (view, wi) -> {
            Insets i = wi.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            view.setPadding(l + i.left, t + (top ? i.top : 0), r + i.right, b + (bottom ? i.bottom : 0));
            return wi;
        });
    }

    public static LinearLayout section(Activity a, ViewGroup parent, String title) {
        View card = LayoutInflater.from(a).inflate(R.layout.item_section, parent, false);
        ((TextView) card.findViewById(R.id.sectionTitle)).setText(title);
        parent.addView(card);
        return card.findViewById(R.id.body);
    }

    public static TextView body(Activity a, String s) {
        TextView t = new TextView(a);
        t.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        t.setTextAppearance(R.style.TextAppearance_PT_BodyMedium);
        t.setLineSpacing(0, 1.2f);
        t.setTextColor(com.google.android.material.color.MaterialColors.getColor(t, com.google.android.material.R.attr.colorOnSurfaceVariant));
        t.setText(s);
        return t;
    }

    public static View empty(Activity a, ViewGroup parent, int icon, String title, String body) {
        View v = LayoutInflater.from(a).inflate(R.layout.view_empty, parent, false);
        ((ImageView) v.findViewById(R.id.emptyIcon)).setImageResource(icon);
        ((TextView) v.findViewById(R.id.emptyTitle)).setText(title);
        ((TextView) v.findViewById(R.id.emptyBody)).setText(body);
        parent.addView(v);
        return v;
    }

    public static View row(Activity a, ViewGroup parent, String name, String value) {
        View v = LayoutInflater.from(a).inflate(R.layout.item_row, parent, false);
        ((TextView) v.findViewById(R.id.name)).setText(name);
        ((TextView) v.findViewById(R.id.value)).setText(value);
        v.setContentDescription(name + ": " + value);
        parent.addView(v);
        return v;
    }

    /** Staggered fade/rise entrance for a column of cards. */
    public static void stagger(ViewGroup column) {
        for (int i = 0; i < column.getChildCount(); i++) {
            View c = column.getChildAt(i);
            c.setAlpha(0f);
            c.setTranslationY(dp((Activity) column.getContext(), 16));
            c.animate().alpha(1f).translationY(0).setStartDelay(40L * i).setDuration(320)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start();
        }
    }

    public static String pct(double v) {
        return Math.round(v * 100) + "%";
    }
}
