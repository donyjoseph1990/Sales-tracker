package com.salestracker.showroom;

import android.app.Activity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class D1SyncClient {

    public interface Callback {
        void onResult(boolean ok, String message);
    }

    public static void pushEnquiries(final Activity act, final String workerBaseUrl,
                                     final List<Enquiry> list, final Callback cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String base = normalize(workerBaseUrl);
                if (!base.startsWith("https://")) {
                    post(act, cb, false, "Invalid Worker URL");
                    return;
                }
                int okCount = 0;
                for (Enquiry e : list) {
                    HttpURLConnection conn = null;
                    try {
                        JSONObject obj = new JSONObject();
                        obj.put("code", e.code);
                        obj.put("name", e.name);
                        obj.put("phone", e.phone);
                        obj.put("email", e.email);
                        obj.put("model", e.model);
                        obj.put("city", e.city);
                        obj.put("source", e.source);
                        obj.put("finance", e.finance);
                        obj.put("budget", e.budget);
                        obj.put("followUpDate", e.followUpDate);
                        obj.put("nextFollowUpDate", e.nextFollowUpDate);
                        obj.put("status", e.status);
                        obj.put("remark", e.remark);
                        obj.put("testDrive", e.testDrive);
                        obj.put("homeMeet", e.homeMeet);
                        obj.put("createdAt", e.createdAt);

                        byte[] body = obj.toString().getBytes(StandardCharsets.UTF_8);
                        conn = (HttpURLConnection) new URL(base + "/enquiries").openConnection();
                        conn.setRequestMethod("POST");
                        conn.setDoOutput(true);
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(10000);
                        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        try (OutputStream os = conn.getOutputStream()) {
                            os.write(body);
                            os.flush();
                        }
                        int code = conn.getResponseCode();
                        if (code >= 200 && code < 300) okCount++;
                    } catch (Exception ignored) {
                    } finally {
                        if (conn != null) conn.disconnect();
                    }
                }
                post(act, cb, okCount > 0, "D1 synced: " + okCount + "/" + list.size());
            }
        }).start();
    }

    public static void fetchEnquiries(final Activity act, final String workerBaseUrl,
                                      final Callback cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    String base = normalize(workerBaseUrl);
                    conn = (HttpURLConnection) new URL(base + "/enquiries").openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    int code = conn.getResponseCode();
                    if (code < 200 || code >= 300) {
                        post(act, cb, false, "HTTP " + code);
                        return;
                    }
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    JSONArray arr = new JSONArray(sb.toString());
                    post(act, cb, true, "D1 rows: " + arr.length());
                } catch (Exception ex) {
                    post(act, cb, false, "Fetch failed: " + ex.getMessage());
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private static String normalize(String u) {
        String s = u == null ? "" : u.trim();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private static void post(Activity act, final Callback cb, final boolean ok, final String msg) {
        if (act == null || cb == null) return;
        act.runOnUiThread(new Runnable() {
            @Override public void run() { cb.onResult(ok, msg); }
        });
    }
}
