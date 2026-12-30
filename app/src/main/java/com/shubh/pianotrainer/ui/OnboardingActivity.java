package com.shubh.pianotrainer.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.core.Progress;

/** First-run intro: what to expect (honestly), then two quick setup questions. */
public final class OnboardingActivity extends BaseActivity {
    @Override
    protected boolean allowsUpdatePrompt() {
        return false;
    }

    private static final int[] ICONS = {R.drawable.ic_piano, R.drawable.ic_touch_app, R.drawable.ic_school};
    private static final String[] TITLES = {
            "Ten focused minutes a day",
            "Feedback on every note",
            "Built on how people learn"};
    private static final String[] BODIES = {
            "A first-week course of short, active lessons on a realistic keyboard — from finding middle C to playing with both hands.",
            "The app listens to your taps and tells you exactly what to change: which key, which finger, early or late. Real-keyboard steps are rated by you, and kept separate.",
            "Recall from memory, spaced reviews, gradual tempo increases and mixed practice. No accounts, no ads, everything stays on this phone. Progress takes regular practice — no shortcuts promised."};

    private int page;
    private FrameLayout host;
    private LinearLayout dots;
    private MaterialButton next;
    private MaterialButtonToggleGroup keyboardGroup;
    private TextInputEditText planInput;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_onboarding);
        Ui.insets(findViewById(R.id.root), true, true);
        host = findViewById(R.id.pageHost);
        dots = findViewById(R.id.dots);
        next = findViewById(R.id.next);
        findViewById(R.id.skip).setOnClickListener(v -> show(3));
        next.setOnClickListener(v -> {
            if (page < 3) show(page + 1);
            else finishSetup();
        });
        show(0);
    }

    private void show(int p) {
        page = p;
        View v = p < 3 ? introPage(p) : setupPage();
        v.setAlpha(0f);
        v.setTranslationX(Ui.dp(this, 24));
        host.removeAllViews();
        host.addView(v);
        v.animate().alpha(1f).translationX(0).setDuration(280).start();
        findViewById(R.id.skip).setVisibility(p < 3 ? View.VISIBLE : View.INVISIBLE);
        next.setText(p < 3 ? "Continue" : "Get started");
        dots.removeAllViews();
        for (int i = 0; i < 4; i++) {
            View dot = new View(this);
            int w = Ui.dp(this, i == p ? 24 : 8);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, Ui.dp(this, 8));
            lp.setMarginStart(Ui.dp(this, 4));
            lp.setMarginEnd(Ui.dp(this, 4));
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setCornerRadius(Ui.dp(this, 4));
            g.setColor(MaterialColors.getColor(dots, i == p ? androidx.appcompat.R.attr.colorPrimary
                    : com.google.android.material.R.attr.colorOutlineVariant));
            dot.setBackground(g);
            dots.addView(dot, lp);
        }
        host.announceForAccessibility("Step " + (p + 1) + " of 4");
    }

    private View introPage(int p) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(0, Ui.dp(this, 48), 0, 0);
        ImageView art = new ImageView(this);
        art.setBackgroundResource(R.drawable.bg_illustration);
        art.setImageResource(ICONS[p]);
        art.setColorFilter(getColor(R.color.brass));
        int pad = Ui.dp(this, 44);
        art.setPadding(pad, pad, pad, pad);
        art.setElevation(Ui.dp(this, 8));
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        col.addView(art, new LinearLayout.LayoutParams(Ui.dp(this, 176), Ui.dp(this, 176)));
        TextView t = new TextView(this);
        t.setTextAppearance(R.style.TextAppearance_PT_HeadlineLarge);
        t.setText(TITLES[p]);
        t.setGravity(Gravity.CENTER);
        t.setAccessibilityHeading(true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 40);
        col.addView(t, tlp);
        TextView body = Ui.body(this, BODIES[p]);
        body.setTextAppearance(R.style.TextAppearance_PT_BodyLarge);
        body.setTextColor(MaterialColors.getColor(host, com.google.android.material.R.attr.colorOnSurfaceVariant));
        body.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 12);
        col.addView(body, blp);
        return col;
    }

    private View setupPage() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(this, 24), 0, 0);
        TextView t = new TextView(this);
        t.setTextAppearance(R.style.TextAppearance_PT_HeadlineLarge);
        t.setText("Two quick questions");
        t.setAccessibilityHeading(true);
        col.addView(t);

        TextView q1 = new TextView(this);
        q1.setTextAppearance(R.style.TextAppearance_PT_TitleMedium);
        q1.setText("Do you have a piano or keyboard nearby?");
        q1.setPadding(0, Ui.dp(this, 28), 0, Ui.dp(this, 4));
        col.addView(q1);
        col.addView(Ui.body(this, "Each lesson ends with a short real-keyboard step. You can always skip it."));
        keyboardGroup = new MaterialButtonToggleGroup(this);
        keyboardGroup.setSingleSelection(true);
        keyboardGroup.setSelectionRequired(true);
        String[][] opts = {{Prefs.KEYBOARD_YES, "Yes"}, {Prefs.KEYBOARD_SOMETIMES, "Sometimes"}, {Prefs.KEYBOARD_NOT_YET, "Not yet"}};
        for (String[] o : opts) {
            MaterialButton mb = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            mb.setId(View.generateViewId());
            mb.setTag(o[0]);
            mb.setText(o[1]);
            mb.setPaddingRelative(Ui.dp(this, 4), mb.getPaddingTop(), Ui.dp(this, 4), mb.getPaddingBottom());
            mb.setMaxLines(1);
            keyboardGroup.addView(mb, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            if (o[0].equals(Prefs.keyboard(this))) keyboardGroup.check(mb.getId());
        }
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(this, 12);
        col.addView(keyboardGroup, glp);

        TextView q2 = new TextView(this);
        q2.setTextAppearance(R.style.TextAppearance_PT_TitleMedium);
        q2.setText("When and where will you practise?");
        q2.setPadding(0, Ui.dp(this, 32), 0, Ui.dp(this, 4));
        col.addView(q2);
        col.addView(Ui.body(this, "A specific plan makes it much more likely to happen. You can change it after each session."));
        TextInputLayout til = new TextInputLayout(this, null, com.google.android.material.R.attr.textInputOutlinedStyle);
        til.setHint("e.g. After dinner, at the desk");
        til.setStartIconDrawable(R.drawable.ic_event);
        planInput = new TextInputEditText(til.getContext());
        planInput.setSingleLine(true);
        planInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        planInput.setText(Store.load(this).practicePlan);
        til.addView(planInput);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 12);
        col.addView(til, tlp);
        return col;
    }

    private void finishSetup() {
        View checked = keyboardGroup.findViewById(keyboardGroup.getCheckedButtonId());
        if (checked != null) Prefs.setKeyboard(this, (String) checked.getTag());
        Progress p = Store.load(this);
        if (planInput.getText() != null && planInput.getText().length() > 0) {
            p.practicePlan = planInput.getText().toString().trim();
            Store.save(this, p);
        }
        Prefs.setOnboarded(this);
        Haptics.confirm(next);
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
