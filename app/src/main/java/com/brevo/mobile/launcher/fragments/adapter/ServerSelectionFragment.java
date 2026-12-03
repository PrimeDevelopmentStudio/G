package com.brevo.mobile.launcher.fragments.adapter;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.fragment.app.Fragment;

import com.brevo.mobile.game.R;
import com.brevo.mobile.launcher.fragments.adapter.ServersAdapter;
import com.brevo.mobile.launcher.util.Lists;
import com.brevo.mobile.launcher.web.ServerInfoResponse;
import com.brevo.mobile.launcher.util.PercentRecyclerView;

import java.util.ArrayList;

public class ServerSelectionFragment extends Fragment {

    private ServersAdapter serversAdapter;

    private ArrayList<ServerInfoResponse> slist = new ArrayList<>();
    private ArrayList<ServerInfoResponse> recommendedList = new ArrayList<>();

    // Views
    private PercentRecyclerView serversAllRc;
    private PercentRecyclerView serversFavouriteRc;
    private View exitBtn;
    private View rootView;

    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle bundle
    ) {
        rootView = inflater.inflate(
                R.layout.launcher_servers,
                container,
                false
        );

        // findViewById
        serversAllRc = rootView.findViewById(R.id.serversAllRc);
        serversFavouriteRc = rootView.findViewById(R.id.serversFavouriteRc);
        exitBtn = rootView.findViewById(R.id.exitBtn);
// Source comment
        animateView(rootView, true);

        return rootView;
    }

    @Override
    public void onViewCreated(View view, Bundle bundle) {
        super.onViewCreated(view, bundle);

        // ---------- ALL SERVERS ----------
        slist = Lists.slist;

        final int recommendedId = 1;

        serversAdapter = new ServersAdapter(
                slist,
                recommendedId,
                server -> {
                    if (server != null) {
                        saveSelectedServer(server);
                    }
                    animateGoBack();
                }
        );

        serversAllRc.setAdapter(serversAdapter);

        // ---------- RECOMMENDED ----------
        recommendedList = new ArrayList<>();

        for (ServerInfoResponse server : Lists.slist) {
            if (server.serverId == recommendedId) {
                recommendedList.add(server);
            }
        }

        ServersAdapter recommendedAdapter =
                new ServersAdapter(
                        recommendedList,
                        recommendedId,
                        server -> {
                            if (server != null) {
                                saveSelectedServer(server);
                            }
                            animateGoBack();
                        }
                );

        serversFavouriteRc.setAdapter(recommendedAdapter);

        // EXIT BUTTON
        exitBtn.setOnClickListener(v -> animateGoBack());
    }

    // ===============================
    // SAVE SERVER
    // ===============================
    private void saveSelectedServer(ServerInfoResponse server) {

        Context context = requireContext();

        context.getSharedPreferences(
                        "server_prefs",
                        Context.MODE_PRIVATE
                )
                .edit()
                .putInt("serverId", server.serverId)
                .putString("serverName", server.serverName)
                .putInt("onlinePlayers", server.onlinePlayers)
                .putInt("maxPlayers", server.maxPlayers)
                .putBoolean("isAvailable", server.isAvailable)
                .putString("description", server.description)
                .apply();
    }

    // ===============================
    // ANIMATIONS
    // ===============================
    private void animateGoBack() {
        animateView(rootView, false, this::goBack);
    }

    private void goBack() {
        requireActivity()
                .getSupportFragmentManager()
                .popBackStack();
    }

    private void animateView(View v, boolean show) {
        animateView(v, show, null);
    }
    private void animateView(View v, boolean show, Runnable end) {
// Source comment
        float startAlpha = show ? 0f : 1f;
        float targetAlpha = show ? 1f : 0f;

        v.setVisibility(View.VISIBLE);
        v.setAlpha(startAlpha);
        v.setScaleX(show ? 0.96f : 1f);
        v.setScaleY(show ? 0.96f : 1f);

        ValueAnimator animator = ValueAnimator.ofFloat(startAlpha, targetAlpha);
        animator.setDuration(280);
        animator.setInterpolator(new DecelerateInterpolator());

        animator.addUpdateListener(a -> {
            float val = (float) a.getAnimatedValue();
            v.setAlpha(val);
            float scale = 0.96f + (0.04f * val);
            v.setScaleX(scale);
            v.setScaleY(scale);
        });

        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (!show) v.setVisibility(View.GONE);
// Source comment
                if (end != null) end.run();
            }
        });

        animator.start();
    }
}