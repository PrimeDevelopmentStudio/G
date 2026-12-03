package com.brevo.mobile.game.ui.showroom;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.brevo.mobile.game.R;
import com.brevo.mobile.launcher.util.PercentRecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CarShowroomDialog {

    private static final String TAG = "CarShowroomDialog";

    private final Activity activity;

    private ConstraintLayout root;
    private PercentRecyclerView carsRc;
    private GridLayout colorsPalette;

    private TextView tvCapacity;
    private TextView tvSpeed;
    private TextView tvTrunk;
    private TextView tvBalance;
    private TextView tvPrice;
    private TextView tvType;
    private TextView tvClass;

    private View buyButton;
    private View testDriveButton;
    private View exitButton;

    private TextView presetsJsonView;

    private final List<CarData> cars = new ArrayList<>();
    private final List<String> colors = new ArrayList<>();

    private CarsAdapter carsAdapter;

    private int selectedCarIndex = 0;
    private int selectedColorIndex = 0;
    private long balance = 300000;

    private boolean initialized = false;
    private boolean visible = false;

    public CarShowroomDialog(Activity activity) {
        this.activity = activity;
    }

    public void init() {
        if (initialized) return;

        View v = activity.findViewById(R.id.car_showroom_layout);
        if (!(v instanceof ConstraintLayout)) {
            Log.e(TAG, "car_showroom_layout not found");
            return;
        }

        root = (ConstraintLayout) v;
        root.setClickable(true);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);

        carsRc = root.findViewById(R.id.cars_rc);
        colorsPalette = root.findViewById(R.id.colors_palette);

        tvCapacity = root.findViewById(R.id.capacity);
        tvSpeed = root.findViewById(R.id.speed);
        tvTrunk = root.findViewById(R.id.trunk_capacity);
        tvBalance = root.findViewById(R.id.balance);
        tvPrice = root.findViewById(R.id.car_price);
        tvType = root.findViewById(R.id.car_showroom_type);
        tvClass = root.findViewById(R.id.car_showroom_class);

        buyButton = root.findViewById(R.id.buy_button);
        testDriveButton = root.findViewById(R.id.test_drive_button);
        exitButton = root.findViewById(R.id.exit_button);

        presetsJsonView = root.findViewById(R.id.car_showroom_presets_json);

        setupRecycler();
        setupButtons();
        parsePresetsFromLayout();
        bindPaletteClicks();

        if (!cars.isEmpty()) {
            selectCar(0, false);
        } else {
            fillFallbackData();
            selectCar(0, false);
        }

        hideImmediate();
        initialized = true;
    }

    private void setupRecycler() {
        if (carsRc == null) return;

        LinearLayoutManager lm = new LinearLayoutManager(activity, RecyclerView.HORIZONTAL, false);
        carsRc.setLayoutManager(lm);

        carsAdapter = new CarsAdapter();
        carsRc.setAdapter(carsAdapter);
    }

    private void setupButtons() {
        if (buyButton != null) {
            buyButton.setOnClickListener(v -> {
                CarData car = getSelectedCar();
                if (car == null) return;

                Log.d(TAG, "BUY clicked model=" + car.model + " color=" + getSelectedColor());
                sendBuyRpc(car.model, selectedColorIndex);
            });
        }

        if (testDriveButton != null) {
            testDriveButton.setOnClickListener(v -> {
                CarData car = getSelectedCar();
                if (car == null) return;

                Log.d(TAG, "TEST DRIVE clicked model=" + car.model + " color=" + getSelectedColor());
                sendTestDriveRpc(car.model, selectedColorIndex);
            });
        }

        if (exitButton != null) {
            exitButton.setOnClickListener(v -> {
                Log.d(TAG, "EXIT clicked");
                sendExitRpc();
            });
        }
    }

    private void parsePresetsFromLayout() {
        cars.clear();
        colors.clear();

        try {
            if (presetsJsonView == null) {
                Log.w(TAG, "presets json view is null");
                return;
            }

            String json = presetsJsonView.getText() != null ? presetsJsonView.getText().toString() : null;
            if (json == null || json.trim().isEmpty()) {
                Log.w(TAG, "presets json is empty");
                return;
            }

            JSONObject rootObj = new JSONObject(json);

            JSONArray colorsArray = rootObj.optJSONArray("colors");
            if (colorsArray != null) {
                for (int i = 0; i < colorsArray.length(); i++) {
                    colors.add(colorsArray.optString(i, "#FFFFFF"));
                }
            }

            JSONArray carsArray = rootObj.optJSONArray("cars");
            if (carsArray != null) {
                for (int i = 0; i < carsArray.length(); i++) {
                    JSONObject o = carsArray.optJSONObject(i);
                    if (o == null) continue;

                    CarData c = new CarData();
                    c.model = o.optInt("model", 400);
                    c.name = o.optString("name", "Vehicle");
                    c.price = o.optLong("price", 0);
                    c.speed = o.optInt("speed", 0);
                    c.fuel = o.optInt("fuel", 0);
                    c.trunk = o.optInt("trunk", 0);
                    cars.add(c);
                }
            }

            Log.d(TAG, "parsePresetsFromLayout cars=" + cars.size() + " colors=" + colors.size());
        } catch (Throwable t) {
            Log.e(TAG, "parsePresetsFromLayout error", t);
        }

        if (colors.isEmpty()) {
            fillDefaultColors();
        }

        if (cars.isEmpty()) {
            fillFallbackData();
        }

        if (carsAdapter != null) {
            carsAdapter.notifyDataSetChanged();
        }
    }

    private void fillDefaultColors() {
        colors.clear();
        colors.add("#FFFFFF");
        colors.add("#101010");
        colors.add("#BFC3C7");
        colors.add("#5D5D5D");
        colors.add("#C62828");
        colors.add("#8E0000");
        colors.add("#1565C0");
        colors.add("#0D47A1");
        colors.add("#2E7D32");
        colors.add("#1B5E20");
        colors.add("#F9A825");
        colors.add("#FF8F00");
        colors.add("#6D4C41");
        colors.add("#212121");
        colors.add("#D7CCC8");
        colors.add("#7B1FA2");
    }

    private void fillFallbackData() {
        if (!cars.isEmpty()) return;

        fillDefaultColors();

        cars.clear();
        cars.add(new CarData(411, "Infernus", 300000, 320, 100, 8));
        cars.add(new CarData(451, "Turismo", 280000, 310, 95, 6));
        cars.add(new CarData(415, "Cheetah", 260000, 305, 90, 6));
        cars.add(new CarData(541, "Bullet", 350000, 330, 105, 6));
        cars.add(new CarData(429, "Banshee", 240000, 300, 85, 5));

        if (carsAdapter != null) {
            carsAdapter.notifyDataSetChanged();
        }
    }

    private void bindPaletteClicks() {
        if (colorsPalette == null) return;

        final int childCount = Math.min(colorsPalette.getChildCount(), colors.size());
        for (int i = 0; i < childCount; i++) {
            final int index = i;
            View child = colorsPalette.getChildAt(i);
            if (child == null) continue;

            child.setOnClickListener(v -> {
                selectedColorIndex = index;
                updatePaletteSelection();

                CarData car = getSelectedCar();
                if (car != null) {
                    sendColorSelectRpc(car.model, selectedColorIndex);
                }
            });
        }

        updatePaletteSelection();
    }

    private void updatePaletteSelection() {
        if (colorsPalette == null) return;

        final int childCount = colorsPalette.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = colorsPalette.getChildAt(i);
            if (child == null) continue;

            child.setVisibility(i < colors.size() ? View.VISIBLE : View.GONE);
            if (i >= colors.size()) {
                continue;
            }

            final boolean selected = i == selectedColorIndex;
            child.setScaleX(selected ? 1.10f : 1.0f);
            child.setScaleY(selected ? 1.10f : 1.0f);
            child.setAlpha(selected ? 1.0f : 0.92f);
            applyPaletteDrawable(child, i, selected);
        }
    }

    private void applyPaletteDrawable(View child, int index, boolean selected) {
        try {
            int fillColor = Color.parseColor(getColorByIndex(index));
            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.RECTANGLE);
            drawable.setCornerRadius(dp(7));
            drawable.setColor(fillColor);
            drawable.setStroke(selected ? dp(2) : dp(1), selected ? Color.WHITE : 0x3AFFFFFF);
            child.setBackground(drawable);
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                child.setElevation(selected ? dp(3) : 0f);
            }
        } catch (Throwable ignored) {
        }
    }

    private void selectCar(int index, boolean notifyRpc) {
        if (cars.isEmpty()) return;
        if (index < 0 || index >= cars.size()) return;

        selectedCarIndex = index;

        if (carsAdapter != null) {
            carsAdapter.notifyDataSetChanged();
        }

        updateSelectedCarInfo();

        CarData car = getSelectedCar();
        if (car != null && notifyRpc) {
            sendVehicleSelectRpc(car.model);
        }
    }

    private void updateSelectedCarInfo() {
        CarData car = getSelectedCar();
        if (car == null) return;

        if (tvCapacity != null) tvCapacity.setText(car.fuel + "Text");
        if (tvSpeed != null) tvSpeed.setText(car.speed + " km/h");
        if (tvTrunk != null) tvTrunk.setText(car.trunk + "Text");
        if (tvPrice != null) tvPrice.setText(formatMoney(car.price));
        if (tvBalance != null) tvBalance.setText(formatMoney(balance));
        if (tvType != null) tvType.setText(isBike(car.model) ? "MOTOSALON" : "AVTOSALON");
        if (tvClass != null) tvClass.setText("Text" + resolveCarClass(car));
    }

    private String resolveCarClass(CarData car) {
        if (isBike(car.model)) return "Text";
        if (car.price >= 300000) return "Text";
        if (car.price >= 220000) return "Text";
        return "Text";
    }

    private boolean isBike(int model) {
        return model == 522 || model == 521 || model == 461 || model == 463 || model == 581 || model == 468;
    }

    private CarData getSelectedCar() {
        if (selectedCarIndex < 0 || selectedCarIndex >= cars.size()) return null;
        return cars.get(selectedCarIndex);
    }

    private String getSelectedColor() {
        return getColorByIndex(selectedColorIndex);
    }

    private String getColorByIndex(int index) {
        if (index < 0 || index >= colors.size()) return "#FFFFFF";
        return colors.get(index);
    }

    private String formatMoney(long value) {
        DecimalFormat df = new DecimalFormat("###,###,###");
        String s = df.format(value).replace(',', '.');
        return "₽" + s;
    }

    private void ensureRootReadyForShow() {
        if (root == null) return;

        ViewParent parent = root.getParent();
        if (parent instanceof View) {
            View p = (View) parent;
            if (p.getVisibility() != View.VISIBLE) {
                p.setVisibility(View.VISIBLE);
            }
            p.bringToFront();
            p.invalidate();
        }

        root.animate().cancel();
        root.clearAnimation();
        root.setVisibility(View.VISIBLE);
        root.setAlpha(1f);
        root.setClickable(true);
        root.setEnabled(true);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.bringToFront();
        root.requestLayout();
        root.invalidate();
        root.requestFocus();
    }

    public void show() {
        init();
        if (root == null) return;

        visible = true;
        ensureRootReadyForShow();

        root.setAlpha(0f);
        root.animate()
                .alpha(1f)
                .setDuration(180)
                .withEndAction(() -> {
                    if (root != null) {
                        root.setVisibility(View.VISIBLE);
                        root.setAlpha(1f);
                        root.bringToFront();
                    }
                })
                .start();
    }

    public void hide() {
        if (root == null) return;

        root.animate().cancel();
        root.clearAnimation();

        visible = false;
        root.setClickable(false);
        root.setEnabled(false);

        root.animate()
                .alpha(0f)
                .setDuration(150)
                .withEndAction(() -> {
                    if (!visible && root != null) {
                        root.setVisibility(View.GONE);
                        root.setAlpha(0f);
                        root.setClickable(false);
                        root.setEnabled(false);
                    }
                })
                .start();
    }

    public void hideImmediate() {
        if (root == null) return;

        root.animate().cancel();
        root.clearAnimation();

        visible = false;
        root.setClickable(false);
        root.setEnabled(false);
        root.setAlpha(0f);
        root.setVisibility(View.GONE);
    }

    public boolean isVisible() {
        return visible;
    }

    public void closeFromBack() {
        sendExitRpc();
        hideImmediate();
    }

    public void rpcShow() {
        activity.runOnUiThread(this::show);
    }

    public void rpcHide() {
        activity.runOnUiThread(this::hideImmediate);
    }

    public void rpcSetBalance(long money) {
        balance = money;
        activity.runOnUiThread(() -> {
            if (tvBalance != null) {
                tvBalance.setText(formatMoney(balance));
            }
        });
    }

    public void rpcSelectVehicleByModel(int modelId) {
        activity.runOnUiThread(() -> {
            for (int i = 0; i < cars.size(); i++) {
                if (cars.get(i).model == modelId) {
                    selectCar(i, false);
                    if (carsRc != null) carsRc.smoothScrollToPosition(i);
                    return;
                }
            }
        });
    }

    public void rpcSelectColor(int colorIndex) {
        final int safeColorIndex = Math.max(0, colorIndex);
        activity.runOnUiThread(() -> {
            int paletteMax = colorsPalette != null ? Math.max(0, colorsPalette.getChildCount() - 1) : safeColorIndex;
            int colorsMax = Math.max(0, colors.size() - 1);
            selectedColorIndex = Math.min(safeColorIndex, Math.min(paletteMax, colorsMax));
            updatePaletteSelection();
        });
    }

    public void rpcSetTypeText(String type, String clazz) {
        activity.runOnUiThread(() -> {
            if (tvType != null) tvType.setText(type);
            if (tvClass != null) tvClass.setText(clazz);
        });
    }

    private void sendVehicleSelectRpc(int modelId) {
        try {
            nativeOnVehicleSelected(modelId);
        } catch (UnsatisfiedLinkError e) {
            Log.w(TAG, "nativeOnVehicleSelected not linked");
        }
    }

    private void sendColorSelectRpc(int modelId, int colorIndex) {
        try {
            nativeOnColorSelected(modelId, colorIndex);
        } catch (UnsatisfiedLinkError e) {
            Log.w(TAG, "nativeOnColorSelected not linked");
        }
    }

    private void sendBuyRpc(int modelId, int colorIndex) {
        try {
            nativeOnBuy(modelId, colorIndex);
        } catch (UnsatisfiedLinkError e) {
            Log.w(TAG, "nativeOnBuy not linked");
        }
    }

    private void sendTestDriveRpc(int modelId, int colorIndex) {
        try {
            nativeOnTestDrive(modelId, colorIndex);
        } catch (UnsatisfiedLinkError e) {
            Log.w(TAG, "nativeOnTestDrive not linked");
        }
    }

    private void sendExitRpc() {
        try {
            nativeOnExit();
        } catch (UnsatisfiedLinkError e) {
            Log.w(TAG, "nativeOnExit not linked");
        }
    }

    private static native void nativeOnVehicleSelected(int modelId);
    private static native void nativeOnColorSelected(int modelId, int colorIndex);
    private static native void nativeOnBuy(int modelId, int colorIndex);
    private static native void nativeOnTestDrive(int modelId, int colorIndex);
    private static native void nativeOnExit();

    private static class CarData {
        int model;
        String name;
        long price;
        int speed;
        int fuel;
        int trunk;

        CarData() {
        }

        CarData(int model, String name, long price, int speed, int fuel, int trunk) {
            this.model = model;
            this.name = name;
            this.price = price;
            this.speed = speed;
            this.fuel = fuel;
            this.trunk = trunk;
        }
    }

    private class CarsAdapter extends RecyclerView.Adapter<CarsAdapter.CarVH> {

        @NonNull
        @Override
        public CarVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ConstraintLayout item = new ConstraintLayout(parent.getContext());
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            item.setLayoutParams(lp);
            item.setBackgroundResource(R.drawable.car_showroom_light_bg);
            item.setPadding(dp(4), dp(4), dp(4), dp(4));

            TextView title = new TextView(parent.getContext());
            title.setId(View.generateViewId());
            title.setTextColor(Color.WHITE);
            title.setTextSize(13f);
            title.setAllCaps(true);
            title.setMaxLines(1);
            title.setTypeface(Typeface.DEFAULT_BOLD);

            TextView model = new TextView(parent.getContext());
            model.setId(View.generateViewId());
            model.setTextColor(0x99FFFFFF);
            model.setTextSize(10f);
            model.setMaxLines(1);

            TextView price = new TextView(parent.getContext());
            price.setId(View.generateViewId());
            price.setTextColor(0xFFFFFFFF);
            price.setTextSize(11f);
            price.setTypeface(Typeface.DEFAULT_BOLD);

            ConstraintLayout.LayoutParams p1 = new ConstraintLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            p1.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
            p1.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            p1.setMargins(dp(8), dp(7), dp(8), 0);
            item.addView(title, p1);

            ConstraintLayout.LayoutParams p2 = new ConstraintLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            p2.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
            p2.topToBottom = title.getId();
            p2.setMargins(dp(8), dp(2), dp(8), 0);
            item.addView(model, p2);

            ConstraintLayout.LayoutParams p3 = new ConstraintLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            p3.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
            p3.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
            p3.setMargins(dp(8), 0, dp(8), dp(7));
            item.addView(price, p3);

            return new CarVH(item, title, model, price);
        }

        @Override
        public void onBindViewHolder(@NonNull CarVH holder, int position) {
            CarData car = cars.get(position);

            holder.title.setText(car.name.toUpperCase(Locale.ROOT));
            holder.model.setText("ID: " + car.model);
            holder.price.setText(formatMoney(car.price));

            boolean selected = position == selectedCarIndex;
            holder.itemView.setAlpha(selected ? 1.0f : 0.78f);
            holder.itemView.setScaleX(selected ? 1.02f : 1.0f);
            holder.itemView.setScaleY(selected ? 1.02f : 1.0f);

            holder.itemView.setOnClickListener(v -> selectCar(position, true));
        }

        @Override
        public int getItemCount() {
            return cars.size();
        }

        class CarVH extends RecyclerView.ViewHolder {
            TextView title;
            TextView model;
            TextView price;

            CarVH(@NonNull View itemView, TextView title, TextView model, TextView price) {
                super(itemView);
                this.title = title;
                this.model = model;
                this.price = price;
            }
        }
    }

    private int dp(int v) {
        float density = activity.getResources().getDisplayMetrics().density;
        return (int) (v * density);
    }
}