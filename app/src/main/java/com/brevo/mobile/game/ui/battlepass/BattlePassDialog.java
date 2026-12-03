package com.brevo.mobile.game.ui.battlepass;

import android.app.Activity;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.brevo.mobile.game.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class BattlePassDialog {
    private static final Map<Activity, BattlePassDialog> INSTANCES = new HashMap<>();

    public static BattlePassDialog from(Activity activity) {
        BattlePassDialog dialog = INSTANCES.get(activity);
        if (dialog == null) {
            dialog = new BattlePassDialog(activity);
            INSTANCES.put(activity, dialog);
        }
        return dialog;
    }

    private final Activity activity;
    private final LayoutInflater inflater;
    private View root;
    private View mainPage;
    private View tasksPage;
    private View buyPage;

    private RecyclerView mainRecycler;
    private RecyclerView tasksRecycler;
    private RecyclerView buyRecycler;

    private RewardAdapter rewardAdapter;
    private TaskAdapter taskAdapter;
    private SmallRewardAdapter smallRewardAdapter;

    private JSONObject state = new JSONObject();

    private BattlePassDialog(Activity activity) {
        this.activity = activity;
        this.inflater = LayoutInflater.from(activity);
    }

    public void show(String json) {
        ensureRoot();
        update(json);
        root.setVisibility(View.VISIBLE);
        root.bringToFront();
    }

    public void hide() {
        if (root != null) {
            root.setVisibility(View.GONE);
        }
    }

    public void update(String json) {
        ensureRoot();
        try {
            state = TextUtils.isEmpty(json) ? new JSONObject() : new JSONObject(json);
        } catch (Throwable e) {
            state = new JSONObject();
        }
        bindState();
    }

    private void ensureRoot() {
        if (root != null) return;

        ViewGroup uiRoot = activity.findViewById(R.id.ui_layout);
        if (uiRoot == null) {
            uiRoot = activity.findViewById(android.R.id.content);
        }

        root = new android.widget.FrameLayout(activity);
        root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setVisibility(View.GONE);
        root.setClickable(true);

        mainPage = inflater.inflate(R.layout.battlepass_page_main, (ViewGroup) root, false);
        tasksPage = inflater.inflate(R.layout.battlepass_page_tasks, (ViewGroup) root, false);
        buyPage = inflater.inflate(R.layout.battlepass_page_buy, (ViewGroup) root, false);

        ((ViewGroup) root).addView(mainPage);
        ((ViewGroup) root).addView(tasksPage);
        ((ViewGroup) root).addView(buyPage);

        uiRoot.addView(root);

        setupMainPage();
        setupTasksPage();
        setupBuyPage();
    }

    private void setupMainPage() {
        mainRecycler = mainPage.findViewById(R.id.recycler);
        if (mainRecycler != null) {
            mainRecycler.setLayoutManager(new LinearLayoutManager(activity, RecyclerView.HORIZONTAL, false));
            rewardAdapter = new RewardAdapter();
            mainRecycler.setAdapter(rewardAdapter);
        }

        bindClick(mainPage, R.id.exitButton, () -> { hide(); BattlePassBridge.nativeSendBattlePassHide(); });
        bindClick(mainPage, R.id.taskPageButton, BattlePassBridge::nativeSendBattlePassOpenTasks);
        bindClick(mainPage, R.id.buyPremButton, BattlePassBridge::nativeSendBattlePassOpenBuy);
        bindClick(mainPage, R.id.infoWinBuyPremButton, BattlePassBridge::nativeSendBattlePassOpenBuy);
        bindClick(mainPage, R.id.buyExpButton, BattlePassBridge::nativeSendBattlePassBuyLevel);
        bindClick(mainPage, R.id.collectAllButton, this::claimAllAvailable);
    }

    private void setupTasksPage() {
        tasksRecycler = tasksPage.findViewById(R.id.recycler);
        if (tasksRecycler != null) {
            tasksRecycler.setLayoutManager(new LinearLayoutManager(activity));
            taskAdapter = new TaskAdapter();
            tasksRecycler.setAdapter(taskAdapter);
        }
        bindClick(tasksPage, R.id.backButton, BattlePassBridge::nativeSendBattlePassOpenMain);
        bindClick(tasksPage, R.id.mainPageButton, BattlePassBridge::nativeSendBattlePassOpenMain);
    }

    private void setupBuyPage() {
        buyRecycler = buyPage.findViewById(R.id.recycler);
        if (buyRecycler != null) {
            buyRecycler.setLayoutManager(new LinearLayoutManager(activity, RecyclerView.HORIZONTAL, false));
            smallRewardAdapter = new SmallRewardAdapter();
            buyRecycler.setAdapter(smallRewardAdapter);
        }
        bindClick(buyPage, R.id.exitButton, BattlePassBridge::nativeSendBattlePassOpenMain);
        bindClick(buyPage, R.id.buyPremButton, BattlePassBridge::nativeSendBattlePassBuyPremium);
        bindClick(buyPage, R.id.buyDeluxeButton, BattlePassBridge::nativeSendBattlePassBuyPremium);
    }

    private void bindState() {
        String screen = state.optString("screen", "main");
        setPage(screen);
        bindMainState();
        bindTasksState();
        bindBuyState();
    }

    private void setPage(String screen) {
        if (mainPage == null || tasksPage == null || buyPage == null) return;
        mainPage.setVisibility("main".equals(screen) ? View.VISIBLE : View.GONE);
        tasksPage.setVisibility("tasks".equals(screen) ? View.VISIBLE : View.GONE);
        buyPage.setVisibility("buy".equals(screen) ? View.VISIBLE : View.GONE);
    }

    private void bindMainState() {
        setText(mainPage, R.id.endDate, state.optString("end_date", "—"));
        setText(mainPage, R.id.lvlText, "UROVEN " + state.optInt("level", 1));
        setText(mainPage, R.id.expText, state.optInt("exp", 0) + "/" + Math.max(1, state.optInt("exp_max", 100)));
        setText(mainPage, R.id.bonusExpCount, String.valueOf(state.optInt("bonus_exp", 0)));
        setText(mainPage, R.id.timeToBonus, state.optString("bonus_cooldown", "00:00:00"));
        setText(mainPage, R.id.collectButtonCountText, String.valueOf(state.optInt("collect_all_count", 0)));
        TextView buyBtnText = mainPage.findViewById(R.id.buyPremButtonText);
        if (buyBtnText != null) {
            buyBtnText.setText(state.optInt("premium_owned", 0) != 0 ? "PREMIUM AKTIVEN" : "KUPIT PREMIUM");
        }

        List<RewardItem> rewards = parseRewards(state.optJSONArray("rewards"));
        if (rewardAdapter != null) rewardAdapter.setItems(rewards);
    }

    private void bindTasksState() {
        setText(tasksPage, R.id.lvlText, "LVL " + state.optInt("level", 1));
        setText(tasksPage, R.id.expText, state.optInt("exp", 0) + "/" + Math.max(1, state.optInt("exp_max", 100)));
        setText(tasksPage, R.id.premTypeTimeRemaining, state.optString("premium_time", state.optInt("premium_owned", 0) != 0 ? "AKTIVEN" : "NE AKTIVEN"));
        setText(tasksPage, R.id.normalTypeTimeRemaining, state.optString("normal_time", state.optString("end_date", "—")));
        if (taskAdapter != null) taskAdapter.setItems(parseTasks(state.optJSONArray("tasks")));
    }

    private void bindBuyState() {
        JSONObject buy = state.optJSONObject("buy");
        if (buy == null) buy = new JSONObject();
        setText(buyPage, R.id.buyPremButtonText, buy.optString("premium_price_text", "399 RC"));
        setText(buyPage, R.id.buyDeluxeButtonText, buy.optString("deluxe_price_text", "699 RC"));

        String[] premiumIds = {"item1Text", "item2Text", "item3Text", "item4Text"};
        int[] premiumViewIds = {R.id.item1Text, R.id.item2Text, R.id.item3Text, R.id.item4Text};
        JSONArray premium = buy.optJSONArray("premium_items");
        for (int i = 0; i < premiumViewIds.length; i++) {
            setText(buyPage, premiumViewIds[i], premium != null && i < premium.length() ? premium.optString(i) : "—");
        }

        int[] deluxeViewIds = {R.id.item10Text, R.id.item11Text, R.id.item12Text, R.id.item13Text, R.id.item14Text};
        JSONArray deluxe = buy.optJSONArray("deluxe_items");
        for (int i = 0; i < deluxeViewIds.length; i++) {
            setText(buyPage, deluxeViewIds[i], deluxe != null && i < deluxe.length() ? deluxe.optString(i) : "—");
        }

        if (smallRewardAdapter != null) {
            smallRewardAdapter.setItems(parseStrings(buy.optJSONArray("extra_rewards")));
        }
    }

    private void claimAllAvailable() {
        for (RewardItem item : parseRewards(state.optJSONArray("rewards"))) {
            if (item.freeState == 1) {
                BattlePassBridge.nativeSendBattlePassClaimReward(item.level, 0);
            }
            if (item.premiumState == 1) {
                BattlePassBridge.nativeSendBattlePassClaimReward(item.level, 1);
            }
        }
    }

    private static void bindClick(View parent, int id, Runnable action) {
        View v = parent.findViewById(id);
        if (v != null) v.setOnClickListener(view -> action.run());
    }

    private static void setText(View parent, int id, String value) {
        TextView tv = parent.findViewById(id);
        if (tv != null) tv.setText(value == null ? "" : value);
    }

    private static List<String> parseStrings(JSONArray array) {
        List<String> out = new ArrayList<>();
        if (array == null) return out;
        for (int i = 0; i < array.length(); i++) out.add(array.optString(i));
        return out;
    }

    private static List<RewardItem> parseRewards(JSONArray array) {
        List<RewardItem> out = new ArrayList<>();
        if (array == null) return out;
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.optJSONObject(i);
            if (obj == null) continue;
            RewardItem item = new RewardItem();
            item.level = obj.optInt("level", i + 1);
            item.freeTitle = obj.optString("free_title", "FREE");
            item.premiumTitle = obj.optString("premium_title", "PREMIUM");
            item.freeState = obj.optInt("free_state", 0);
            item.premiumState = obj.optInt("premium_state", 0);
            out.add(item);
        }
        return out;
    }

    private static List<TaskItem> parseTasks(JSONArray array) {
        List<TaskItem> out = new ArrayList<>();
        if (array == null) return out;
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.optJSONObject(i);
            if (obj == null) continue;
            TaskItem item = new TaskItem();
            item.caption = obj.optString("caption", "Text");
            item.description = obj.optString("description", "Text");
            item.progress = obj.optInt("progress", 0);
            item.goal = Math.max(1, obj.optInt("goal", 1));
            item.exp = obj.optInt("exp", 0);
            item.money = obj.optInt("money", 0);
            item.opened = obj.optInt("opened", 0) != 0;
            item.available = obj.optInt("available", 1) != 0;
            item.stateText = obj.optString("state_text", item.available ? "AKTIVNO" : "ZABLOKIROVANO");
            out.add(item);
        }
        return out;
    }

    private static final class RewardItem {
        int level;
        String freeTitle;
        String premiumTitle;
        int freeState;
        int premiumState;
    }

    private static final class TaskItem {
        String caption;
        String description;
        int progress;
        int goal;
        int exp;
        int money;
        boolean opened;
        boolean available;
        String stateText;
    }

    private final class RewardAdapter extends RecyclerView.Adapter<RewardAdapter.Holder> {
        private final List<RewardItem> items = new ArrayList<>();

        void setItems(List<RewardItem> data) { items.clear(); items.addAll(data); notifyDataSetChanged(); }

        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(inflater.inflate(R.layout.battlepass_item, parent, false));
        }

        @Override public void onBindViewHolder(@NonNull Holder h, int position) {
            RewardItem item = items.get(position);
            h.levelText.setText(String.valueOf(item.level));
            h.freeCaption.setText(item.freeTitle);
            h.premCaption.setText(item.premiumTitle);
            bindRewardButton(h.freeGiveText, h.freeGiveButt, item.level, 0, item.freeState);
            bindRewardButton(h.premGiveText, h.premGiveButt, item.level, 1, item.premiumState);
            h.premLockIcon.setVisibility(item.premiumState == 0 ? View.VISIBLE : View.GONE);
        }

        private void bindRewardButton(TextView text, View button, int level, int premium, int state) {
            if (text == null || button == null) return;
            if (state == 2) {
                text.setText("POLUChENO");
                button.setAlpha(0.55f);
                button.setOnClickListener(null);
            } else if (state == 1) {
                text.setText("ZABRAT");
                button.setAlpha(1f);
                button.setOnClickListener(v -> BattlePassBridge.nativeSendBattlePassClaimReward(level, premium));
            } else {
                text.setText("ZAKRYTO");
                button.setAlpha(0.45f);
                button.setOnClickListener(null);
            }
        }

        @Override public int getItemCount() { return items.size(); }

        final class Holder extends RecyclerView.ViewHolder {
            final TextView freeCaption;
            final TextView freeGiveText;
            final View freeGiveButt;
            final TextView premCaption;
            final TextView premGiveText;
            final View premGiveButt;
            final ImageView premLockIcon;
            final TextView levelText;

            Holder(@NonNull View itemView) {
                super(itemView);
                freeCaption = itemView.findViewById(R.id.freeCaption);
                freeGiveText = itemView.findViewById(R.id.freeGiveText);
                freeGiveButt = itemView.findViewById(R.id.freeGiveButt);
                premCaption = itemView.findViewById(R.id.premCaption);
                premGiveText = itemView.findViewById(R.id.premGiveText);
                premGiveButt = itemView.findViewById(R.id.premGiveButt);
                premLockIcon = itemView.findViewById(R.id.premLockIcon);
                levelText = itemView.findViewById(R.id.lvlText);
            }
        }
    }

    private final class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.Holder> {
        private final List<TaskItem> items = new ArrayList<>();

        void setItems(List<TaskItem> data) { items.clear(); items.addAll(data); notifyDataSetChanged(); }

        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(inflater.inflate(R.layout.battlepass_task_item, parent, false));
        }

        @Override public void onBindViewHolder(@NonNull Holder h, int position) {
            TaskItem item = items.get(position);
            h.caption.setText(item.caption);
            h.description.setText(item.description);
            h.description.setVisibility(item.opened ? View.VISIBLE : View.GONE);
            h.progressText.setText(item.progress + "/" + item.goal);
            h.progressBar.setMax(item.goal);
            h.progressBar.setProgress(Math.min(item.progress, item.goal));
            h.expText.setText(String.valueOf(item.exp));
            h.moneyText.setText(String.valueOf(item.money));
            h.stateText.setText(item.stateText);
            h.lockIcon.setVisibility(item.available ? View.GONE : View.VISIBLE);
            h.descriptionButton.setOnClickListener(v -> { item.opened = !item.opened; notifyItemChanged(position); });
            h.stateText.setTextColor(item.available ? Color.WHITE : Color.LTGRAY);
        }

        @Override public int getItemCount() { return items.size(); }

        final class Holder extends RecyclerView.ViewHolder {
            final TextView caption;
            final TextView description;
            final TextView progressText;
            final ProgressBar progressBar;
            final TextView expText;
            final TextView moneyText;
            final TextView stateText;
            final ImageView lockIcon;
            final View descriptionButton;

            Holder(@NonNull View itemView) {
                super(itemView);
                caption = itemView.findViewById(R.id.caption);
                description = itemView.findViewById(R.id.description);
                progressText = itemView.findViewById(R.id.progressText);
                progressBar = itemView.findViewById(R.id.progressMyLvlProgress);
                expText = itemView.findViewById(R.id.expText);
                moneyText = itemView.findViewById(R.id.moneyText);
                stateText = itemView.findViewById(R.id.stateText);
                lockIcon = itemView.findViewById(R.id.lockIcon);
                descriptionButton = itemView.findViewById(R.id.descriptionButton);
            }
        }
    }

    private final class SmallRewardAdapter extends RecyclerView.Adapter<SmallRewardAdapter.Holder> {
        private final List<String> items = new ArrayList<>();

        void setItems(List<String> data) { items.clear(); items.addAll(data); notifyDataSetChanged(); }

        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(inflater.inflate(R.layout.battlepass_page_buy_item, parent, false));
        }

        @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
            holder.image.setContentDescription(items.get(position));
        }

        @Override public int getItemCount() { return items.size(); }

        final class Holder extends RecyclerView.ViewHolder {
            final ImageView image;
            Holder(@NonNull View itemView) {
                super(itemView);
                image = itemView.findViewById(R.id.image);
            }
        }
    }
}
