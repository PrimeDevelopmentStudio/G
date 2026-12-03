package com.brevo.mobile.game.ui.spawn;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.utils.widget.ImageFilterView;
import androidx.recyclerview.widget.RecyclerView;

import com.brevo.mobile.game.R;

import java.util.ArrayList;
import java.util.List;

public class SpawnAdapter extends RecyclerView.Adapter<SpawnAdapter.SpawnViewHolder> {

    private final List<SpawnData> spawnList = new ArrayList<>();
    private final OnSpawnClickListener listener;
    private int selectedSpawnId = -1;

    public interface OnSpawnClickListener {
        void onSpawnClick(SpawnData spawnData);
    }

    public SpawnAdapter(List<SpawnData> spawnList, OnSpawnClickListener listener) {
        if (spawnList != null) {
            this.spawnList.addAll(spawnList);
        }
        this.listener = listener;
    }

    public void replaceData(List<SpawnData> newSpawnList) {
        spawnList.clear();
        if (newSpawnList != null) {
            spawnList.addAll(newSpawnList);
        }
        notifyDataSetChanged();
    }

    public void setSelectedSpawnId(int selectedSpawnId) {
        this.selectedSpawnId = selectedSpawnId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SpawnViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.spawn_selection_item, parent, false);

        int parentWidth = parent.getResources().getDisplayMetrics().widthPixels;
        int itemWidth = Math.max((int) (parentWidth * 0.198f), 1);

        float density = parent.getResources().getDisplayMetrics().density;
        int sideSpacingDp = 9;
        int sideSpacingPx = (int) (sideSpacingDp * density);

        RecyclerView.LayoutParams params =
                new RecyclerView.LayoutParams(itemWidth, ViewGroup.LayoutParams.MATCH_PARENT);

        params.leftMargin = sideSpacingPx;
        params.rightMargin = sideSpacingPx;

        view.setLayoutParams(params);
        return new SpawnViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SpawnViewHolder holder, int position) {
        SpawnData spawn = spawnList.get(position);
        boolean isSelected = spawn.getSpawnId() == selectedSpawnId;
        boolean isAvailable = spawn.isAvailable();

        holder.spawnButton.setText(spawn.getTitle());
        holder.spawnDescription.setText(spawn.getDescription());
        holder.background.setImageResource(spawn.getBackgroundResId());

        holder.background.setSaturation(isSelected ? 1.0f : (isAvailable ? 0.16f : 0.0f));
        holder.itemView.setAlpha(isSelected ? 1.0f : (isAvailable ? 0.82f : 0.62f));
        holder.spawnDescription.setAlpha(isSelected ? 1.0f : 0.86f);

        holder.overlay.setAlpha(isSelected ? 0.05f : (isAvailable ? 0.38f : 0.54f));
        holder.overlay.setBackground(createOverlayDrawable(isSelected, isAvailable));

        holder.spawnStatus.setText(resolveStatusText(isSelected, isAvailable));
        holder.spawnStatus.setBackground(createStatusDrawable(isSelected, isAvailable));

        holder.spawnButton.setTextColor(Color.parseColor(isSelected ? "#202020" : (isAvailable ? "#803A3A3A" : "#80A8A8A8")));
        holder.spawnButton.setBackgroundResource(isSelected
                ? R.drawable.spawn_selection_active_button_bg
                : R.drawable.spawn_selection_inactive_button_bg);

        holder.itemView.setScaleX(isSelected ? 1.0f : 0.965f);
        holder.itemView.setScaleY(isSelected ? 1.0f : 0.965f);
        holder.itemView.setTranslationY(isSelected ? 0.0f : 8.0f);

        holder.itemView.animate().cancel();
        holder.itemView.animate()
                .scaleX(isSelected ? 1.0f : 0.965f)
                .scaleY(isSelected ? 1.0f : 0.965f)
                .translationY(isSelected ? 0.0f : 8.0f)
                .alpha(isSelected ? 1.0f : (isAvailable ? 0.82f : 0.62f))
                .setDuration(180L)
                .start();

        View.OnClickListener clickListener = v -> {
            if (listener != null) {
                listener.onSpawnClick(spawn);
            }
        };

        View.OnTouchListener touchListener = (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(70L).start();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                float target = isSelected ? 1.0f : 0.965f;
                v.animate().scaleX(target).scaleY(target).setDuration(110L).start();
            }
            return false;
        };

        holder.itemView.setOnClickListener(clickListener);
        holder.spawnButton.setOnClickListener(clickListener);
        holder.spawnDescription.setOnClickListener(clickListener);

        holder.itemView.setOnTouchListener(touchListener);
        holder.spawnButton.setOnTouchListener(touchListener);
    }

    @Override
    public int getItemCount() {
        return spawnList.size();
    }

    private String resolveStatusText(boolean isSelected, boolean isAvailable) {
        if (isSelected) {
            return isAvailable ? "VYBRANO" : "VYBRANO • NEDOSTUPNO";
        }
        return isAvailable ? "DOSTUPNO" : "NEDOSTUPNO";
    }

    private GradientDrawable createOverlayDrawable(boolean isSelected, boolean isAvailable) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                isSelected
                        ? new int[]{0x14000000, 0x26000000}
                        : (isAvailable
                        ? new int[]{0x55000000, 0x7A000000}
                        : new int[]{0x77000000, 0x99000000})
        );
        drawable.setCornerRadius(0f);
        return drawable;
    }

    private GradientDrawable createStatusDrawable(boolean isSelected, boolean isAvailable) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setCornerRadius(12f);
        if (isSelected) {
            drawable.setColor(Color.parseColor(isAvailable ? "#4A8FCE" : "#9C5E5E"));
        } else {
            drawable.setColor(Color.parseColor(isAvailable ? "#56606A" : "#7A4A4A"));
        }
        return drawable;
    }

    static class SpawnViewHolder extends RecyclerView.ViewHolder {
        final ImageFilterView background;
        final View overlay;
        final TextView spawnButton;
        final TextView spawnDescription;
        final TextView spawnStatus;

        SpawnViewHolder(@NonNull View itemView) {
            super(itemView);
            background = itemView.findViewById(R.id.background);
            overlay = itemView.findViewById(R.id.background_overlay);
            spawnButton = itemView.findViewById(R.id.spawn_button);
            spawnDescription = itemView.findViewById(R.id.spawn_description);
            spawnStatus = itemView.findViewById(R.id.spawn_status);
        }
    }
}
