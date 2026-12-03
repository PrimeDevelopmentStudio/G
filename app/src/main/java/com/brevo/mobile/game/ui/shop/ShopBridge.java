package com.brevo.mobile.game.ui.shop;

import android.app.Activity;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.MainThread;

import com.brevo.mobile.game.R;

import java.lang.ref.WeakReference;
import java.util.Map;

public final class ShopBridge {

    private static WeakReference<Activity> lastActivity = new WeakReference<>(null);
    private static View overlay;
    private static Shop24_7Controller controller;

    private static int sShopId = 0;
    private static int sBiz = 0;
    private static int sPayType = 0;

    private ShopBridge() {}

    // native -> C++
    private static native void nativeSendShopBuy(int shopId, int biz, int slot, int count);
    private static native void nativeSendShopHide();

    @MainThread
    public static void show(Activity activity, int balance) {
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            try {
                Activity prev = lastActivity.get();
                if (overlay != null && prev == activity) {
                    if (controller != null && balance >= 0) controller.setBalance(balance);
                    overlay.setVisibility(View.VISIBLE);
                    overlay.bringToFront();
                    return;
                }

                hide(activity);

                ViewGroup root = activity.findViewById(android.R.id.content);
                if (root == null) {
                    Log.w("ShopBridge", "android.R.id.content not found");
                    return;
                }

                overlay = LayoutInflater.from(activity).inflate(R.layout.shop_layout, root, false);
                overlay.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
                overlay.setClickable(true);
                overlay.setFocusable(true);

                root.addView(overlay);
                overlay.bringToFront();

                controller = new Shop24_7Controller(activity);
                controller.init();
                if (balance >= 0) controller.setBalance(balance);

                controller.setListener(new Shop24_7Controller.Listener() {
                    @Override
                    public void onClose() {
                        try {
                            nativeSendShopHide();
                        } catch (Throwable t) {
                            Log.e("ShopBridge", "nativeSendShopHide failed", t);
                        }
                        hide(activity);
                    }

                    @Override
                    public void onAddMoney() {
                    }

                    @Override
                    public void onPay(int total, Map<Integer, Integer> cart) {
                        if (cart == null || cart.isEmpty()) {
                            Log.d("ShopBridge", "onPay ignored: cart empty");
                            return;
                        }

                        Log.d("ShopBridge", "onPay: shopId=" + sShopId + " biz=" + sBiz + " total=" + total + " cart=" + cart);

                        // productId 1..8 -> slot 0..7
                        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
                            if (e == null) continue;

                            int productId = e.getKey() != null ? e.getKey() : 0;
                            int count = e.getValue() != null ? e.getValue() : 0;
                            if (productId < 1 || productId > 8) continue;
                            if (count <= 0) continue;

                            int slot = productId - 1;
                            try {
                                nativeSendShopBuy(sShopId, sBiz, slot, count);
                            } catch (Throwable t) {
                                Log.e("ShopBridge", "nativeSendShopBuy failed for slot=" + slot + " count=" + count, t);
                            }
                        }
                    }

                    @Override
                    public void onClearCart() {
                    }

                    @Override
                    public void onInfo(int productId) {
                    }

                    @Override
                    public void onAdded(int productId, int newCount) {
                    }
                });

                lastActivity = new WeakReference<>(activity);
            } catch (Throwable t) {
                Log.e("ShopBridge", "show() failed", t);
            }
        });
    }

    @MainThread
    public static void hide(Activity activity) {
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            try {
                if (overlay != null) {
                    ViewGroup parent = (ViewGroup) overlay.getParent();
                    if (parent != null) parent.removeView(overlay);
                }
            } catch (Throwable t) {
                Log.e("ShopBridge", "hide() failed", t);
            } finally {
                overlay = null;
                controller = null;
                lastActivity = new WeakReference<>(null);
                sShopId = 0;
                sBiz = 0;
                sPayType = 0;
            }
        });
    }

    // C++ -> Java
    @MainThread
    public static void updateShopData(Activity activity, int shopId, int biz, int payType, int[] flatItems) {
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            sShopId = shopId;
            sBiz = biz;
            sPayType = payType;

            Log.d("ShopBridge", "updateShopData shopId=" + shopId + " biz=" + biz + " payType=" + payType
                    + " items=" + (flatItems != null ? flatItems.length : 0));

            if (controller != null) {
                controller.setShopMeta(shopId, biz, payType);
                if (flatItems != null) {
                    controller.applyServerItems(flatItems);
                }
            }
        });
    }

    @MainThread
    public static void onShopResult(Activity activity, int ok, int balance) {
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            Log.d("ShopBridge", "onShopResult ok=" + ok + " balance=" + balance);
            if (controller != null) {
                controller.onServerPurchaseResult(ok != 0, balance);
            }
        });
    }
}