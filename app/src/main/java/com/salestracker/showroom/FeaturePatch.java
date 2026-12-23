package com.salestracker.showroom;

import android.content.Context;
import android.content.SharedPreferences;

public class FeaturePatch {
    private static final String PREFS = "sales_tracker_prefs";

    public static void setThemeMode(Context ctx, String mode) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putString("theme_mode", mode).apply();
    }

    public static String getThemeMode(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return p.getString("theme_mode", "dark");
    }

    public static void setLoggedInUser(Context ctx, String user) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putString("logged_user", user).apply();
    }

    public static String getLoggedInUser(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return p.getString("logged_user", "");
    }
}
