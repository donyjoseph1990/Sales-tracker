package com.salestracker.showroom;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class UpdateChecker {

    public static final String DEFAULT_MANIFEST_URL =
            "https://github.com/donyjoseph1990/Sales-tracker/releases/latest/download/update.json";

    public static final String DEFAULT_RELEASE_URL =
            "https://github.com/donyjoseph1990/Sales-tracker/releases/latest";

    public static void checkOnLaunch(final Activity act, final int currentVersionCode) {
        if (act == null) return;
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(DEFAULT_MANIFEST_URL).openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) return;

                BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                JSONObject obj = new JSONObject(sb.toString());
                final int latestCode = obj.optInt("versionCode", currentVersionCode);
                final String latestName = obj.optString("versionName", "latest");
                final String apkUrl = obj.optString("apkUrl", "");
                final String notes = obj.optString("notes", "New update available.");

                if (latestCode > currentVersionCode && apkUrl.startsWith("https://")) {
                    act.runOnUiThread(() -> showUpdateDialog(act, latestName, notes, apkUrl));
                }
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private static void showUpdateDialog(final Activity act, String verName, String notes, final String apkUrl) {
        if (act.isFinishing()) return;
        new AlertDialog.Builder(act)
                .setTitle("Update Available (" + verName + ")")
                .setMessage(notes)
                .setNegativeButton("Later", null)
                .setPositiveButton("Download & Install", (d, w) -> startDownload(act, apkUrl, verName))
                .show();
    }

    private static void startDownload(Activity act, String apkUrl, String verName) {
        try {
            DownloadManager dm = (DownloadManager) act.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                openReleaseFallback(act);
                return;
            }
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl))
                    .setTitle("Sales Tracker " + verName)
                    .setDescription("Downloading update...")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "SalesTracker-latest.apk");
            dm.enqueue(req);
            Toast.makeText(act, "Downloading update in background...", Toast.LENGTH_SHORT).show();
        } catch (Exception ex) {
            openReleaseFallback(act);
        }
    }

    public static void openReleaseFallback(Activity act) {
        if (act == null) return;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(DEFAULT_RELEASE_URL));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(intent);
            Toast.makeText(act, "Opening GitHub Releases...", Toast.LENGTH_SHORT).show();
        } catch (ActivityNotFoundException ignored) {
            Toast.makeText(act, "Unable to open update page", Toast.LENGTH_SHORT).show();
        }
    }
}
