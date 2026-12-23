package com.salestracker.showroom;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

public class FeaturePatch {
    private static final String PREFS = "sales_tracker_prefs";
    public static final String[] THEMES = {"dark", "light", "blue", "emerald"};

    public static void setThemeMode(Context ctx, String mode) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putString("theme_mode", mode == null ? "dark" : mode).apply();
    }

    public static String getThemeMode(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return p.getString("theme_mode", "dark");
    }

    public static int getBgColor(Context ctx) {
        String m = getThemeMode(ctx);
        if ("light".equals(m)) return Color.parseColor("#F5F7FA");
        if ("blue".equals(m)) return Color.parseColor("#0B1628");
        if ("emerald".equals(m)) return Color.parseColor("#071E19");
        return Color.parseColor("#0E1117");
    }

    public static void setLoggedInUser(Context ctx, String user) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putString("logged_user", user == null ? "" : user.trim()).apply();
    }

    public static String getLoggedInUser(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return p.getString("logged_user", "");
    }
}
