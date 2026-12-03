package com.brevo.mobile.launcher.activities;

import android.Manifest;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.brevo.mobile.game.R;
import com.brevo.mobile.launcher.MainFragment;
import com.brevo.mobile.launcher.util.Lists;
import com.brevo.mobile.launcher.web.Interface;
import com.brevo.mobile.launcher.web.NewsInfoResponse;
import com.brevo.mobile.launcher.web.ServerInfoResponse;
import com.brevo.mobile.launcher.Config;

import com.google.gson.GsonBuilder;

import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

import retrofit2.*;
import retrofit2.converter.gson.GsonConverterFactory;

public class MainActivity extends AppCompatActivity {

    private View loader;
    private View loaderTitle;

    // Nick overlay fields (from your launcher_main layout)
    private EditText changeFirstNameBox;
    private EditText changeLastNameBox;
    private View changeNickNameButt; // "SOKhRANIT" (AppCompatButton)

    // =====================================================
    // CLICK SOUND (GLOBAL)
    // =====================================================

    private SoundPool clickSoundPool;
    private int clickSoundId = 0;
    private volatile boolean clickSoundLoaded = false;

    private void initClickSound() {
        if (clickSoundPool != null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA) // Text SONIFICATION
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();
            clickSoundPool = new SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build();
        } else {
            //noinspection deprecation
            clickSoundPool = new SoundPool(6, android.media.AudioManager.STREAM_MUSIC, 0);
        }

        clickSoundLoaded = false;
        clickSoundId = clickSoundPool.load(this, R.raw.click_sound, 1);

        clickSoundPool.setOnLoadCompleteListener((sp, sampleId, status) -> {
            if (sampleId == clickSoundId && status == 0) clickSoundLoaded = true;
        });
    }

    private void playClickSound() {
        if (clickSoundPool == null || clickSoundId == 0) return;
        if (!clickSoundLoaded) return;
// Source comment
        clickSoundPool.play(clickSoundId, 1f, 1f, 1, 0, 1f);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (clickSoundPool != null) {
            clickSoundPool.release();
            clickSoundPool = null;
        }
    }
    /**
     * VText Text Text Text Text Text View Text Text.
     * NText Text Text onClick (Text TouchListener, Text setOnClickListener).
     */
    private void installGlobalClickSound(View root) {
        if (root == null) return;

        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
// Source comment
            for (int i = 0; i < vg.getChildCount(); i++) {
                installGlobalClickSound(vg.getChildAt(i));
            }
// Source comment
            vg.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                @Override
                public void onChildViewAdded(View parent, View child) {
                    installGlobalClickSound(child);
                }

                @Override
                public void onChildViewRemoved(View parent, View child) {
                    // nothing
                }
            });
        }
// Source comment
        if (root instanceof EditText) return;
// Source comment
        root.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (v.isEnabled()
                        && v.isClickable()
                        && v.getVisibility() == View.VISIBLE
                        && v.getAlpha() > 0.01f) {
                    playClickSound();
                }
            }
            return false; // Text Text Text Text
        });
    }
    // =====================================================
    // SYSTEM UI
    // =====================================================

    private void hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            );
        }
    }

    // =====================================================
    // FORCE ANIMATION (WORKS EVEN IF DISABLED IN SYSTEM)
    // =====================================================

    private void animateFade(View view, boolean show, Runnable end) {

        float start = show ? 0f : 1f;
        float endValue = show ? 1f : 0f;

        view.setVisibility(View.VISIBLE);
        view.setAlpha(start);
        view.setScaleX(show ? 0.96f : 1f);
        view.setScaleY(show ? 0.96f : 1f);

        ValueAnimator animator = ValueAnimator.ofFloat(start, endValue);
        animator.setDuration(280);
        animator.setInterpolator(new DecelerateInterpolator());

        animator.addUpdateListener(a -> {
            float v = (float) a.getAnimatedValue();
            view.setAlpha(v);

            float scale = 0.96f + (0.04f * v);
            view.setScaleX(scale);
            view.setScaleY(scale);
        });

        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (!show) view.setVisibility(View.GONE);
                if (end != null) end.run();
            }
        });

        animator.start();
    }

    // =====================================================
    // ON CREATE
    // =====================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.launcher_container);

        // init click sound and install global click handler
        initClickSound();
        installGlobalClickSound(getWindow().getDecorView());

        loader = findViewById(R.id.loader);
        loaderTitle = findViewById(R.id.loaderTitle);

        initRetrofit();

        Config.initGamePath(this);

        getWindow().getDecorView().post(this::hideSystemUI);

        // If your overlay inputs are in this Activity layout (not in fragment),
        // we can bind them here. If they are in fragment, call setupNickImeFlow() there.
        bindNickOverlayViewsIfExists();

        checkPermissions();
    }

    private void bindNickOverlayViewsIfExists() {
        // These ids are in your provided launcher_main.xml.
        // They exist only if current contentView contains them.
        View v1 = findViewById(R.id.changeFirstNameBox);
        View v2 = findViewById(R.id.changeLastNameBox);
        View v3 = findViewById(R.id.changeNickNameButt);

        if (v1 instanceof EditText) changeFirstNameBox = (EditText) v1;
        if (v2 instanceof EditText) changeLastNameBox = (EditText) v2;
        if (v3 != null) changeNickNameButt = v3;

        if (changeFirstNameBox != null && changeLastNameBox != null) {
            setupNickImeFlow();
        }
    }

    // =====================================================
    // IME FLOW: Enter -> Next field, Enter -> Hide keyboard + Save
    // =====================================================

    private void setupNickImeFlow() {

        // Ensure correct IME actions (XML already set, but we enforce)
        changeFirstNameBox.setImeOptions(EditorInfo.IME_ACTION_NEXT | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        changeLastNameBox.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_FULLSCREEN);

        changeFirstNameBox.setOnEditorActionListener((TextView v, int actionId, KeyEvent event) -> {
            if (isEnter(actionId, event, true)) {
                // move focus to last name
                changeLastNameBox.requestFocus();
                changeLastNameBox.setSelection(changeLastNameBox.getText() != null ? changeLastNameBox.getText().length() : 0);
                showKeyboard(changeLastNameBox);
                return true;
            }
            return false;
        });

        changeLastNameBox.setOnEditorActionListener((TextView v, int actionId, KeyEvent event) -> {
            if (isEnter(actionId, event, false)) {
                // done: close keyboard + click save if visible/enabled
                hideKeyboard(changeLastNameBox);
                changeLastNameBox.clearFocus();
                if (changeNickNameButt != null
                        && changeNickNameButt.getVisibility() == View.VISIBLE
                        && changeNickNameButt.isEnabled()) {
                    changeNickNameButt.performClick();
                }
                return true;
            }
            return false;
        });
    }

    /**
     * For first field we treat NEXT as enter, for second field DONE as enter.
     */
    private static boolean isEnter(int actionId, KeyEvent event, boolean isFirstField) {
        if (isFirstField) {
            if (actionId == EditorInfo.IME_ACTION_NEXT) return true;
        } else {
            if (actionId == EditorInfo.IME_ACTION_DONE) return true;
        }

        // physical enter / some keyboards send ACTION_UNSPECIFIED
        if (event != null
                && event.getAction() == KeyEvent.ACTION_DOWN
                && event.getKeyCode() == KeyEvent.KEYCODE_ENTER) {
            return true;
        }
        return actionId == EditorInfo.IME_ACTION_UNSPECIFIED;
    }

    private static void showKeyboard(View v) {
        v.post(() -> {
            InputMethodManager imm = (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private static void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    // =====================================================
    // HIDE KEYBOARD ON ANY TAP OUTSIDE EDITTEXT
    // =====================================================

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            View focused = getCurrentFocus();
            if (focused instanceof EditText) {
                if (!isTouchInsideView(focused, ev)) {
                    hideKeyboard(focused);
                    focused.clearFocus();
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    private static boolean isTouchInsideView(View view, MotionEvent ev) {
        Rect r = new Rect();
        view.getGlobalVisibleRect(r);
        return r.contains((int) ev.getRawX(), (int) ev.getRawY());
    }

    // =====================================================
    // RETROFIT
    // =====================================================

    private void initRetrofit() {

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("http://vbd.fdv.dd/")
                .addConverterFactory(
                        GsonConverterFactory.create(
                                new GsonBuilder().setLenient().create()
                        )
                )
                .build();

        Interface api = retrofit.create(Interface.class);

        api.getServers().enqueue(new Callback<List<ServerInfoResponse>>() {
            @Override
            public void onResponse(Call<List<ServerInfoResponse>> call,
                                   Response<List<ServerInfoResponse>> response) {

                if (response.body() != null)
                    Lists.slist.addAll(response.body());
            }

            @Override
            public void onFailure(Call<List<ServerInfoResponse>> call, Throwable t) {
                t.printStackTrace();
            }
        });

        api.getNews().enqueue(new Callback<List<NewsInfoResponse>>() {
            @Override
            public void onResponse(Call<List<NewsInfoResponse>> call,
                                   Response<List<NewsInfoResponse>> response) {

                if (response.body() != null)
                    Lists.nlist.addAll(response.body());
            }

            @Override
            public void onFailure(Call<List<NewsInfoResponse>> call, Throwable t) {
                t.printStackTrace();
            }
        });
    }

    // =====================================================
    // PERMISSIONS
    // =====================================================

    private void checkPermissions() {

        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_DENIED
                || checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_DENIED
                || checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_DENIED) {

            requestPermissions(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.RECORD_AUDIO
            }, 1000);

        } else {
            startTimer();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 1000) {
            startLauncher();
        }
    }

    // =====================================================
    // LAUNCHER START (ANIMATED)
    // =====================================================

    private void startLauncher() {

        animateFade(loader, false, null);
        animateFade(loaderTitle, false, () ->
                replaceWithLauncherMainFragment(new MainFragment())
        );
    }

    public void replaceWithLauncherMainFragment(Fragment fragment) {

        Fragment current =
                getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);

        if (current != null &&
                current.getClass().equals(fragment.getClass())) {
            return;
        }

        if (getSupportFragmentManager().isStateSaved()) {
            return;
        }

        getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment)
                .commitNowAllowingStateLoss();

        View container = findViewById(R.id.fragmentContainer);
        animateFade(container, true, null);
    }

    // =====================================================
    // TIMER
    // =====================================================

    private void startTimer() {
        new Timer().schedule(new TimerTask() {
            @Override
            public void run() {
                runOnUiThread(() -> startLauncher());
            }
        }, 3300);
    }

    // =====================================================
    // FOCUS
    // =====================================================

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUI();
    }
}