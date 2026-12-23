package com.salestracker.showroom;
import android.app.*;
import android.content.*;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
public class UpdateChecker {
  public static final String DEFAULT_MANIFEST_URL = "https://github.com/donyjoseph1990/Sales-tracker/releases/latest/download/update.json";
  public static final String DEFAULT_RELEASE_URL = "https://github.com/donyjoseph1990/Sales-tracker/releases/latest";
  public static int getInstalledVersionCode(Context c) {
    try { PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0); return p.versionCode; } catch (Exception e) { return 1; }
  }
  public static void checkOnLaunch(Activity a, int x) { checkForUpdate(a, DEFAULT_MANIFEST_URL, true); }
  public static void checkForUpdate(final Activity a, String url, final boolean silent) {
    if (a == null) return;
    final int cur = getInstalledVersionCode(a);
    final String u = (url == null || !url.startsWith("https://")) ? DEFAULT_MANIFEST_URL : url.trim();
    new Thread(() -> {
      HttpURLConnection cn = null;
      try {
        cn = (HttpURLConnection) new URL(u).openConnection();
        cn.setConnectTimeout(8000); cn.setReadTimeout(8000);
        if (cn.getResponseCode() != 200) return;
        BufferedReader br = new BufferedReader(new InputStreamReader(cn.getInputStream()));
        StringBuilder sb = new StringBuilder(); String l;
        while ((l = br.readLine()) != null) sb.append(l);
        br.close();
        JSONObject o = new JSONObject(sb.toString());
        int latest = o.optInt("versionCode", cur);
        String ver = o.optString("versionName", "latest");
        String apk = o.optString("apkUrl", "");
        a.runOnUiThread(() -> {
          if (latest > cur && apk.startsWith("https://")) {
            new AlertDialog.Builder(a).setTitle("Update Available (" + ver + ")").setMessage("Download APK?")
              .setNegativeButton("Later", null).setPositiveButton("Download", (d, w) -> dl(a, apk, ver)).show();
          } else if (!silent) Toast.makeText(a, "Up to date (vCode " + cur + ")", Toast.LENGTH_SHORT).show();
        });
      } catch (Exception ignored) {} finally { if (cn != null) cn.disconnect(); }
    }).start();
  }
  private static void dl(Activity a, String url, String ver) {
    try {
      DownloadManager dm = (DownloadManager) a.getSystemService(Context.DOWNLOAD_SERVICE);
      DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url))
        .setTitle("Sales Tracker " + ver)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Sales-Tracker-" + ver + ".apk")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
      dm.enqueue(r);
      Toast.makeText(a, "Downloading APK...", Toast.LENGTH_LONG).show();
    } catch (Exception e) { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(DEFAULT_RELEASE_URL))); }
  }
}
