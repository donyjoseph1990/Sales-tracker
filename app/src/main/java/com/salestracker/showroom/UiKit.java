package com.salestracker.showroom;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class UiKit {

    public final String themeKey;
    public final boolean dark;
    public final int bg, card, surfaceAlt, navBg, navPill, border;
    public final int textPrimary, textSecondary, accentBlue, pillFilledBg, pillFilledFg;
    public final int okBg, okFg, warnBg, warnFg, errBg, errFg, infoBg;

    public UiKit(String theme) {
        this.themeKey = (theme == null || theme.isEmpty()) ? "dark" : theme.toLowerCase(Locale.US);
        if ("light".equals(themeKey)) {
            dark = false;
            bg = Color.parseColor("#F4F6FA"); card = Color.parseColor("#FFFFFF"); surfaceAlt = Color.parseColor("#E9EEF5");
            navBg = Color.parseColor("#FFFFFF"); navPill = Color.parseColor("#DCE6F7"); border = Color.parseColor("#CFD8E3");
            textPrimary = Color.parseColor("#0F172A"); textSecondary = Color.parseColor("#475569"); accentBlue = Color.parseColor("#1D4ED8");
            pillFilledBg = Color.parseColor("#0F172A"); pillFilledFg = Color.parseColor("#FFFFFF"); infoBg = Color.parseColor("#DBEAFE");
        } else if ("emerald".equals(themeKey)) {
            dark = true;
            bg = Color.parseColor("#091310"); card = Color.parseColor("#11211C"); surfaceAlt = Color.parseColor("#182E27");
            navBg = Color.parseColor("#0D1B17"); navPill = Color.parseColor("#1F4538"); border = Color.parseColor("#274C3F");
            textPrimary = Color.parseColor("#ECFDF5"); textSecondary = Color.parseColor("#9CC2B4"); accentBlue = Color.parseColor("#34D399");
            pillFilledBg = Color.parseColor("#34D399"); pillFilledFg = Color.parseColor("#052E16"); infoBg = Color.parseColor("#12352A");
        } else if ("amber".equals(themeKey)) {
            dark = true;
            bg = Color.parseColor("#14110C"); card = Color.parseColor("#211C14"); surfaceAlt = Color.parseColor("#2D261B");
            navBg = Color.parseColor("#19150F"); navPill = Color.parseColor("#4A3817"); border = Color.parseColor("#4D3E26");
            textPrimary = Color.parseColor("#FEF3C7"); textSecondary = Color.parseColor("#CBB894"); accentBlue = Color.parseColor("#FBBF24");
            pillFilledBg = Color.parseColor("#FBBF24"); pillFilledFg = Color.parseColor("#1F1605"); infoBg = Color.parseColor("#382B11");
        } else {
            dark = true;
            bg = Color.parseColor("#0E1117"); card = Color.parseColor("#1A202B"); surfaceAlt = Color.parseColor("#232B3A");
            navBg = Color.parseColor("#12161F"); navPill = Color.parseColor("#2A3548"); border = Color.parseColor("#2E3746");
            textPrimary = Color.parseColor("#F1F5F9"); textSecondary = Color.parseColor("#94A3B8"); accentBlue = Color.parseColor("#60A5FA");
            pillFilledBg = Color.parseColor("#F1F5F9"); pillFilledFg = Color.parseColor("#0F172A"); infoBg = Color.parseColor("#1B2D4A");
        }
        okBg = dark ? Color.parseColor("#133326") : Color.parseColor("#DCFCE7");
        okFg = dark ? Color.parseColor("#4ADE80") : Color.parseColor("#15803D");
        warnBg = dark ? Color.parseColor("#382B11") : Color.parseColor("#FEF3C7");
        warnFg = dark ? Color.parseColor("#FBBF24") : Color.parseColor("#B45309");
        errBg = dark ? Color.parseColor("#3B171A") : Color.parseColor("#FEE2E2");
        errFg = dark ? Color.parseColor("#FCA5A5") : Color.parseColor("#B91C1C");
    }

    public int[] statusColors(String status) {
        if ("Hot".equalsIgnoreCase(status)) return new int[]{errBg, errFg};
        if ("Booked".equalsIgnoreCase(status) || "Delivered".equalsIgnoreCase(status)) return new int[]{okBg, okFg};
        if ("Cold".equalsIgnoreCase(status) || "Lost".equalsIgnoreCase(status)) return new int[]{surfaceAlt, textSecondary};
        return new int[]{warnBg, warnFg};
    }

    public TextView text(Context ctx, String t, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(t == null ? "" : t); tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        return tv;
    }

    public LinearLayout card(Context ctx, float padDp) {
        LinearLayout l = new LinearLayout(ctx); l.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, padDp); l.setPadding(p, p, p, p);
        l.setBackground(roundRect(ctx, card, 16f, border, 0.8f)); return l;
    }

    public TextView badge(Context ctx, String label, int bgCol, int fgCol) {
        TextView tv = text(ctx, label, 10.5f, fgCol, true);
        tv.setSingleLine(true); tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setPadding(dp(ctx, 9), dp(ctx, 3), dp(ctx, 9), dp(ctx, 3));
        tv.setBackground(roundRect(ctx, bgCol, 999f, 0, 0)); return tv;
    }

    public TextView filledPill(Context ctx, String label, View.OnClickListener l) {
        TextView tv = text(ctx, label, 12.2f, pillFilledFg, true);
        tv.setGravity(Gravity.CENTER); tv.setSingleLine(true);
        tv.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
        tv.setBackground(rippleRound(ctx, pillFilledBg, 999f, 0, 0));
        if (l != null) tv.setOnClickListener(l); return tv;
    }

    public TextView outlinedPill(Context ctx, String label, View.OnClickListener l) {
        TextView tv = text(ctx, label, 12.2f, textPrimary, true);
        tv.setGravity(Gravity.CENTER); tv.setSingleLine(true);
        tv.setPadding(dp(ctx, 12), dp(ctx, 9), dp(ctx, 12), dp(ctx, 9));
        tv.setBackground(rippleRound(ctx, card, 999f, border, 1f));
        if (l != null) tv.setOnClickListener(l); return tv;
    }

    public Drawable roundRect(Context ctx, int fill, float radDp, int strokeCol, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill); g.setCornerRadius(dp(ctx, radDp));
        if (strokeDp > 0f) g.setStroke(Math.max(1, dp(ctx, strokeDp)), strokeCol);
        return g;
    }

    public Drawable rippleRound(Context ctx, int fill, float radDp, int strokeCol, float strokeDp) {
        int rippleCol = dark ? Color.parseColor("#33FFFFFF") : Color.parseColor("#22000000");
        return new RippleDrawable(android.content.res.ColorStateList.valueOf(rippleCol),
                roundRect(ctx, fill, radDp, strokeCol, strokeDp), roundRect(ctx, Color.WHITE, radDp, 0, 0));
    }

    public static LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b); return p;
    }

    public static int dp(Context ctx, float v) { return Math.round(v * ctx.getResources().getDisplayMetrics().density); }
    public static String todayIso() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

    public static String addDaysIso(String iso, int days) {
        Calendar c = parseIso(iso); c.add(Calendar.DAY_OF_MONTH, days);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    public static Calendar parseIso
cat <<'EOF' > app/src/main/java/com/salestracker/showroom/ShowroomDb.java
package com.salestracker.showroom;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class ShowroomDb extends SQLiteOpenHelper {

    public static final String DB_NAME = "sales_tracker.db";
    private static final int DB_VERSION = 3;

    public static final String KEY_ACTIVE_USER = "active_user_id", KEY_EXEC = "exec_name", KEY_SHOWROOM = "showroom_name";
    public static final String KEY_CURRENCY = "currency", KEY_THEME = "theme_mode", KEY_SEQ = "next_seq", KEY_SEEDED = "seeded_v3";
    public static final String KEY_UPDATE_URL = "update_manifest_url", KEY_AUTO_UPDATE = "auto_update_enabled";

    public ShowroomDb(Context ctx) { super(ctx, DB_NAME, null, DB_VERSION); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE salesmen (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT UNIQUE NOT NULL, full_name TEXT NOT NULL, phone TEXT, pin_hash TEXT NOT NULL, created_at TEXT)");
        db.execSQL("CREATE TABLE enquiries (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL DEFAULT 1, code TEXT UNIQUE, name TEXT NOT NULL, phone TEXT, email TEXT, model TEXT NOT NULL, city TEXT, source TEXT, finance TEXT, budget TEXT, follow_up_date TEXT, next_follow_up_date TEXT, status TEXT, remark TEXT, test_drive INTEGER DEFAULT 0, home_meet INTEGER DEFAULT 0, created_at TEXT)");
        db.execSQL("CREATE TABLE follow_up_logs (id INTEGER PRIMARY KEY AUTOINCREMENT, enquiry_id INTEGER NOT NULL, log_date TEXT, status TEXT, remark TEXT)");
        db.execSQL("CREATE TABLE customers (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL DEFAULT 1, name TEXT NOT NULL, phone TEXT, email TEXT, city TEXT, notes TEXT)");
        db.execSQL("CREATE TABLE vehicles (id INTEGER PRIMARY KEY AUTOINCREMENT, model TEXT NOT NULL, variant TEXT, fuel TEXT, price INTEGER DEFAULT 1500000, status TEXT)");
        db.execSQL("CREATE TABLE meta (k TEXT PRIMARY KEY, v TEXT)");

        putMeta(db, KEY_ACTIVE_USER, "0"); putMeta(db, KEY_SHOWROOM, "Sales Tracker"); putMeta(db, KEY_EXEC, "Sales Executive");
        putMeta(db, KEY_CURRENCY, "₹"); putMeta(db, KEY_THEME, "dark"); putMeta(db, KEY_SEQ, "101"); putMeta(db, KEY_SEEDED, "0");
        putMeta(db, KEY_UPDATE_URL, UpdateChecker.DEFAULT_MANIFEST_URL); putMeta(db, KEY_AUTO_UPDATE, "1");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        if (oldV < 2) {
            try { db.execSQL("ALTER TABLE enquiries ADD COLUMN email TEXT"); } catch (Exception ignored) {}
            db.execSQL("CREATE TABLE IF NOT EXISTS customers (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, phone TEXT, email TEXT, city TEXT, notes TEXT)");
            db.execSQL("CREATE TABLE IF NOT EXISTS vehicles (id INTEGER PRIMARY KEY AUTOINCREMENT, model TEXT NOT NULL, variant TEXT, fuel TEXT, price INTEGER DEFAULT 1500000, status TEXT)");
        }
        if (oldV < 3) {
            db.execSQL("CREATE TABLE IF NOT EXISTS salesmen (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT UNIQUE NOT NULL, full_name TEXT NOT NULL, phone TEXT, pin_hash TEXT NOT NULL, created_at TEXT)");
            try { db.execSQL("ALTER TABLE enquiries ADD COLUMN user_id INTEGER NOT NULL DEFAULT 1"); } catch (Exception ignored) {}
            try { db.execSQL("ALTER TABLE customers ADD COLUMN user_id INTEGER NOT NULL DEFAULT 1"); } catch (Exception ignored) {}
        }
    }

    public static String hashPin(String pin) {
        try {
            byte[] dig = MessageDigest.getInstance("SHA-256").digest((pin == null ? "" : pin).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : dig) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return pin == null ? "" : pin; }
    }

    public long registerSalesman(String u, String name, String phone, String pin) {
        ContentValues cv = new ContentValues();
        cv.put("username", u.trim().toLowerCase()); cv.put("full_name", name.trim());
        cv.put("phone", safe(phone).trim()); cv.put("pin_hash", hashPin(pin)); cv.put("created_at", UiKit.todayIso());
        return getWritableDatabase().insert("salesmen", null, cv);
    }

    public long loginSalesman(String u, String pin) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id, full_name, pin_hash FROM salesmen WHERE username = ?", new String[]{u.trim().toLowerCase()});
        try {
            if (c.moveToFirst() && safe(c.getString(2)).equals(hashPin(pin))) {
                long id = c.getLong(0); setMeta(KEY_ACTIVE_USER, String.valueOf(id)); setMeta(KEY_EXEC, c.getString(1)); return id;
            }
            return -1L;
        } finally { c.close(); }
    }

    public void logoutSalesman() { setMeta(KEY_ACTIVE_USER, "0"); }
    public long getActiveUserId() { try { return Long.parseLong(getMeta(KEY_ACTIVE_USER, "0")); } catch (Exception e) { return 0L; } }
    private void putMeta(SQLiteDatabase db, String k, String v) { ContentValues cv = new ContentValues(); cv.put("k", k); cv.put("v", safe(v)); db.insertWithOnConflict("meta", null, cv, SQLiteDatabase.CONFLICT_REPLACE); }
    public void setMeta(String k, String v) { putMeta(getWritableDatabase(), k, v); }
    public String getMeta(String k, String def) { Cursor c = getReadableDatabase().rawQuery("SELECT v FROM meta WHERE k = ?", new String[]{k}); try { return c.moveToFirst() && c.getString(0) != null ? c.getString(0) : def; } finally { c.close(); } }
    public String getThemeMode() { String t = getMeta(KEY_THEME, "dark"); return t.isEmpty() ? "dark" : t; }

    public void ensureInitialSeed() {
        if (!"0".equals(getMeta(KEY_SEEDED, "0"))) return;
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM vehicles", null);
        try { if (!c.moveToFirst() || c.getInt(0) == 0) {
            Vehicle v = new Vehicle(); v.model = "Hyundai Creta"; v.variant = "SX (O)"; v.fuel = "Petrol"; v.price = 1950000L; v.status = "Available"; insertVehicle(v);
        }} finally { c.close(); }
        setMeta(KEY_SEEDED, "1");
    }

    public long insertEnquiry(Enquiry e) {
        long uid = Math.max(1L, getActiveUserId()); SQLiteDatabase db = getWritableDatabase(); db.beginTransaction();
        try {
            if (e.code == null || e.code.trim().isEmpty()) {
                int seq = 101; Cursor c = db.rawQuery("SELECT v FROM meta WHERE k = ?", new String[]{KEY_SEQ});
                try { if (c.moveToFirst()) seq = Integer.parseInt(c.getString(0)); } catch (Exception ignored) {} finally { c.close(); }
                putMeta(db, KEY_SEQ, String.valueOf(seq + 1)); e.code = "ENQ-" + seq;
            }
            ContentValues cv = new ContentValues();
            cv.put("user_id", uid); cv.put("code", e.code); cv.put("name", e.name); cv.put("phone", e.phone); cv.put("email", e.email);
            cv.put("model", e.model); cv.put("city", e.city); cv.put("source", e.source); cv.put("finance", e.finance); cv.put("budget", e.budget);
            cv.put("follow_up_date", e.followUpDate); cv.put("next_follow_up_date", e.nextFollowUpDate); cv.put("status", e.status); cv.put("remark", e.remark);
            cv.put("test_drive", e.testDrive ? 1 : 0); cv.put("home_meet", e.homeMeet ? 1 : 0); cv.put("created_at", UiKit.todayIso());
            long id = db.insertOrThrow("enquiries", null, cv); db.setTransactionSuccessful(); return id;
        } finally { db.endTransaction(); }
    }

    public void updateEnquiry(Enquiry e) {
        ContentValues cv = new ContentValues();
        cv.put("name", e.name); cv.put("phone", e.phone); cv.put("model", e.model); cv.put("status", e.status);
        cv.put("remark", e.remark); cv.put("follow_up_date", e.followUpDate); cv.put("next_follow_up_date", e.nextFollowUpDate);
        getWritableDatabase().update("enquiries", cv, "id = ?", new String[]{String.valueOf(e.id)});
    }

    public List<Enquiry> getAllEnquiries() {
        long uid = Math.max(1L, getActiveUserId()); List<Enquiry> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id, code, name, phone, model, status, remark, follow_up_date, next_follow_up_date, test_drive, home_meet FROM enquiries WHERE user_id = ? ORDER BY id DESC", new String[]{String.valueOf(uid)});
        try { while (c.moveToNext()) {
            Enquiry e = new Enquiry(); e.id = c.getLong(0); e.code = safe(c.getString(1)); e.name = safe(c.getString(2)); e.phone = safe(c.getString(3));
            e.model = safe(c.getString(4)); e.status = safe(c.getString(5)); e.remark = safe(c.getString(6)); e.followUpDate = safe(c.getString(7));
            e.nextFollowUpDate = safe(c.getString(8)); e.testDrive = c.getInt(9) == 1; e.homeMeet = c.getInt(10) == 1; out.add(e);
        }} finally { c.close(); }
        return out;
    }

    public long insertCustomer(Customer cu) {
        ContentValues cv = new ContentValues(); cv.put("user_id", Math.max(1L, getActiveUserId())); cv.put("name", cu.name); cv.put("phone", cu.phone); cv.put("city", cu.city);
        return getWritableDatabase().insert("customers", null, cv);
    }

    public List<Customer> getAllCustomers() {
        long uid = Math.max(1L, getActiveUserId()); List<Customer> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id, name, phone, city FROM customers WHERE user_id = ? ORDER BY name ASC", new String[]{String.valueOf(uid)});
        try { while (c.moveToNext()) { Customer cu = new Customer(); cu.id = c.getLong(0); cu.name = safe(c.getString(1)); cu.phone = safe(c.getString(2)); cu.city = safe(c.getString(3)); out.add(cu); }} finally { c.close(); }
        return out;
    }

    public long insertVehicle(Vehicle v) {
        ContentValues cv = new ContentValues(); cv.put("model", v.model); cv.put("variant", v.variant); cv.put("fuel", v.fuel); cv.put("price", v.price); cv.put("status", v.status);
        return getWritableDatabase().insert("vehicles", null, cv);
    }

    public List<Vehicle> getAllVehicles() {
        List<Vehicle> out = new ArrayList<>();
        Cursor c = getReadableDatabase
cat <<'EOF' > app/src/main/java/com/salestracker/showroom/UpdateChecker.java
package com.salestracker.showroom;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateChecker {

    public static final String DEFAULT_MANIFEST_URL =
            "https://github.com/donyjoseph1990/Sales-tracker/releases/latest/download/update.json";
    public static final String DEFAULT_RELEASE_URL =
            "https://github.com/donyjoseph1990/Sales-tracker/releases/latest";

    public static int getInstalledVersionCode(Context ctx) {
        try { PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0); return pi.versionCode; }
        catch (Exception e) { return 1; }
    }

    public static void checkOnLaunch(final Activity act, final int ignored) {
        checkForUpdate(act, DEFAULT_MANIFEST_URL, true);
    }

    public static void checkForUpdate(final Activity act, final String manifestUrl, final boolean silent) {
        if (act == null) return;
        final int currentCode = getInstalledVersionCode(act);
        final String target = (manifestUrl == null || !manifestUrl.trim().startsWith("https://")) ? DEFAULT_MANIFEST_URL : manifestUrl.trim();
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(target).openConnection();
                conn.setConnectTimeout(8000); conn.setReadTimeout(8000);
                if (conn.getResponseCode() != 200) return;
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                JSONObject obj = new JSONObject(sb.toString());
                final int latestCode = obj.optInt("versionCode", currentCode);
                final String latestName = obj.optString("versionName", "latest");
                final String apkUrl = obj.optString("apkUrl", "");
                act.runOnUiThread(() -> {
                    if (latestCode > currentCode && apkUrl.startsWith("https://")) {
                        new AlertDialog.Builder(act).setTitle("Update Available (" + latestName + ")")
                                .setMessage("Download and install new APK?")
                                .setNegativeButton("Later", null)
                                .setPositiveButton("Download", (d, w) -> enqueueApk(act, apkUrl, latestName)).show();
                    } else if (!silent) {
                        Toast.makeText(act, "Latest version installed (vCode " + currentCode + ")", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception ignored) {
            } finally { if (conn != null) conn.disconnect(); }
        }).start();
    }

    private static void enqueueApk(Activity act, String url, String ver) {
        try {
            DownloadManager dm = (DownloadManager) act.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(DEFAULT_RELEASE_URL))); return; }
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url))
                    .setTitle("Sales Tracker " + ver)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Sales-Tracker-" + ver + ".apk")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            dm.enqueue(req);
            Toast.makeText(act, "Downloading APK...", Toast.LENGTH_LONG).show();
        } catch (Exception e) { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(DEFAULT_RELEASE_URL))); }
    }
}
