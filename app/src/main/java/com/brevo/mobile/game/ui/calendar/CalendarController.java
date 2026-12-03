package com.brevo.mobile.game.ui.calendar;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.brevo.mobile.game.R;

public class CalendarController {

    public interface Listener {
        void onClose();
        void onTake();
    }
// Source comment
    private static class DayItem {
        ConstraintLayout container;
        ImageView goldFrame;
        TextView statusText;
        TextView titleDay; // "Text", "Text" Text Text.Text.
    }

    private final Activity activity;
    private Listener listener;

    private ConstraintLayout root;
    private TextView tvHours;
    private View btnClose;
// Source comment
    private final DayItem[] days = new DayItem[7];

    private int currentDayFromServer;
    private boolean canTake;

    public CalendarController(@NonNull Activity activity) {
        this.activity = activity;
    }

    public void setListener(Listener l) {
        this.listener = l;
    }
    public void init() {
        root = activity.findViewById(R.id.calendar_awards);
        if (root == null) return;

        tvHours = root.findViewById(R.id.left_time);
// Source comment
        btnClose = root.findViewById(R.id.exit_button);

        initDay(0, R.id.first_day_container, R.id.first_day_gold_frame, R.id.first_day_status, R.id.first_day_title);
        initDay(1, R.id.second_day_container, R.id.second_day_gold_frame, R.id.second_day_status, R.id.second_day_title);
        initDay(2, R.id.third_day_container, R.id.third_day_gold_frame, R.id.third_day_status, R.id.third_day_title);
        initDay(3, R.id.fourth_day_container, R.id.fourth_day_gold_frame, R.id.fourth_day_status, R.id.fourth_day_title);
        initDay(4, R.id.fifth_day_container, R.id.fifth_day_gold_frame, R.id.fifth_day_status, R.id.fifth_day_title);
        initDay(5, R.id.sixth_day_container, R.id.sixth_day_gold_frame, R.id.sixth_day_status, R.id.sixth_day_title);
        initDay(6, R.id.seventh_day_container, R.id.seventh_day_gold_frame, R.id.seventh_day_status, R.id.seventh_day_title);

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                if (listener != null) listener.onClose();
            });
        }
    }

    private void initDay(int index, int contId, int frameId, int statId, int titleId) {
        days[index] = new DayItem();
        days[index].container = root.findViewById(contId);
        days[index].goldFrame = root.findViewById(frameId);
        days[index].statusText = root.findViewById(statId);
        days[index].titleDay = root.findViewById(titleId);

        if (days[index].container != null) {
            days[index].container.setOnClickListener(v -> {
                if (currentDayFromServer == (index + 1) && canTake) {
                    if (listener != null) listener.onTake();
                }
            });
        }
    }
    public void show() {
        if (root != null) {
            root.setVisibility(View.VISIBLE);
            root.bringToFront();
        }
    }

    public void hide() {
        if (root != null) {
            root.setVisibility(View.GONE);
        }
    }

    public void update(int hours, int day, boolean canTake) {
        this.currentDayFromServer = day;
        this.canTake = canTake;

        if (tvHours != null) {
// Source comment
            int daysLeft = 7 - day;
            int totalHours = (daysLeft * 24) + (canTake ? 0 : hours);

            int d = totalHours / 24;
            int h = totalHours % 24;

            tvHours.setText(String.format("Text", d, h));
        }
        render();
    }
    private void render() {
        for (int i = 0; i < 7; i++) {
            DayItem item = days[i];
            if (item == null || item.container == null) continue;

            int dayNumber = i + 1;
// Source comment
            if (dayNumber == currentDayFromServer) {
// Source comment
                if (canTake) {
// Source comment
                    if (item.goldFrame != null) item.goldFrame.setVisibility(View.VISIBLE);
                    if (item.statusText != null) item.statusText.setVisibility(View.VISIBLE);
                    item.container.setAlpha(1.0f);
                } else {
// Source comment
                    if (item.goldFrame != null) item.goldFrame.setVisibility(View.GONE);
                    if (item.statusText != null) item.statusText.setVisibility(View.GONE);
                    item.container.setAlpha(1.0f);
                }
            } else {
// Source comment
                if (item.goldFrame != null) item.goldFrame.setVisibility(View.GONE);
                if (item.statusText != null) item.statusText.setVisibility(View.GONE);
// Source comment
                if (dayNumber < currentDayFromServer) {
                    item.container.setAlpha(0.5f);
                } else {
                    item.container.setAlpha(1.0f);
                }
            }
        }
    }
}