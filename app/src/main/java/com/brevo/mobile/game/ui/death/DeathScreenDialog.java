package com.brevo.mobile.game.ui.death;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.nvidia.devtech.NvEventQueueActivity;
import com.brevo.mobile.game.R;

public final class DeathScreenDialog {
    public static final class State {
        public final String title;
        public final String description;
        public final String killer;
        public final String weapon;
        public final String reason;
        public final boolean canCallMedic;
        public final boolean medicCalled;
        public final int medicWait;
        public final boolean canHospital;
        public final int hospitalWait;
        public final boolean canSkipWait;
        public final boolean skipUsed;

        public State(String title,
                     String description,
                     String killer,
                     String weapon,
                     String reason,
                     boolean canCallMedic,
                     boolean medicCalled,
                     int medicWait,
                     boolean canHospital,
                     int hospitalWait,
                     boolean canSkipWait,
                     boolean skipUsed) {
            this.title = title;
            this.description = description;
            this.killer = killer;
            this.weapon = weapon;
            this.reason = reason;
            this.canCallMedic = canCallMedic;
            this.medicCalled = medicCalled;
            this.medicWait = medicWait;
            this.canHospital = canHospital;
            this.hospitalWait = hospitalWait;
            this.canSkipWait = canSkipWait;
            this.skipUsed = skipUsed;
        }
    }

    private static final int COLOR_WHITE = Color.parseColor("#FFFFFF");
    private static final int COLOR_ACCENT_RED = Color.parseColor("#FF4A43");
    private static final int COLOR_INFO = Color.parseColor("#D8D8D8");
    private static final int COLOR_BUTTON_RED_TEXT = Color.parseColor("#FFFFFF");
    private static final int COLOR_BUTTON_YELLOW_TEXT = Color.parseColor("#3A2A00");
    private static final int COLOR_VIP_TEXT = Color.parseColor("#FFD64E");

    private static final int COLOR_KILLER = Color.parseColor("#FF5A5A");
    private static final int COLOR_WEAPON = Color.parseColor("#FFD54A");
    private static final int COLOR_REASON = Color.parseColor("#FF8A80");
    private static final int COLOR_LABEL = Color.parseColor("#FFFFFF");
    private static final int COLOR_DESCRIPTION = Color.parseColor("#E8E8E8");

    private Activity activity;
    private View rootView;
    private TextView deathTitle;
    private TextView deathDescription;
    private TextView deathInfoText;
    private TextView callMedicBtn;
    private TextView waitMedicTxt;
    private TextView loseConsciousnessBtn;
    private TextView waitConsciousnessTxt;
    private TextView buyVip;
    private ImageView buyVipIc;
    private TextView boughtVipText;
    private ImageView boughtVipIc;
    private ImageView boughtVipBg;

    public DeathScreenDialog(Activity activity) {
        attach(activity);
        ensureInflated();
    }

    public void attach(Activity activity) {
        this.activity = activity;
    }

    private void ensureInflated() {
        if (rootView != null) {
            return;
        }

        rootView = LayoutInflater.from(activity).inflate(R.layout.death_screen_layout, null, false);
        rootView.setClickable(true);
        rootView.setFocusable(true);

        deathTitle = rootView.findViewById(R.id.deathTitle);
        deathDescription = rootView.findViewById(R.id.deathDescription);
        deathInfoText = rootView.findViewById(R.id.deathInfoText);
        callMedicBtn = rootView.findViewById(R.id.callMedicBtn);
        waitMedicTxt = rootView.findViewById(R.id.waitMedicTxt);
        loseConsciousnessBtn = rootView.findViewById(R.id.loseConsciousnessBtn);
        waitConsciousnessTxt = rootView.findViewById(R.id.waitConsciousnessTxt);
        buyVip = rootView.findViewById(R.id.buyVip);
        buyVipIc = rootView.findViewById(R.id.buyVipIc);
        boughtVipText = rootView.findViewById(R.id.boughtVipText);
        boughtVipIc = rootView.findViewById(R.id.boughtVipIc);
        boughtVipBg = rootView.findViewById(R.id.boughtVipBg);

        callMedicBtn.setOnClickListener(v -> DeathBridge.nativeSendDeathCallMedic());
        loseConsciousnessBtn.setOnClickListener(v -> DeathBridge.nativeSendDeathToHospital());
        buyVip.setOnClickListener(v -> DeathBridge.nativeSendDeathSkipWait());
        rootView.setOnLongClickListener(v -> {
            DeathBridge.nativeSendDeathHide();
            return true;
        });
    }

    public void show(State state) {
        activity.runOnUiThread(() -> {
            ensureInflated();
            bind(state);
            attachToRoot();
            hideHud(true);
            rootView.setVisibility(View.VISIBLE);
        });
    }

    public void update(State state) {
        activity.runOnUiThread(() -> {
            ensureInflated();
            bind(state);
        });
    }

    public void hide() {
        activity.runOnUiThread(() -> {
            if (rootView == null) {
                return;
            }
            rootView.setVisibility(View.GONE);
            ViewGroup parent = (ViewGroup) rootView.getParent();
            if (parent != null) {
                parent.removeView(rootView);
            }
            hideHud(false);
        });
    }

    private void attachToRoot() {
        FrameLayout uiRoot = activity.findViewById(R.id.ui_layout);
        if (uiRoot == null) {
            uiRoot = activity.findViewById(android.R.id.content);
        }
        if (uiRoot == null) {
            return;
        }

        ViewGroup parent = (ViewGroup) rootView.getParent();
        if (parent != null && parent != uiRoot) {
            parent.removeView(rootView);
        }

        if (rootView.getParent() == null) {
            uiRoot.addView(rootView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));
        }

        rootView.bringToFront();
        uiRoot.bringChildToFront(rootView);
    }

    private void bind(State state) {
        applyForcedColors();

        String killerText = nonEmpty(state.killer, "Text");
        String weaponText = nonEmpty(state.weapon, "Text");
        String reasonText = nonEmpty(state.reason, "Text");

        deathTitle.setText(buildStyledTitle());
        deathDescription.setText(buildColoredDescription(killerText, weaponText));
        deathInfoText.setText(buildColoredInfoText(killerText, weaponText, reasonText));

        boolean canMedicNow = state.canCallMedic && !state.medicCalled;
        callMedicBtn.setEnabled(canMedicNow);
        callMedicBtn.setAlpha(canMedicNow ? 1.0f : 0.55f);
        callMedicBtn.setText(state.medicCalled ? "VRACh VYZVAN" : "VYZVAT VRAChA");
        waitMedicTxt.setText(
                state.medicCalled
                        ? "OZhIDANIE VRAChA"
                        : (state.medicWait > 0 ? ("DOSTUPNO ChEREZ " + state.medicWait + " SEK") : "DOSTUPNO SEYChAS")
        );

        loseConsciousnessBtn.setEnabled(state.canHospital);
        loseConsciousnessBtn.setAlpha(state.canHospital ? 1.0f : 0.55f);
        loseConsciousnessBtn.setText("V BOLNITsU");
        waitConsciousnessTxt.setText(
                state.canHospital ? "DOSTUPNO SEYChAS" : ("ChEREZ " + Math.max(state.hospitalWait, 0) + " SEK")
        );

        boolean showSkip = state.canSkipWait;
        buyVip.setVisibility(showSkip ? View.VISIBLE : View.GONE);
        buyVipIc.setVisibility(showSkip ? View.VISIBLE : View.GONE);
        boughtVipBg.setVisibility(showSkip && state.skipUsed ? View.VISIBLE : View.GONE);
        boughtVipText.setVisibility(showSkip && state.skipUsed ? View.VISIBLE : View.GONE);
        boughtVipIc.setVisibility(showSkip && state.skipUsed ? View.VISIBLE : View.GONE);

        if (showSkip) {
            buyVip.setEnabled(!state.skipUsed);
            buyVip.setAlpha(state.skipUsed ? 0.55f : 1.0f);
            buyVip.setText(state.skipUsed ? "OZhIDANIE UBRANO" : "UBRAT OZhIDANIE");
            buyVip.setTextColor(COLOR_VIP_TEXT);
            boughtVipText.setText("VIP / PREMIUM");
            boughtVipText.setTextColor(COLOR_VIP_TEXT);
        }
    }

    private void applyForcedColors() {
        deathTitle.setTextColor(COLOR_WHITE);
        deathDescription.setTextColor(COLOR_DESCRIPTION);
        deathInfoText.setTextColor(COLOR_INFO);

        callMedicBtn.setTextColor(COLOR_BUTTON_RED_TEXT);
        waitMedicTxt.setTextColor(COLOR_WHITE);

        loseConsciousnessBtn.setTextColor(COLOR_BUTTON_YELLOW_TEXT);
        waitConsciousnessTxt.setTextColor(COLOR_WHITE);

        buyVip.setTextColor(COLOR_VIP_TEXT);
        boughtVipText.setTextColor(COLOR_VIP_TEXT);
    }

    private CharSequence buildStyledTitle() {
        String title = "VY V KRITIChESKOM SOSTOYaNII";
        SpannableString span = new SpannableString(title);

        int redStart = title.indexOf("KRITIChESKOM");
        int redEnd = redStart + "KRITIChESKOM".length();

        if (redStart > 0) {
            span.setSpan(new ForegroundColorSpan(COLOR_WHITE), 0, redStart, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        span.setSpan(new ForegroundColorSpan(COLOR_ACCENT_RED), redStart, redEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (redEnd < title.length()) {
            span.setSpan(new ForegroundColorSpan(COLOR_WHITE), redEnd, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        return span;
    }

    private CharSequence buildColoredDescription(String killer, String weapon) {
        SpannableStringBuilder sb = new SpannableStringBuilder();

        appendColored(sb, "Text", COLOR_LABEL, false);
        appendColored(sb, killer, COLOR_KILLER, true);
        appendColored(sb, "Text", COLOR_LABEL, false);
        appendColored(sb, weapon, COLOR_WEAPON, true);

        return sb;
    }

    private CharSequence buildColoredInfoText(String killer, String weapon, String reason) {
        SpannableStringBuilder sb = new SpannableStringBuilder();

        appendColored(sb, "KTO: ", COLOR_LABEL, false);
        appendColored(sb, killer, COLOR_KILLER, true);
        appendColored(sb, "\nIZ ChEGO: ", COLOR_LABEL, false);
        appendColored(sb, weapon, COLOR_WEAPON, true);
        appendColored(sb, "\nPRIChINA: ", COLOR_LABEL, false);
        appendColored(sb, reason, COLOR_REASON, true);

        return sb;
    }

    private void appendColored(SpannableStringBuilder sb, String text, int color, boolean bold) {
        int start = sb.length();
        sb.append(text);
        int end = sb.length();
        sb.setSpan(new ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (bold) {
            sb.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private void hideHud(boolean hidden) {
        if (activity instanceof NvEventQueueActivity) {
            NvEventQueueActivity nv = (NvEventQueueActivity) activity;
            if (hidden) {
                nv.hideHud();
                nv.hideSpeed();
            } else {
                nv.showHud();
            }
        }
    }

    private static String nonEmpty(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }
}
