package com.brevo.mobile.launcher.fragments.adapter;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.brevo.mobile.game.R;
import com.brevo.mobile.launcher.MainFragment;
import com.liulishuo.filedownloader.BaseDownloadTask;
import com.liulishuo.filedownloader.FileDownloadSampleListener;
import com.liulishuo.filedownloader.FileDownloader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

public class DownloadFilesFragment extends Fragment {

    private static final String URL =
            "https://wh27264.web2.maze-tech.ru/cache.zip";

    private ProgressBar progressBar;
    private TextView loadingText;
    private TextView loadingPercent;
    private TextView loadingSize;
    private TextView loadingSpeed;
    private PlayerView playerView;
    private ImageView muteButton;

    private ExoPlayer player;
    private boolean isMuted = false;

    private long lastBytes = 0;
    private long lastTime = 0;

    @Override
    public View onCreateView(LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {

        View root = inflater.inflate(
                R.layout.launcher_download,
                container,
                false);

        progressBar = root.findViewById(R.id.progress_bar);
        loadingText = root.findViewById(R.id.loading_text);
        loadingPercent = root.findViewById(R.id.loading_percent);
        loadingSize = root.findViewById(R.id.loading_size);
        loadingSpeed = root.findViewById(R.id.loading_speed);
        playerView = root.findViewById(R.id.playerView);
        muteButton = root.findViewById(R.id.mute_button);

        setupVideoBackground();
        setupMuteButton();

        FileDownloader.setup(requireContext());
        startDownload();

        return root;
    }

    // ================= VIDEO =================

    private void setupVideoBackground() {
        player = new ExoPlayer.Builder(requireContext()).build();
        playerView.setPlayer(player);

        Uri uri = Uri.parse("android.resource://"
                + requireContext().getPackageName()
                + "/" + R.raw.auth_video);

        player.setMediaItem(MediaItem.fromUri(uri));
        player.setRepeatMode(ExoPlayer.REPEAT_MODE_ONE);
        player.prepare();
        player.play();
    }

    private void setupMuteButton() {
        muteButton.setOnClickListener(v -> {
            isMuted = !isMuted;

            player.setVolume(isMuted ? 0f : 1f);

            muteButton.setImageResource(
                    isMuted
                            ? R.drawable.ic_volume_off
                            : R.drawable.ic_volume_on
            );
        });
    }

    // ================= DOWNLOAD =================

    private void startDownload() {

        File dir = requireContext().getExternalFilesDir(null);
        if (dir == null) return;

        File target = new File(dir, "cache.zip");

        // 🔥 UDALYaEM STARYY FAYL
        if (target.exists()) {
            target.delete();
        }

        lastTime = System.currentTimeMillis();

        FileDownloader.getImpl()
                .create(URL)
                .setPath(target.getAbsolutePath())
                .setForceReDownload(true) // 🔥 Text
                .setListener(new FileDownloadSampleListener() {

                    @Override
                    protected void pending(BaseDownloadTask task,
                                           int soFarBytes,
                                           int totalBytes) {
                        loadingText.setText("Text");
                    }

                    @Override
                    protected void progress(BaseDownloadTask task,
                                            int soFar,
                                            int total) {

                        if (total <= 0) return;

                        int percent =
                                (int) (soFar * 100L / total);

                        progressBar.setProgress(percent);
                        loadingPercent.setText(percent + "%");

                        loadingText.setText("Text");

                        loadingSize.setText(
                                formatSize(soFar) +
                                        " / " +
                                        formatSize(total)
                        );

                        long now = System.currentTimeMillis();
                        long diffTime = now - lastTime;

                        if (diffTime > 500) {

                            long diffBytes = soFar - lastBytes;

                            double speed =
                                    diffBytes /
                                            (diffTime / 1000.0);

                            loadingSpeed.setText(
                                    "Text"
                                            + formatSpeed(speed)
                            );

                            lastBytes = soFar;
                            lastTime = now;
                        }
                    }

                    @Override
                    protected void completed(BaseDownloadTask task) {

                        File file = new File(task.getTargetFilePath());

                        // 🔥 PROVERKA FAYLA
                        if (!file.exists() || file.length() < 1024) {
                            Toast.makeText(getContext(),
                                    "Text",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }

                        loadingText.setText("Text");
                        unzipAsync(file.getAbsolutePath());
                    }

                    @Override
                    protected void error(BaseDownloadTask task,
                                         Throwable e) {
                        e.printStackTrace();

                        Toast.makeText(getContext(),
                                "Text",
                                Toast.LENGTH_LONG).show();
                    }
                }).start();
    }

    // ================= FORMAT =================

    private String formatSize(long bytes) {

        double mb = bytes / 1024.0 / 1024.0;

        if (mb < 1024)
            return String.format("%.1f MB", mb);

        return String.format("%.2f GB",
                mb / 1024.0);
    }

    private String formatSpeed(double bytesPerSec) {

        double mb = bytesPerSec / 1024.0 / 1024.0;

        if (mb < 1)
            return String.format("%.0f KB/s",
                    bytesPerSec / 1024);

        return String.format("%.1f MB/s", mb);
    }

    // ================= UNZIP =================

    private void unzipAsync(String path) {

        new Thread(() -> {
            try {

                File dir =
                        requireContext()
                                .getExternalFilesDir(null);

                unzip(new File(path), dir);

                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(),
                            "Text",
                            Toast.LENGTH_SHORT).show();

                    requireActivity()
                            .getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragmentContainer,
                                    new MainFragment())
                            .commit();
                });

            } catch (Exception e) {
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(getContext(),
                                "Text" + e.getMessage(),
                                Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void unzip(File zip, File target) throws Exception {

        byte[] buffer = new byte[4096];

        try (ZipInputStream zis =
                     new ZipInputStream(
                             new FileInputStream(zip))) {

            ZipEntry entry;

            while ((entry = zis.getNextEntry()) != null) {

                File newFile =
                        new File(target, entry.getName());

                if (entry.isDirectory()) {
                    newFile.mkdirs();
                    continue;
                }

                new File(newFile.getParent()).mkdirs();

                try (FileOutputStream fos =
                             new FileOutputStream(newFile)) {

                    int len;
                    while ((len = zis.read(buffer)) > 0)
                        fos.write(buffer, 0, len);
                }
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (player != null) {
            player.release();
            player = null;
        }
    }
}