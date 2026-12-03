package com.brevo.mobile.game.ui.shop;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.graphics.Typeface;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;

import com.brevo.mobile.game.R;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class Shop24_7Controller {

    public interface Listener {
        void onClose();
        void onAddMoney();
        void onPay(int total, @NonNull Map<Integer, Integer> cart);
        void onClearCart();
        void onInfo(int productId);
        void onAdded(int productId, int newCount);
    }

    private final Activity activity;
    private Listener listener;

    private ConstraintLayout root;
    private ImageView btnClose;
    private ConstraintLayout moneyPill;
    private ImageView btnAddMoney;
    private ImageView btnCartTrash;
    private Button btnPay;
    private TextView tvMoney;
    private TextView tvCartSub;
    private TextView tvTotalValue;
    private View emptyTitle;
    private View emptyDesc;
    private View emptyWrap;
    private LinearLayout cartItemsContainer;
    private ScrollView cartScroll;

    private final ProductSlot[] slots = new ProductSlot[8];
    private final LinkedHashMap<Integer, Integer> cart = new LinkedHashMap<>();

    private int total = 0;
    private int balance = 107_906;
    private int shopId = 0;
    private int biz = 0;
    private int payType = 0;

    private static final float PRESS_SCALE = 0.94f;
    private static final long PRESS_IN = 90;
    private static final long PRESS_OUT = 140;

    public Shop24_7Controller(@NonNull Activity activity) {
        this.activity = activity;
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    public void init() {
        View r = activity.findViewById(R.id.shop_root);
        if (!(r instanceof ConstraintLayout)) {
            Log.w("Shop24_7", "shop_root not found or not ConstraintLayout");
            return;
        }
        root = (ConstraintLayout) r;

        moneyPill = root.findViewById(R.id.money_pill);
        tvMoney = root.findViewById(R.id.tv_money);
        btnAddMoney = root.findViewById(R.id.btn_add_money);
        btnClose = root.findViewById(R.id.btn_close);
        tvCartSub = root.findViewById(R.id.tv_cart_sub);
        tvTotalValue = root.findViewById(R.id.tv_total_value);
        btnCartTrash = root.findViewById(R.id.btn_cart_trash);
        btnPay = root.findViewById(R.id.btn_pay);
        emptyWrap = root.findViewById(R.id.cart_empty_wrap);
        emptyTitle = root.findViewById(R.id.tv_cart_empty_title);
        emptyDesc = root.findViewById(R.id.tv_cart_empty_desc);
        cartItemsContainer = root.findViewById(R.id.cart_items_container);
        cartScroll = root.findViewById(R.id.cart_scroll);

        bindSlot(1, "Text", 1200,
                R.id.item_1, R.id.item_1_name, R.id.item_1_price, R.id.item_1_info, R.id.item_1_price_bar);
        bindSlot(2, "Text", 3500,
                R.id.item_2, R.id.item_2_name, R.id.item_2_price, R.id.item_2_info, R.id.item_2_price_bar);
        bindSlot(3, "Text", 1150,
                R.id.item_3, R.id.item_3_name, R.id.item_3_price, R.id.item_3_info, R.id.item_3_price_bar);
        bindSlot(4, "Text", 600,
                R.id.item_4, R.id.item_4_name, R.id.item_4_price, R.id.item_4_info, R.id.item_4_price_bar);
        bindSlot(5, "Text", 300,
                R.id.item_5, R.id.item_5_name, R.id.item_5_price, R.id.item_5_info, R.id.item_5_price_bar);
        bindSlot(6, "Text", 500,
                R.id.item_6, R.id.item_6_name, R.id.item_6_price, R.id.item_6_info, R.id.item_6_price_bar);
        bindSlot(7, "Text", 70000,
                R.id.item_7, R.id.item_7_name, R.id.item_7_price, R.id.item_7_info, R.id.item_7_price_bar);
        bindSlot(8, "Text", 20000,
                R.id.item_8, R.id.item_8_name, R.id.item_8_price, R.id.item_8_info, R.id.item_8_price_bar);

        if (btnClose != null) {
            makeIconButton(btnClose, () -> {
                if (listener != null) listener.onClose();
            });
        }

        if (moneyPill != null) {
            makeCard(moneyPill, () -> pulseGlow(moneyPill));
        }

        if (btnAddMoney != null) {
            makeIconButton(btnAddMoney, () -> {
                if (listener != null) listener.onAddMoney();
            });
        }

        if (btnCartTrash != null) {
            makeIconButton(btnCartTrash, () -> {
                clearCart(true);
                refreshAllSlotStates();
                if (listener != null) listener.onClearCart();
            });
        }

        if (btnPay != null) {
            makePrimaryButton(btnPay, () -> {
                if (total <= 0) {
                    shake(btnPay);
                    microHaptic();
                    return;
                }
                if (listener != null) listener.onPay(total, new LinkedHashMap<>(cart));
            });
        }

        renderMoney();
        refreshAllSlotStates();
        renderCart();
    }

    public void setBalance(int balance) {
        this.balance = Math.max(0, balance);
        renderMoney();
    }

    public void setShopMeta(int shopId, int biz, int payType) {
        this.shopId = shopId;
        this.biz = biz;
        this.payType = payType;
    }

    public int getShopId() {
        return shopId;
    }

    public int getBiz() {
        return biz;
    }

    public ProductSlot getProductSlot(int productId) {
        int index = productId - 1;
        if (index < 0 || index >= slots.length) return null;
        return slots[index];
    }

    public void applyServerItems(@NonNull int[] flatItems) {
        for (int i = 0; i < slots.length; i++) {
            ProductSlot slot = slots[i];
            if (slot == null) continue;
            slot.serverSlot = i;
            slot.itemId = 0;
            slot.stack = 1;
            slot.currency = 0;
            slot.enabled = false;
            applySlotTexts(slot);
        }

        for (int i = 0; i + 4 < flatItems.length; i += 5) {
            int serverSlot = flatItems[i];
            int itemId = flatItems[i + 1];
            int price = flatItems[i + 2];
            int stack = flatItems[i + 3];
            int currency = flatItems[i + 4];

            if (serverSlot < 0 || serverSlot >= slots.length) continue;
            ProductSlot slot = slots[serverSlot];
            if (slot == null) continue;

            slot.serverSlot = serverSlot;
            slot.itemId = itemId;
            slot.price = Math.max(0, price);
            slot.stack = Math.max(1, stack);
            slot.currency = currency;
            slot.enabled = itemId > 0;
            applySlotTexts(slot);
        }

        refreshAllSlotStates();
        renderCart();
    }

    public void addToCart(int productId, int count) {
        if (productId < 1 || productId > 8 || count <= 0) return;
        ProductSlot s = slots[productId - 1];
        if (s == null || !s.enabled) {
            if (btnPay != null) shake(btnPay);
            microHaptic();
            return;
        }

        int old = cart.containsKey(productId) ? cart.get(productId) : 0;
        int now = old + count;
        cart.put(productId, now);
        total += s.price * count;

        renderCart();
        updateSlotBadge(s, now);
        applySelectionState(s, now > 0);

        if (cartItemsContainer != null) {
            pulseGlow(cartItemsContainer);
        }

        if (listener != null) listener.onAdded(productId, now);
    }

    public void clearCart(boolean animate) {
        cart.clear();
        total = 0;
        renderCart();
        refreshAllSlotStates();

        if (animate && btnCartTrash != null) {
            spinOnce(btnCartTrash);
        }
    }

    public void onServerPurchaseResult(boolean ok, int newBalance) {
        setBalance(newBalance);

        if (ok) {
            if (btnPay != null) pop(btnPay);
            clearCart(false);
            if (moneyPill != null) pulseGlow(moneyPill);
        } else {
            if (btnPay != null) {
                shake(btnPay);
                pulseGlow(btnPay);
            }
            microHaptic();
        }
    }

    private void bindSlot(int productId,
                          String title,
                          int price,
                          @IdRes int rootId,
                          @IdRes int nameId,
                          @IdRes int priceId,
                          @IdRes int infoId,
                          @IdRes int priceBarId) {

        View v = root.findViewById(rootId);
        if (!(v instanceof ConstraintLayout)) return;

        ProductSlot s = new ProductSlot();
        s.productId = productId;
        s.title = title;
        s.price = price;
        s.serverSlot = productId - 1;
        s.stack = 1;
        s.currency = 0;
        s.enabled = true;
        s.card = (ConstraintLayout) v;
        s.tvName = s.card.findViewById(nameId);
        s.tvPrice = s.card.findViewById(priceId);
        s.btnInfo = s.card.findViewById(infoId);
        s.priceBar = s.card.findViewById(priceBarId);
        ensureBadge(s);
        applySlotTexts(s);

        makeCard(s.card, () -> {
            if (!s.enabled) {
                shake(s.card);
                microHaptic();
                return;
            }
            addToCart(productId, 1);
            pop(s.card);
            pulseGlow(s.card);
        });

        if (s.priceBar != null) {
            makePriceBar(s.priceBar, () -> {
                if (!s.enabled) {
                    shake(s.card);
                    microHaptic();
                    return;
                }
                addToCart(productId, 1);
                pop(s.priceBar);
            });
        }

        if (s.btnInfo != null) {
            makeChip(s.btnInfo, () -> {
                if (listener != null) listener.onInfo(productId);
            });
        }

        slots[productId - 1] = s;
    }

    private void applySlotTexts(@NonNull ProductSlot s) {
        if (s.tvName != null && !TextUtils.isEmpty(s.title)) {
            s.tvName.setText(s.title);
            s.tvName.setAlpha(s.enabled ? 1.0f : 0.55f);
        }
        if (s.tvPrice != null) {
            s.tvPrice.setText(formatMoney(s.price));
            s.tvPrice.setAlpha(s.enabled ? 1.0f : 0.60f);
        }
        if (s.priceBar != null) {
            s.priceBar.setAlpha(s.enabled ? 1.0f : 0.45f);
        }
        if (s.card != null) {
            s.card.setAlpha(s.enabled ? 1.0f : 0.60f);
        }
    }

    private void renderMoney() {
        if (tvMoney != null) tvMoney.setText(formatMoney(balance));
    }

    private void renderCart() {
        int count = 0;
        for (Integer c : cart.values()) count += (c != null ? c : 0);

        if (tvCartSub != null) {
            tvCartSub.setText(String.format(
                    Locale.getDefault(),
                    "%d %s",
                    count,
                    pluralRu(count, "Text", "Text", "Text")
            ));
        }

        if (tvTotalValue != null) {
            tvTotalValue.setText(formatMoney(total));
        }

        boolean empty = (count == 0);
        setVisible(emptyWrap, empty);
        setVisible(emptyTitle, empty);
        setVisible(emptyDesc, empty);

        if (cartItemsContainer != null) {
            cartItemsContainer.setVisibility(empty ? View.GONE : View.VISIBLE);
        }

        if (btnPay != null) {
            btnPay.setEnabled(!empty);
            btnPay.setAlpha(empty ? 0.55f : 1.0f);
        }

        if (btnCartTrash != null) {
            btnCartTrash.setAlpha(empty ? 0.55f : 1.0f);
        }

        renderCartItems();
    }

    private void renderCartItems() {
        if (cartItemsContainer == null) return;

        cartItemsContainer.removeAllViews();
        if (cart.isEmpty()) return;

        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            int productId = entry.getKey();
            int count = entry.getValue() != null ? entry.getValue() : 0;
            if (productId < 1 || productId > 8) continue;

            ProductSlot slot = slots[productId - 1];
            if (slot == null) continue;

            View itemView = createCartItemView(slot, count);
            cartItemsContainer.addView(itemView);

            itemView.setAlpha(0f);
            itemView.setTranslationY(dp(10));
            itemView.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(180)
                    .start();
        }

        if (cartScroll != null) {
            cartScroll.post(() -> cartScroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    private View createCartItemView(@NonNull ProductSlot slot, int count) {
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams wrapLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        wrapLp.bottomMargin = (int) dp(8);
        wrap.setLayoutParams(wrapLp);
        wrap.setBackgroundResource(R.drawable.bg_cart_item);
        wrap.setPadding((int) dp(12), (int) dp(10), (int) dp(12), (int) dp(10));
        wrap.setClickable(true);
        wrap.setFocusable(true);

        LinearLayout top = new LinearLayout(activity);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView title = new TextView(activity);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        );
        title.setLayoutParams(titleLp);
        title.setText(slot.title);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);

        TextView sum = new TextView(activity);
        sum.setText(formatMoney(slot.price * count));
        sum.setTextColor(0xFF7CFF5A);
        sum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sum.setTypeface(Typeface.DEFAULT_BOLD);

        top.addView(title);
        top.addView(sum);

        LinearLayout bottom = new LinearLayout(activity);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams bottomLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bottomLp.topMargin = (int) dp(8);
        bottom.setLayoutParams(bottomLp);

        TextView priceOne = new TextView(activity);
        LinearLayout.LayoutParams priceLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        );
        priceOne.setLayoutParams(priceLp);
        priceOne.setText(formatMoney(slot.price) + "Text");
        priceOne.setTextColor(0x99FFFFFF);
        priceOne.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);

        TextView minus = createCartActionButton("−");

        TextView qty = new TextView(activity);
        qty.setText(String.valueOf(count));
        qty.setTextColor(0xFFFFFFFF);
        qty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        qty.setTypeface(Typeface.DEFAULT_BOLD);
        qty.setPadding((int) dp(8), 0, (int) dp(8), 0);
        qty.setMinWidth((int) dp(24));
        qty.setGravity(Gravity.CENTER);

        TextView plus = createCartActionButton("+");

        bottom.addView(priceOne);
        bottom.addView(minus);
        bottom.addView(qty);
        bottom.addView(plus);

        wrap.addView(top);
        wrap.addView(bottom);

        makeChip(minus, () -> {
            decrementCart(slot.productId);
            microHaptic();
        });

        makeChip(plus, () -> {
            addToCart(slot.productId, 1);
            microHaptic();
        });

        makeCard(wrap, () -> pop(wrap));
        return wrap;
    }

    private TextView createCartActionButton(@NonNull String text) {
        TextView tv = new TextView(activity);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                (int) dp(28),
                (int) dp(28)
        );
        tv.setLayoutParams(lp);
        tv.setGravity(Gravity.CENTER);
        tv.setText(text);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setBackgroundResource(R.drawable.bg_icon_button_small);
        return tv;
    }

    private void decrementCart(int productId) {
        if (productId < 1 || productId > 8) return;

        ProductSlot s = slots[productId - 1];
        if (s == null) return;

        Integer old = cart.get(productId);
        if (old == null || old <= 0) return;

        int now = old - 1;
        if (now <= 0) {
            cart.remove(productId);
        } else {
            cart.put(productId, now);
        }

        total -= s.price;
        if (total < 0) total = 0;

        renderCart();
        updateSlotBadge(s, Math.max(now, 0));
        applySelectionState(s, now > 0);
    }

    private void ensureBadge(@NonNull ProductSlot slot) {
        if (slot.card == null || slot.badge != null) return;

        TextView badge = new TextView(activity);
        badge.setId(View.generateViewId());
        badge.setText("1");
        badge.setTextColor(0xFF1A1A1A);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding((int) dp(7), (int) dp(3), (int) dp(7), (int) dp(3));
        badge.setMinWidth((int) dp(22));
        badge.setBackgroundResource(R.drawable.bg_price_bar);
        badge.setAlpha(0f);
        badge.setVisibility(View.GONE);

        ConstraintLayout.LayoutParams lp = new ConstraintLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        slot.card.addView(badge, lp);

        ConstraintSet set = new ConstraintSet();
        set.clone(slot.card);
        set.connect(badge.getId(), ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, (int) dp(6));
        set.connect(badge.getId(), ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END, (int) dp(6));
        if (slot.btnInfo != null) {
            set.clear(slot.btnInfo.getId(), ConstraintSet.END);
            set.connect(slot.btnInfo.getId(), ConstraintSet.END, badge.getId(), ConstraintSet.START, (int) dp(6));
        }
        set.applyTo(slot.card);

        slot.badge = badge;
    }

    private void refreshAllSlotStates() {
        for (ProductSlot slot : slots) {
            if (slot == null) continue;
            int count = cart.containsKey(slot.productId) ? cart.get(slot.productId) : 0;
            updateSlotBadge(slot, count);
            applySelectionState(slot, count > 0);
            applySlotTexts(slot);
        }
    }

    private void updateSlotBadge(@NonNull ProductSlot slot, int count) {
        if (slot.badge == null) return;
        if (count <= 0) {
            slot.badge.animate().cancel();
            slot.badge.setVisibility(View.GONE);
            slot.badge.setAlpha(0f);
            return;
        }

        slot.badge.setText("x" + count);
        if (slot.badge.getVisibility() != View.VISIBLE) {
            slot.badge.setVisibility(View.VISIBLE);
            slot.badge.setScaleX(0.75f);
            slot.badge.setScaleY(0.75f);
            slot.badge.setAlpha(0f);
            slot.badge.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(160)
                    .setInterpolator(new OvershootInterpolator(1.1f))
                    .start();
        } else {
            pop(slot.badge);
        }
    }

    private void applySelectionState(@NonNull ProductSlot slot, boolean selected) {
        if (slot.card == null) return;
        slot.card.setScaleX(1f);
        slot.card.setScaleY(1f);
        slot.card.setTranslationY(selected ? -dp(1) : 0f);
        slot.card.setAlpha(slot.enabled ? 1.0f : 0.60f);
        if (selected && slot.enabled) {
            slot.card.setAlpha(1.0f);
            pulseGlow(slot.card);
        }
    }

    private void makeIconButton(@NonNull View v, @NonNull Runnable onClick) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(view -> {
            view.playSoundEffect(SoundEffectConstants.CLICK);
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            bounceClick(view);
            onClick.run();
        });
        setPressScale(v, 0.92f);
    }

    private void makePrimaryButton(@NonNull View v, @NonNull Runnable onClick) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(view -> {
            view.playSoundEffect(SoundEffectConstants.CLICK);
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            bounceClick(view);
            onClick.run();
        });
        setPressScale(v, 0.95f);
    }

    private void makeCard(@NonNull View v, @NonNull Runnable onClick) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(view -> {
            view.playSoundEffect(SoundEffectConstants.CLICK);
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            bounceClick(view);
            onClick.run();
        });
        setPressScale(v, PRESS_SCALE);
    }

    private void makePriceBar(@NonNull View v, @NonNull Runnable onClick) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(view -> {
            view.playSoundEffect(SoundEffectConstants.CLICK);
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            bounceClick(view);
            onClick.run();
        });
        setPressScale(v, 0.96f);
    }

    private void makeChip(@NonNull View v, @NonNull Runnable onClick) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(view -> {
            view.playSoundEffect(SoundEffectConstants.CLICK);
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            bounceClick(view);
            onClick.run();
        });
        setPressScale(v, 0.90f);
    }

    private void setPressScale(@NonNull View v, float pressScale) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().cancel();
                    view.animate()
                            .scaleX(pressScale)
                            .scaleY(pressScale)
                            .setDuration(PRESS_IN)
                            .start();
                    break;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().cancel();
                    view.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(PRESS_OUT)
                            .setInterpolator(new OvershootInterpolator(1.2f))
                            .start();
                    break;
            }
            return false;
        });
    }

    private void bounceClick(@NonNull View v) {
        v.animate().cancel();

        AnimatorSet set = new AnimatorSet();

        ObjectAnimator sx1 = ObjectAnimator.ofFloat(v, View.SCALE_X, v.getScaleX(), 0.88f);
        ObjectAnimator sy1 = ObjectAnimator.ofFloat(v, View.SCALE_Y, v.getScaleY(), 0.88f);
        sx1.setDuration(80);
        sy1.setDuration(80);

        ObjectAnimator sx2 = ObjectAnimator.ofFloat(v, View.SCALE_X, 0.88f, 1.0f);
        ObjectAnimator sy2 = ObjectAnimator.ofFloat(v, View.SCALE_Y, 0.88f, 1.0f);
        sx2.setDuration(160);
        sy2.setDuration(160);
        sx2.setInterpolator(new OvershootInterpolator(1.4f));
        sy2.setInterpolator(new OvershootInterpolator(1.4f));

        set.play(sx1).with(sy1);
        set.play(sx2).with(sy2).after(sx1);
        set.start();
    }

    private void pop(@NonNull View v) {
        v.animate().cancel();
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.animate()
                .scaleX(1.03f)
                .scaleY(1.03f)
                .setDuration(90)
                .setInterpolator(new OvershootInterpolator(0.8f))
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                .start();
    }

    private void pulseGlow(@NonNull View v) {
        v.animate().cancel();
        v.animate()
                .alpha(0.92f)
                .setDuration(70)
                .withEndAction(() -> v.animate().alpha(1f).setDuration(140).start())
                .start();
    }

    private void shake(@NonNull View v) {
        float dx = dp(6);
        AnimatorSet set = new AnimatorSet();
        ObjectAnimator a = ObjectAnimator.ofFloat(
                v,
                View.TRANSLATION_X,
                0f, -dx, dx, -dx * 0.7f, dx * 0.7f, 0f
        );
        a.setDuration(260);
        set.play(a);
        set.start();
    }

    private void spinOnce(@NonNull View v) {
        v.animate().cancel();
        v.animate()
                .rotationBy(360f)
                .setDuration(320)
                .setInterpolator(new OvershootInterpolator(0.9f))
                .withEndAction(() -> v.setRotation(0f))
                .start();
    }

    private void microHaptic() {
        try {
            Vibrator vib = (Vibrator) activity.getSystemService(Activity.VIBRATOR_SERVICE);
            if (vib == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vib.vibrate(18);
            }
        } catch (Throwable ignored) {
        }
    }

    private void setVisible(View v, boolean visible) {
        if (v == null) return;
        v.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private float dp(float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                activity.getResources().getDisplayMetrics()
        );
    }

    private String formatMoney(int rub) {
        String s = String.format(Locale.US, "%,d", rub).replace(',', ' ');
        return s + " ₽";
    }

    private String pluralRu(int n, String one, String few, String many) {
        int nAbs = Math.abs(n);
        int mod10 = nAbs % 10;
        int mod100 = nAbs % 100;

        if (mod10 == 1 && mod100 != 11) return one;
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) return few;
        return many;
    }

    public static class ProductSlot {
        int productId;
        String title;
        int price;
        int serverSlot;
        int itemId;
        int stack;
        int currency;
        boolean enabled;

        ConstraintLayout card;
        TextView tvName;
        TextView tvPrice;
        ImageView btnInfo;
        View priceBar;
        TextView badge;
    }
}
