package com.brevo.mobile.launcher;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.brevo.mobile.game.R;
import com.brevo.mobile.game.SAMP;
import com.brevo.mobile.launcher.fragments.adapter.DownloadFilesFragment;
import com.brevo.mobile.launcher.fragments.adapter.ServerSelectionFragment;
import com.brevo.mobile.launcher.util.PercentRecyclerView;
import com.brevo.mobile.launcher.fragments.adapter.NewsAdapter;
import com.brevo.mobile.launcher.util.Lists;
import com.brevo.mobile.launcher.web.NewsInfoResponse;
import com.brevo.mobile.launcher.Config;

import org.ini4j.Wini;

import java.io.File;
import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;

import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;

public class MainFragment extends Fragment {

    private View root;

    private ConstraintLayout showControlScreenButton;
    private View accountControlScreen;
    private View accountControlExitButton;
    private View launcherMainPlayBtn;
    private View launcherMainCurrentServer;
    private View loader;

    private EditText changeFirstNameBox;
    private EditText changeLastNameBox;

    private TextView mainAccountName;
    private TextView launcherMainCurrentServerNum;
    private TextView launcherMainCurrentServerName;
    private TextView launcherMainServerBusy;
    private TextView launcherMainCurrentServerOnlineInfo;
    private TextView launcherControlDescription;
    private TextView sendLogsButton;

    private View changeNickNameButton;
    private View changeNickNameButt;
    private View reinstallGameButton;

    private PercentRecyclerView launcherMainNewsRc;

    private NewsAdapter newsAdapter;
    private ArrayList<NewsInfoResponse> nlist;

    @Override
    public View onCreateView(LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {

        root = inflater.inflate(R.layout.launcher_main, container, false);

        showControlScreenButton = root.findViewById(R.id.showControlScreenButton);
        accountControlScreen = root.findViewById(R.id.accountControlScreen);
        accountControlExitButton = root.findViewById(R.id.accountControlExitButton);
        launcherMainPlayBtn = root.findViewById(R.id.launcherMainPlayBtn);
        launcherMainCurrentServer = root.findViewById(R.id.launcherMainCurrentServer);
        loader = root.findViewById(R.id.loader);

        changeFirstNameBox = root.findViewById(R.id.changeFirstNameBox);
        changeLastNameBox = root.findViewById(R.id.changeLastNameBox);

        mainAccountName = root.findViewById(R.id.mainAccountName);
        launcherMainCurrentServerNum = root.findViewById(R.id.launcherMainCurrentServerNum);
        launcherMainCurrentServerName = root.findViewById(R.id.launcherMainCurrentServerName);
        launcherMainServerBusy = root.findViewById(R.id.launcher_main_server_busy);
        launcherMainCurrentServerOnlineInfo = root.findViewById(R.id.launcher_main_current_server_online_info);
        launcherControlDescription = root.findViewById(R.id.launcherControlDescription);
        sendLogsButton = root.findViewById(R.id.sendLogsButton);

        changeNickNameButton = root.findViewById(R.id.changeNickNameButton);
        changeNickNameButt = root.findViewById(R.id.changeNickNameButt);
        reinstallGameButton = root.findViewById(R.id.reinstallGameButton);

        launcherMainNewsRc = root.findViewById(R.id.launcherMainNewsRc);

        return root;
    }

    @Override
    public void onViewCreated(View view, Bundle bundle) {
        super.onViewCreated(view, bundle);

        LoadNick();
// Source comment
        setAnimatedClick(showControlScreenButton, () -> {
            animateView(accountControlScreen, true);
            try {
                Wini w = new Wini(new File(Config.GAME_PATH + "/SAMP/settings.ini"));
                String name = w.get("client", "name");
                if (name == null || name.isEmpty())
                    openChangeNickDialog();
                else
                    closeChangeNickDialog();
                w.store();
            } catch (Exception ignored) {}
        });

        setAnimatedClick(accountControlExitButton, () -> {
            if (changeFirstNameBox.getVisibility() == View.VISIBLE)
                closeChangeNickDialog();
            else
                animateView(accountControlScreen, false);
        });

        setAnimatedClick(launcherMainPlayBtn, () -> {
            loader.setVisibility(View.VISIBLE);
            animateView(loader, true, this::startGameTimer);
        });

        setAnimatedClick(launcherMainCurrentServer, this::openServerSelectionFragment);
        setAnimatedClick(changeNickNameButton, this::openChangeNickDialog);
        setAnimatedClick(changeNickNameButt, this::saveNick);
        setAnimatedClick(sendLogsButton, this::sendLogFile);

        nlist = Lists.nlist;
        newsAdapter = new NewsAdapter(getContext(), nlist);
        launcherMainNewsRc.setAdapter(newsAdapter);

        updateServerUI();
    }

    // ================= ANIMATION =================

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
    private void setAnimatedClick(View v, Runnable action) {
        v.setOnClickListener(view -> {
            animateView(v, true, action); // Text Text Text Text
        });
    }

    // ================= NICK =================

    private void saveNick() {
        try {
            if (!checkValidNickName()) return;

            Wini w = new Wini(new File(Config.GAME_PATH + "/SAMP/settings.ini"));
            w.put("client", "name",
                    changeFirstNameBox.getText() + "_" + changeLastNameBox.getText());
            w.store();

            LoadNick();
            closeChangeNickDialog();

        } catch (Exception ignored) {}
    }

    private void toast(String text){
        Toast.makeText(getContext(),text,Toast.LENGTH_SHORT).show();
    }

    private boolean checkValidNickName(){
        if(changeFirstNameBox.getText().length()<3){
            toast("Text");
            return false;
        }
        if(changeLastNameBox.getText().length()<3){
            toast("Text");
            return false;
        }
        return true;
    }

    public void openChangeNickDialog(){
        changeNickNameButt.setVisibility(View.VISIBLE);
        changeFirstNameBox.setVisibility(View.VISIBLE);
        changeLastNameBox.setVisibility(View.VISIBLE);
        changeNickNameButton.setVisibility(View.INVISIBLE);
        sendLogsButton.setVisibility(View.INVISIBLE);
        reinstallGameButton.setVisibility(View.GONE);
        launcherControlDescription.setText("Text");
    }

    public void closeChangeNickDialog(){
        changeNickNameButt.setVisibility(View.GONE);
        changeFirstNameBox.setVisibility(View.GONE);
        changeLastNameBox.setVisibility(View.GONE);
        changeNickNameButton.setVisibility(View.VISIBLE);
        sendLogsButton.setVisibility(View.VISIBLE);
        reinstallGameButton.setVisibility(View.VISIBLE);
        launcherControlDescription.setText("Text");
    }

    @SuppressLint("SetTextI18n")
    private void updateServerUI(){
        SharedPreferences prefs =
                requireActivity().getSharedPreferences("server_prefs", Context.MODE_PRIVATE);

        int serverId = prefs.getInt("serverId",1);
        String serverName = prefs.getString("serverName","OASIS SERVER #1");
        int onlinePlayers = prefs.getInt("onlinePlayers",0);
        int maxPlayers = prefs.getInt("maxPlayers",1000);

        launcherMainCurrentServerNum.setText("#"+serverId);
        launcherMainCurrentServerName.setText(serverName);
        launcherMainCurrentServerOnlineInfo
                .setText("ONLAYN SERVERA: "+onlinePlayers+"Text"+maxPlayers);

        setServerNumberStyle(serverId);
    }

    private void setServerNumberStyle(int serverId){
        if(serverId==1){
            launcherMainCurrentServerNum.setBackgroundResource(
                    R.drawable.launcher_servers_item_gold_bg);
            launcherMainCurrentServerNum.setTextColor(Color.parseColor("#4D3709"));
        }else if(serverId==2){
            launcherMainCurrentServerNum.setBackgroundResource(
                    R.drawable.launcher_servers_item_purple_bg);
            launcherMainCurrentServerNum.setTextColor(Color.WHITE);
        }
    }

    private void LoadNick(){
        try{
            File file=new File(requireActivity()
                    .getExternalFilesDir(null),"SAMP/settings.ini");

            Wini w=new Wini(file);
            String name=w.get("client","name");

            if(name!=null){
                mainAccountName.setText(name);
                if(name.contains("_")){
                    String[] p=name.split("_");
                    changeFirstNameBox.setText(p[0]);
                    changeLastNameBox.setText(p[1]);
                }
            }
        }catch(Exception ignored){}
    }

    private void startGameTimer(){
        new Timer().schedule(new TimerTask() {
            @Override public void run() {
                if(Utils.isGameInstalled())
                    startGame();
                else
                    startLoadGameFiles();
            }
        },2000);
    }

    private void startGame(){
        Intent intent=new Intent(requireContext(), SAMP.class);
        startActivity(intent);
        requireActivity().finish();
    }

    private void startLoadGameFiles(){
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer,new DownloadFilesFragment())
                .commit();
    }

    private void sendLogFile(){
        File file=new File(requireContext()
                .getExternalFilesDir(null),"samp_log.txt");

        if(!file.exists()){
            toast("Text");
            return;
        }

        Uri uri= FileProvider.getUriForFile(
                requireContext(),
                requireContext().getPackageName()+".provider",
                file);

        Intent intent=new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_STREAM,uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivity(Intent.createChooser(intent,"Text"));
    }

    private void openServerSelectionFragment(){
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer,new ServerSelectionFragment())
                .addToBackStack(null)
                .commit();
    }
}