package com.brevo.mobile.launcher.fragments.adapter;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.recyclerview.widget.RecyclerView;

import com.brevo.mobile.game.R;
import com.brevo.mobile.launcher.web.ServerInfoResponse;

import java.util.List;

public class ServersAdapter
        extends RecyclerView.Adapter<ServersAdapter.ServerViewHolder> {

    public interface OnServerClick {
        void onClick(ServerInfoResponse server);
    }

    private final List<ServerInfoResponse> servers;
    private final int recommendedServerId;
    private final OnServerClick onServerClick;

    public ServersAdapter(
            List<ServerInfoResponse> servers,
            int recommendedServerId,
            OnServerClick onServerClick
    ) {
        this.servers = servers;
        this.recommendedServerId = recommendedServerId;
        this.onServerClick = onServerClick;
    }

    @NonNull
    @Override
    public ServerViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.launcher_servers_item, parent, false);

        return new ServerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ServerViewHolder holder,
            int position
    ) {
        holder.bind(servers.get(position));
    }

    @Override
    public int getItemCount() {
        return servers.size();
    }

    // ==========================================================
    // VIEW HOLDER
    // ==========================================================

    class ServerViewHolder extends RecyclerView.ViewHolder {

        TextView num;
        TextView name;
        TextView busy;
        TextView onlineInfo;

        ProgressBar progressBar;
        ImageView recommendedIcon;

        View root;

        public ServerViewHolder(@NonNull View itemView) {
            super(itemView);

            root = itemView;

            num = itemView.findViewById(R.id.launcherServersItemNum);
            name = itemView.findViewById(R.id.launcherServersItemName);
            busy = itemView.findViewById(R.id.launcherServersItemBusy);
            onlineInfo = itemView.findViewById(R.id.textview10000);

            progressBar =
                    itemView.findViewById(R.id.launcherServersItemProgress);

            recommendedIcon =
                    itemView.findViewById(R.id.launcherServersItemIsRecommended);

            itemView.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && onServerClick != null) {
                    onServerClick.onClick(servers.get(pos));
                }
            });
        }

        // ======================================================
        // BIND
        // ======================================================

        @SuppressLint("SetTextI18n")
        void bind(ServerInfoResponse server) {

            num.setText("#" + server.serverId);
            name.setText(server.serverName);

            int progress =
                    calculatePlayerProgress(
                            server.onlinePlayers,
                            server.maxPlayers
                    );

            progressBar.setProgress(progress);

            int onlinePlayers = server.onlinePlayers;

            if (onlinePlayers > 600) {
                progressBar.setProgressDrawable(
                        AppCompatResources.getDrawable(
                                root.getContext(),
                                R.drawable.launcher_server_online_high_progress_bar
                        ));
            } else if (onlinePlayers < 300 || onlinePlayers >= 601) {
                progressBar.setProgressDrawable(
                        AppCompatResources.getDrawable(
                                root.getContext(),
                                R.drawable.launcher_server_online_low_progress_bar
                        ));
            } else {
                progressBar.setProgressDrawable(
                        AppCompatResources.getDrawable(
                                root.getContext(),
                                R.drawable.launcher_server_online_medium_progress_bar
                        ));
            }

            // RECOMMENDED
            int visibility =
                    (server.serverId == recommendedServerId)
                            ? View.VISIBLE
                            : View.GONE;

            recommendedIcon.setVisibility(visibility);

            if (visibility == View.VISIBLE) {
                busy.setText("TOP");
                busy.setVisibility(View.VISIBLE);
            } else {
                busy.setText("");
                busy.setVisibility(View.GONE);
            }

            setServerNumberStyle(server.serverId);

            // SERVER STATUS
            if (!server.isAvailable) {
                progressBar.setVisibility(View.GONE);
                busy.setVisibility(View.GONE);

                onlineInfo.setText("SERVER VYKLYuChEN");
                onlineInfo.setVisibility(View.VISIBLE);

                root.setEnabled(false);
            } else {
                progressBar.setVisibility(View.VISIBLE);
                onlineInfo.setVisibility(View.VISIBLE);

                onlineInfo.setText(
                        "ONLAYN SERVERA: "
                                + server.onlinePlayers
                                + "Text"
                                + server.maxPlayers
                );

                root.setEnabled(true);
            }
        }

        // ======================================================
        // UTILS
        // ======================================================

        private int calculatePlayerProgress(int onlinePlayers, int maxPlayers) {
            if (maxPlayers > 0) {
                return (int) (((double) onlinePlayers / maxPlayers) * 100);
            }
            return 0;
        }

        private void setServerNumberStyle(int serverId) {
            switch (serverId) {
                case 1:
                    num.setBackgroundResource(
                            R.drawable.launcher_servers_item_gold_bg);
                    num.setTextColor(Color.parseColor("#4D3709"));
                    break;

                case 2:
                    num.setBackgroundResource(
                            R.drawable.launcher_servers_item_purple_bg);
                    num.setTextColor(Color.parseColor("#FFFFFF"));
                    break;
            }
        }
    }
}