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

public class UpdateChecker {

    public static final int CURRENT_VERSION_CODE = 1;

    public static final String DEFAULT_MANIFEST_URL =
            "https://github.com/donyjoseph1990/Sales-tracker/releases/latest/download/update.json";

    public static final String DEFAULT_RELEASE_URL =
            "https://github.com/donyjoseph1990/Sales-tracker/releases/latest";

    // MainActivity.java:110 വിളിക്കുന്ന method ഇതാണ്
    public static void checkOnLaunch(final Activity act, final int currentVersionCode) {
        checkForUpdateInternal(act, DEFAULT_MANIFEST_URL, currentVersionCode, true);
    }

    public static void checkForUpdate(final Activity act, final String manifestUrl, final boolean silentIfSame) {
        checkForUpdateInternal(act, manifestUrl, CURRENT_VERSION_CODE, silentIfSame);
    }

    private static void checkForUpdateInternal(final Activity act, final String manifestUrl,
                                               final int currentCode, final boolean silentIfSame) {
        if (act == null) return;
        final String targetUrl = (manifestUrl == null || !manifestUrl.trim().startsWith("https://"))
                ? DEFAULT_MANIFEST_URL
                : manifestUrl.trim();

        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(targetUrl);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    int code = conn.getResponseCode();
                    if (code != 200) {
                        notifyUi(act, silentIfSame, "Update server returned HTTP " + code);
                        return;
                    }
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    JSONObject obj = new JSONObject(sb.toString());
                    final int latestCode = obj.optInt("versionCode", currentCode);
                    final String latestName = obj.optString("versionName", "1.0.0");
                    final String apkUrl = obj.optString("apkUrl", "");

                    act.runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (latestCode > currentCode && apkUrl.startsWith("https://")) {
                                new AlertDialog.Builder(act)
                                        .setTitle("Update Available (" + latestName + ")")
                                        .setMessage("Download and install the new Sales Tracker APK?")
                                        .setNegativeButton("Later", null)
                                        .setPositiveButton("Download", (d, w) -> triggerDownload(act, apkUrl, latestName))
                                        .show();
                            } else if (!silentIfSame) {
                                Toast.makeText(act, "You are on the latest version", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (Exception ex) {
                    notifyUi(act, silentIfSame, "Update check failed: " + ex.getMessage());
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private static void notifyUi(final Activity act, final boolean silent, final String msg) {
        if (silent) return;
        act.runOnUiThread(new Runnable() {
            @Override public void run() { Toast.makeText(act, msg, Toast.LENGTH_SHORT).show(); }
        });
    }

    private static void triggerDownload(Activity act, String apkUrl, String ver) {
        try {
            DownloadManager dm = (DownloadManager) act.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                openReleaseFallback(act);
                return;
            }
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
            req.setTitle("Sales Tracker " + ver);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Sales-Tracker-latest.apk");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            dm.enqueue(req);
            Toast.makeText(act, "Downloading APK to Downloads...", Toast.LENGTH_LONG).show();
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
        } catch (ActivityNotFoundException ignored) {
            Toast.makeText(act, "Unable to open Releases page", Toast.LENGTH_SHORT).show();
        }
    }
}
