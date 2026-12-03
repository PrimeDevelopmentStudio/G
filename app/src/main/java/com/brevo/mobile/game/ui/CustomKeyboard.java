package com.brevo.mobile.game.ui;
//      by 

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.text.Editable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.graphics.drawable.DrawableCompat;

import com.brevo.mobile.game.R;
import com.joom.paranoid.Obfuscate;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

@Obfuscate
public class CustomKeyboard {

    // Native callback (implemented in keyboard.cpp)
    private static native void nativeOnInputEnd(byte[] utf8);
    private static native void nativeOnKeyboardClose();

    public interface InputListener {
        void OnInputEnd(String str);
    }

    private ConstraintLayout mRootLayout = null;
    private ConstraintLayout mKeyboardBg = null;
    private View mExitZone = null;

    private EditText mInputEt = null;

    private ImageButton mHistoryNext = null;
    private ImageButton mHistoryPrev = null;

    private ImageButton mShiftBtn = null;
    private ImageButton mBackspaceBtn = null;
    private ImageButton mSpaceBtn = null;
    private ImageButton mLangBtn = null;
    private ImageButton mEnterBtn = null;

    private final ArrayList<View> mCharButtons = new ArrayList<>();   // 31 slots
    private final ArrayList<View> mExtraButtons = new ArrayList<>();  // btn34, btn35, btn38, btn39

    private final Activity mContext;
    private boolean mIsShowing = false;

    private String mSavedInput = null;

    private final int mMaxHistory = 20;
    private final ArrayList<String> mInputHistory = new ArrayList<>();
    private int mCurrentHistoryMessage = 0;

    private Runnable mAnimTask = null;

    // ===== Layouts / case =====
    private enum LayoutMode { RU, EN, SYM }
    private LayoutMode mLayout = LayoutMode.RU;

    private boolean mCaps = false;
    private boolean mOneShotShift = false;
    private long mLastShiftTap = 0L;

    // 31 letters (11 + 11 + 9)
    private static final String[] RU_LOWER = {
            "Text","Text","Text","Text","Text","Text","Text","Text","Text","Text","Text",
            "Text","Text","Text","Text","Text","Text","Text","Text","Text","Text","Text",
            "Text","Text","Text","Text","Text","Text","Text","Text","Text"
    };
    private static final String[] RU_UPPER = {
            "Y","Ts","U","K","E","N","G","Sh","Shch","Z","Kh",
            "F","Y","V","A","P","R","O","L","D","Zh","E",
            "Ya","Ch","S","M","I","T","","B","Yu"
    };

    // EN layout MUST be exactly 31 (11+11+9)
    private static final String[] EN_LOWER = {
            "q","w","e","r","t","y","u","i","o","p","",
            "a","s","d","f","g","h","j","k","l","","",
            "z","x","c","v","b","n","m","",""
    };
    private static final String[] EN_UPPER = {
            "Q","W","E","R","T","Y","U","I","O","P","",
            "A","S","D","F","G","H","J","K","L","","",
            "Z","X","C","V","B","N","M","",""
    };

    // Symbols/Digits (31)
    private static final String[] SYM = {
            "1","2","3","4","5","6","7","8","9","0","-",
            "@","#","$","%","&","*","(",")","_","+","=",
            "[","]","{","}","<",">","/","\\","|"
    };

    // Extras: btn34, btn35, btn38, btn39
    private static final String[] EXTRA_RU = {"/", ",", "?", "!"};
    private static final String[] EXTRA_EN = {"/", ",", "?", "!"};
    private static final String[] EXTRA_SYM = {".", ",", "?", "!"};

    // ===== visual FX =====
    private static final int PRESS_TEXT_COLOR = Color.parseColor("#FFECE2AB");

    private static final int HL_TINT_IN = Color.parseColor("#33ECE2AB");
    private static final int HL_TINT_OUT = Color.parseColor("#00000000");

    private static final float PRESS_SCALE = 0.94f;
    private static final long PRESS_IN_MS = 55L;
    private static final long PRESS_OUT_MS = 95L;

    // EN “spacing”: make keys a bit narrower -> more air between letters
    private static final float EN_BASE_SCALE_X = 0.93f;

    // tags for base scale
    private static final int TAG_BASE_SX = 0x20000001;
    private static final int TAG_BASE_SY = 0x20000002;

    static {
        try {
            Class<?> va = Class.forName("android.animation.ValueAnimator");
            Method m = va.getDeclaredMethod("setDurationScale", float.class);
            m.setAccessible(true);
            m.invoke(null, 1.0f);
        } catch (Throwable ignored) {}
    }

    public boolean IsShowing() {
        return mIsShowing;
    }

    public CustomKeyboard(Activity act) {
        mContext = act;

        ConstraintLayout layout = (ConstraintLayout) act.getLayoutInflater().inflate(
                R.layout.layout_keyboard,
                null
        );
        mContext.addContentView(layout, new ConstraintLayout.LayoutParams(-1, -1));

        mRootLayout = layout.findViewById(R.id.samp_keyboard_layout);
        mKeyboardBg = layout.findViewById(R.id.keyboard_bg);
        mExitZone = layout.findViewById(R.id.exit_zone);

        mInputEt = layout.findViewById(R.id.keyboard_input);

        // Disable Android soft keyboard
        disableSystemImeForEditText(mInputEt);

        mHistoryNext = layout.findViewById(R.id.history_next);
        mHistoryPrev = layout.findViewById(R.id.history_previous);

        mShiftBtn = layout.findViewById(R.id.btn23);
        mBackspaceBtn = layout.findViewById(R.id.btn33);
        mLangBtn = layout.findViewById(R.id.btn36);
        mSpaceBtn = layout.findViewById(R.id.btn37);
        mEnterBtn = layout.findViewById(R.id.btn40);

        // Row 1
        addCharButton(layout, R.id.btn1);
        addCharButton(layout, R.id.btn2);
        addCharButton(layout, R.id.btn3);
        addCharButton(layout, R.id.btn4);
        addCharButton(layout, R.id.btn5);
        addCharButton(layout, R.id.btn6);
        addCharButton(layout, R.id.btn7);
        addCharButton(layout, R.id.btn8);
        addCharButton(layout, R.id.btn9);
        addCharButton(layout, R.id.btn10);
        addCharButton(layout, R.id.btn11);

        // Row 2
        addCharButton(layout, R.id.btn12);
        addCharButton(layout, R.id.btn13);
        addCharButton(layout, R.id.btn14);
        addCharButton(layout, R.id.btn15);
        addCharButton(layout, R.id.btn16);
        addCharButton(layout, R.id.btn17);
        addCharButton(layout, R.id.btn18);
        addCharButton(layout, R.id.btn19);
        addCharButton(layout, R.id.btn20);
        addCharButton(layout, R.id.btn21);
        addCharButton(layout, R.id.btn22);

        // Row 3 (btn23 shift)
        addCharButton(layout, R.id.btn24);
        addCharButton(layout, R.id.btn25);
        addCharButton(layout, R.id.btn26);
        addCharButton(layout, R.id.btn27);
        addCharButton(layout, R.id.btn28);
        addCharButton(layout, R.id.btn29);
        addCharButton(layout, R.id.btn30);
        addCharButton(layout, R.id.btn31);
        addCharButton(layout, R.id.btn32);

        // Extras
        addExtraButton(layout, R.id.btn34);
        addExtraButton(layout, R.id.btn35);
        addExtraButton(layout, R.id.btn38);
        addExtraButton(layout, R.id.btn39);

        // Disable ALL CAPS transforms
        for (View v : mCharButtons) if (v instanceof TextView) ensureNoAllCaps((TextView) v);
        for (View v : mExtraButtons) if (v instanceof TextView) ensureNoAllCaps((TextView) v);

        // Minimal highlight
        initMinimalHighlight(mHistoryPrev);
        initMinimalHighlight(mHistoryNext);
        initMinimalHighlight(mShiftBtn);
        initMinimalHighlight(mBackspaceBtn);
        initMinimalHighlight(mLangBtn);
        initMinimalHighlight(mSpaceBtn);
        initMinimalHighlight(mEnterBtn);
        for (View v : mCharButtons) initMinimalHighlight(v);
        for (View v : mExtraButtons) initMinimalHighlight(v);

        // Outside click -> close
        if (mExitZone != null) {
            mExitZone.setOnClickListener(v -> {
                try { nativeOnKeyboardClose(); } catch (Throwable t) { HideInputLayout(); }
            });
        }

        // Extra safety: never show system IME on touch/focus
        if (mInputEt != null) {
            mInputEt.setOnTouchListener((v, ev) -> {
                if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    v.requestFocus();
                    hideSystemIme();
                }
                return false;
            });
            mInputEt.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) hideSystemIme();
            });
        }

        // History prev
        if (mHistoryPrev != null) {
            mHistoryPrev.setOnClickListener(v -> {
                fxClick(mHistoryPrev);
                mCurrentHistoryMessage--;
                if (mCurrentHistoryMessage < 0) mCurrentHistoryMessage = 0;

                if (mCurrentHistoryMessage <= 0) {
                    mInputEt.setText("");
                    return;
                }

                mInputEt.setText(mInputHistory.get(mCurrentHistoryMessage - 1));
                mInputEt.setSelection(mInputEt.getText().length());
            });
            attachPressFx(mHistoryPrev, false);
        }

        // History next
        if (mHistoryNext != null) {
            mHistoryNext.setOnClickListener(v -> {
                fxClick(mHistoryNext);
                mCurrentHistoryMessage++;
                if ((mCurrentHistoryMessage - 1) >= mInputHistory.size()) {
                    mCurrentHistoryMessage--;
                }
                if (mCurrentHistoryMessage <= 0) return;

                mInputEt.setText(mInputHistory.get(mCurrentHistoryMessage - 1));
                mInputEt.setSelection(mInputEt.getText().length());
            });
            attachPressFx(mHistoryNext, false);
        }

        // Shift / Caps
        if (mShiftBtn != null) {
            mShiftBtn.setOnClickListener(v -> {
                fxClick(mShiftBtn);

                long now = SystemClock.uptimeMillis();
                boolean dbl = (now - mLastShiftTap) < 320L;
                mLastShiftTap = now;

                if (dbl) {
                    mCaps = !mCaps;
                    mOneShotShift = false;
                } else {
                    if (!mCaps) mOneShotShift = !mOneShotShift;
                }

                updateShiftUi();
                applyLayout(true);
            });
            attachPressFx(mShiftBtn, false);
            mShiftBtn.setOnLongClickListener(v -> {
                mCaps = !mCaps;
                mOneShotShift = false;
                updateShiftUi();
                applyLayout(true);
                fxPulse(mShiftBtn);
                return true;
            });
        }

        // Backspace
        if (mBackspaceBtn != null) {
            mBackspaceBtn.setOnClickListener(v -> {
                fxClick(mBackspaceBtn);
                backspaceOnce();
            });
            attachPressFx(mBackspaceBtn, false);
            mBackspaceBtn.setOnLongClickListener(v -> {
                mInputEt.setText("");
                fxPulse(mBackspaceBtn);
                return true;
            });
        }

        // Space
        if (mSpaceBtn != null) {
            mSpaceBtn.setOnClickListener(v -> {
                fxClick(mSpaceBtn);
                insertText(" ");
            });
            attachPressFx(mSpaceBtn, false);
        }

        // Lang
        if (mLangBtn != null) {
            mLangBtn.setOnClickListener(v -> {
                fxClick(mLangBtn);
                cycleLayoutMode();
            });
            attachPressFx(mLangBtn, false);
        }

        // Enter
        if (mEnterBtn != null) {
            mEnterBtn.setOnClickListener(v -> {
                fxClick(mEnterBtn);
                submitInput();
            });
            attachPressFx(mEnterBtn, false);
        }

        // Character keys
        for (View key : mCharButtons) {
            attachPressFx(key, true);
            key.setOnClickListener(v -> {
                if (!(v instanceof TextView)) return;
                CharSequence cs = ((TextView) v).getText();
                if (cs == null) return;

                String s = cs.toString();
                if (s.isEmpty()) return;

                if (mLayout != LayoutMode.SYM && s.length() == 1 && Character.isLetter(s.charAt(0))) {
                    boolean upper = mCaps || mOneShotShift;
                    s = upper ? s.toUpperCase() : s.toLowerCase();
                }

                insertText(s);

                if (mOneShotShift) {
                    mOneShotShift = false;
                    updateShiftUi();
                    applyLayout(false);
                }
            });
        }

        // Extra keys
        for (View key : mExtraButtons) {
            attachPressFx(key, true);
            key.setOnClickListener(v -> {
                if (!(v instanceof TextView)) return;
                CharSequence cs = ((TextView) v).getText();
                if (cs == null) return;
                String s = cs.toString();
                if (s.isEmpty()) return;
                insertText(s);
            });
        }

        mInputEt.setOnEditorActionListener((textView, actionId, keyEvent) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE
                    || actionId == android.view.inputmethod.EditorInfo.IME_ACTION_NEXT) {
                submitInput();
            }
            return false;
        });

        updateShiftUi();
        updateLangUi();
        applyLayout(false);
        HideInputLayout();
    }

    private void addCharButton(View root, int id) {
        View v = root.findViewById(id);
        if (v != null) {
            // default base scale
            setBaseScale(v, 1.0f, 1.0f);
            mCharButtons.add(v);
        }
    }

    private void addExtraButton(View root, int id) {
        View v = root.findViewById(id);
        if (v != null) {
            setBaseScale(v, 1.0f, 1.0f);
            mExtraButtons.add(v);
        }
    }

    private void cycleLayoutMode() {
        switch (mLayout) {
            case RU:  mLayout = LayoutMode.EN;  break;
            case EN:  mLayout = LayoutMode.SYM; break;
            case SYM:
            default:  mLayout = LayoutMode.RU;  break;
        }

        updateShiftUi();
        updateLangUi();
        applyLayout(true);
    }

    private void updateShiftUi() {
        if (mShiftBtn == null) return;

        if (mLayout == LayoutMode.SYM) {
            mShiftBtn.setAlpha(0.35f);
            mShiftBtn.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP);
            return;
        }

        if (mCaps) {
            mShiftBtn.setAlpha(1.0f);
            mShiftBtn.setColorFilter(PRESS_TEXT_COLOR, PorterDuff.Mode.SRC_ATOP);
        } else if (mOneShotShift) {
            mShiftBtn.setAlpha(0.9f);
            mShiftBtn.setColorFilter(PRESS_TEXT_COLOR, PorterDuff.Mode.SRC_ATOP);
        } else {
            mShiftBtn.setAlpha(0.65f);
            mShiftBtn.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP);
        }
    }

    private void updateLangUi() {
        if (mLangBtn == null) return;
        if (mLayout == LayoutMode.RU) {
            mLangBtn.setAlpha(1.0f);
            mLangBtn.setColorFilter(PRESS_TEXT_COLOR, PorterDuff.Mode.SRC_ATOP);
        } else if (mLayout == LayoutMode.EN) {
            mLangBtn.setAlpha(1.0f);
            mLangBtn.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP);
        } else {
            mLangBtn.setAlpha(0.85f);
            mLangBtn.setColorFilter(PRESS_TEXT_COLOR, PorterDuff.Mode.SRC_ATOP);
        }
    }

    private void applyLayout(boolean animate) {
        if (mCharButtons.size() < 31) return;

        final boolean upper = (mCaps || mOneShotShift);

        final String[] letters;
        if (mLayout == LayoutMode.RU) letters = upper ? RU_UPPER : RU_LOWER;
        else if (mLayout == LayoutMode.EN) letters = upper ? EN_UPPER : EN_LOWER;
        else letters = SYM;

        // EN spacing effect: slightly narrower buttons
        final float baseX = (mLayout == LayoutMode.EN) ? EN_BASE_SCALE_X : 1.0f;

        for (int i = 0; i < 31; i++) {
            View v = mCharButtons.get(i);
            if (!(v instanceof TextView)) continue;

            // apply base scale (and remember it for animations)
            setBaseScale(v, baseX, 1.0f);

            String t = getSafeSlot(letters, i);
            setKeyText((TextView) v, t, animate);

            if (t == null || t.length() == 0) {
                v.setEnabled(false);
                v.setAlpha(0.0f);
            } else {
                v.setEnabled(true);
                v.setAlpha(1.0f);
            }
        }

        final String[] extra;
        if (mLayout == LayoutMode.SYM) extra = EXTRA_SYM;
        else if (mLayout == LayoutMode.EN) extra = EXTRA_EN;
        else extra = EXTRA_RU;

        for (int i = 0; i < mExtraButtons.size() && i < 4; i++) {
            View v = mExtraButtons.get(i);
            if (!(v instanceof TextView)) continue;

            setBaseScale(v, baseX, 1.0f);

            String t = getSafeSlot(extra, i);
            setKeyText((TextView) v, t, animate);

            if (t == null || t.length() == 0) {
                v.setEnabled(false);
                v.setAlpha(0.0f);
            } else {
                v.setEnabled(true);
                v.setAlpha(1.0f);
            }
        }
    }

    private String getSafeSlot(String[] arr, int i) {
        if (arr == null) return "";
        if (i < 0 || i >= arr.length) return "";
        String t = arr[i];
        return (t == null) ? "" : t;
    }

    private void ensureNoAllCaps(TextView tv) {
        try {
            if (tv instanceof Button) ((Button) tv).setAllCaps(false);
            tv.setTransformationMethod(null);
        } catch (Throwable ignored) {}
    }

    private void setKeyText(TextView tv, String text, boolean animate) {
        if (!animate) {
            tv.setText(text);
            return;
        }

        tv.animate().cancel();
        tv.animate()
                .alpha(0.0f)
                .setDuration(70L)
                .withEndAction(() -> {
                    tv.setText(text);
                    tv.animate().alpha(1.0f).setDuration(90L).start();
                })
                .start();
    }

    private void insertText(String s) {
        if (mInputEt == null) return;
        Editable e = mInputEt.getText();
        if (e == null) return;

        int start = Math.max(0, mInputEt.getSelectionStart());
        int end = Math.max(0, mInputEt.getSelectionEnd());
        int min = Math.min(start, end);
        int max = Math.max(start, end);

        e.replace(min, max, s);
        int newPos = min + s.length();
        mInputEt.setSelection(Math.min(newPos, e.length()));
    }

    private void backspaceOnce() {
        if (mInputEt == null) return;
        Editable e = mInputEt.getText();
        if (e == null) return;

        int start = mInputEt.getSelectionStart();
        int end = mInputEt.getSelectionEnd();
        if (start < 0 || end < 0) return;

        if (start != end) {
            int min = Math.min(start, end);
            int max = Math.max(start, end);
            e.delete(min, max);
            mInputEt.setSelection(min);
            return;
        }

        if (start == 0) return;
        e.delete(start - 1, start);
        mInputEt.setSelection(start - 1);
    }

    private void submitInput() {
        Editable editableText = mInputEt.getText();
        if (editableText == null) return;

        String str = editableText.toString();
        mInputEt.setText("");

        try { nativeOnInputEnd(str.getBytes(StandardCharsets.UTF_8)); }
        catch (Throwable ignored) {}

        OnInputEnd(str);
        HideInputLayout();
    }

    public void onHeightChanged(int height) {
        if (mKeyboardBg == null) return;

        ViewGroup.LayoutParams lp = mKeyboardBg.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
            mlp.bottomMargin = height;
            mKeyboardBg.setLayoutParams(mlp);
        }
    }

    public void ShowInputLayout() {
        mIsShowing = true;

        if (mRootLayout != null) mRootLayout.setVisibility(View.INVISIBLE);

        mInputEt.requestFocus();
        hideSystemIme();

        if (mAnimTask != null && mRootLayout != null) {
            mRootLayout.removeCallbacks(mAnimTask);
            mAnimTask = null;
        }

        mAnimTask = () -> {
            if (mRootLayout != null) mRootLayout.setVisibility(View.VISIBLE);
            mInputEt.requestFocus();
            hideSystemIme();
            fxAppear(mKeyboardBg);
        };

        if (mRootLayout != null) mRootLayout.postDelayed(mAnimTask, 60);

        mCurrentHistoryMessage = 0;

        if (mSavedInput != null) {
            mInputEt.setText(mSavedInput);
            mInputEt.setSelection(mInputEt.getText().length());
        }
    }

    public void HideInputLayout() {
        mCurrentHistoryMessage = 0;

        if (mInputEt != null && mInputEt.getEditableText() != null) {
            mSavedInput = mInputEt.getEditableText().toString();
        }

        if (mAnimTask != null && mRootLayout != null) {
            mRootLayout.removeCallbacks(mAnimTask);
            mAnimTask = null;
        }

        hideSystemIme();

        if (mRootLayout != null) {
            fxDisappear(mKeyboardBg, () -> {
                if (mRootLayout != null) mRootLayout.setVisibility(View.GONE);
            });
        }

        mIsShowing = false;
    }

    private void hideSystemIme() {
        try {
            InputMethodManager imm = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
            View focus = mContext.getCurrentFocus();
            if (imm != null && focus != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
        } catch (Throwable ignored) {}
    }

    private void disableSystemImeForEditText(EditText et) {
        if (et == null) return;

        try { et.setShowSoftInputOnFocus(false); } catch (Throwable ignored) {}

        try {
            Method m = EditText.class.getMethod("setShowSoftInputOnFocus", boolean.class);
            m.setAccessible(true);
            m.invoke(et, false);
        } catch (Throwable ignored) {}

        try {
            et.setFocusable(true);
            et.setFocusableInTouchMode(true);
        } catch (Throwable ignored) {}
    }

    private void OnInputEnd(String str) {
        if (mInputHistory.size() >= mMaxHistory) {
            mInputHistory.remove(mInputHistory.size() - 1);
        }
        mInputHistory.add(0, str);

        if (mContext instanceof InputListener) {
            InputListener listener = (InputListener) mContext;
            listener.OnInputEnd(str);
        }
    }

    // ===================== Minimal highlight =====================

    private void initMinimalHighlight(View v) {
        if (v == null) return;
        try {
            Drawable bg = v.getBackground();
            if (bg == null) return;

            Drawable wrapped = DrawableCompat.wrap(bg.mutate());
            v.setBackground(wrapped);
            DrawableCompat.setTint(wrapped, HL_TINT_OUT);
            DrawableCompat.setTintMode(wrapped, PorterDuff.Mode.SRC_ATOP);
        } catch (Throwable ignored) {}
    }

    private void setHighlight(View v, boolean on) {
        if (v == null) return;
        try {
            Drawable bg = v.getBackground();
            if (bg == null) return;
            Drawable w = DrawableCompat.wrap(bg);
            DrawableCompat.setTint(w, on ? HL_TINT_IN : HL_TINT_OUT);
            DrawableCompat.setTintMode(w, PorterDuff.Mode.SRC_ATOP);
        } catch (Throwable ignored) {}
    }

    // ===================== Base scale helpers =====================

    private void setBaseScale(View v, float sx, float sy) {
        if (v == null) return;
        v.setTag(TAG_BASE_SX, sx);
        v.setTag(TAG_BASE_SY, sy);
        v.setScaleX(sx);
        v.setScaleY(sy);
    }

    private float getBaseScaleX(View v) {
        Object o = (v != null) ? v.getTag(TAG_BASE_SX) : null;
        return (o instanceof Float) ? (Float) o : 1.0f;
    }

    private float getBaseScaleY(View v) {
        Object o = (v != null) ? v.getTag(TAG_BASE_SY) : null;
        return (o instanceof Float) ? (Float) o : 1.0f;
    }

    // ===================== FX helpers =====================

    private void attachPressFx(View v, boolean forTextKey) {
        if (v == null) return;

        v.setHapticFeedbackEnabled(true);

        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    fxPressIn(view, forTextKey);
                    break;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_UP:
                    fxPressOut(view, forTextKey);
                    break;
            }
            return false;
        });
    }

    private void fxPressIn(View v, boolean forTextKey) {
        if (v == null) return;

        setHighlight(v, true);

        float bx = getBaseScaleX(v);
        float by = getBaseScaleY(v);

        v.animate().cancel();
        v.animate()
                .scaleX(bx * PRESS_SCALE)
                .scaleY(by * PRESS_SCALE)
                .alpha(0.96f)
                .setDuration(PRESS_IN_MS)
                .start();

        if (forTextKey && v instanceof TextView) {
            ((TextView) v).setTextColor(PRESS_TEXT_COLOR);
        } else if (v instanceof ImageButton) {
            ((ImageButton) v).setColorFilter(PRESS_TEXT_COLOR, PorterDuff.Mode.SRC_ATOP);
        }
    }

    private void fxPressOut(View v, boolean forTextKey) {
        if (v == null) return;

        setHighlight(v, false);

        float bx = getBaseScaleX(v);
        float by = getBaseScaleY(v);

        v.animate().cancel();
        v.animate()
                .scaleX(bx)
                .scaleY(by)
                .alpha(1.0f)
                .setDuration(PRESS_OUT_MS)
                .setListener(null)
                .start();

        if (forTextKey && v instanceof TextView) {
            ((TextView) v).setTextColor(Color.WHITE);
        } else if (v instanceof ImageButton) {
            if (v == mShiftBtn) updateShiftUi();
            else if (v == mLangBtn) updateLangUi();
            else ((ImageButton) v).setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP);
        }
    }

    private void fxClick(View v) {
        if (v == null) return;
        fxPulse(v);
    }

    private void fxPulse(View v) {
        if (v == null) return;

        float bx = getBaseScaleX(v);
        float by = getBaseScaleY(v);

        v.animate().cancel();
        v.animate()
                .scaleX(bx * 0.98f)
                .scaleY(by * 0.98f)
                .setDuration(60L)
                .withEndAction(() ->
                        v.animate().scaleX(bx).scaleY(by).setDuration(110L).start()
                )
                .start();
    }

    private void fxAppear(View v) {
        if (v == null) return;
        v.setPivotY(v.getHeight());
        v.setPivotX(v.getWidth() / 2f);
        v.setAlpha(0.0f);
        v.setScaleY(0.92f);
        v.animate().cancel();
        v.animate()
                .alpha(1.0f)
                .scaleY(1.0f)
                .setDuration(180L)
                .setListener(null)
                .start();
    }

    private void fxDisappear(View v, Runnable end) {
        if (v == null) { if (end != null) end.run(); return; }
        v.animate().cancel();
        v.animate()
                .alpha(0.0f)
                .scaleY(0.92f)
                .setDuration(150L)
                .setListener(new AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(Animator animation) {
                        if (end != null) end.run();
                    }
                })
                .start();
    }
}