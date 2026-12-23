package com.salestracker.showroom;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String[] STATUS_LIST = {"Hot", "Warm", "Cold", "Booked", "Delivered", "Lost"};
    private static final String[] FUEL_LIST = {"Petrol", "Diesel", "Hybrid", "EV"};

    private ShowroomDb db;
    private UiKit ui;
    private LinearLayout content;
    private TextView subTv;
    private int activeTab = 0;
    private String pendingExport = null;
    private final List<FrameLayout> pills = new ArrayList<>();
    private final List<UiKit.IconView> icons = new ArrayList<>();
    private final List<TextView> labels = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new ShowroomDb(this);
        db.ensureInitialSeed();
        if (db.getActiveUserId() <= 0) { showAuth(false); return; }
        buildUi();
        UpdateChecker.checkOnLaunch(this, UpdateChecker.getInstalledVersionCode(this));
    }

    private void showAuth(boolean canCancel) {
        ui = new UiKit(db.getThemeMode());
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); int p = dp(16); box.setPadding(p, p, p, p);
        EditText u = inp("Username *", ""), n = inp("Full Name (Register)", ""), ph = inp("Phone", ""), pin = inp("4+ digit PIN *", "");
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        box.addView(u); box.addView(n, lpT()); box.addView(ph, lpT()); box.addView(pin, lpT());
        AlertDialog.Builder ab = new AlertDialog.Builder(this, dlgTheme()).setTitle("Salesman Login / Register").setView(box).setCancelable(!canCancel)
                .setPositiveButton("Login", null).setNeutralButton("Register", null);
        if (canCancel) ab.setNegativeButton("Cancel", null);
        AlertDialog d = ab.create();
        d.setOnShowListener(di -> {
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                if (db.loginSalesman(u.getText().toString(), pin.getText().toString()) > 0) { d.dismiss(); buildUi(); }
                else toast("Invalid login");
            });
            d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                if (u.getText().toString().trim().isEmpty() || n.getText().toString().trim().isEmpty() || pin.getText().length() < 4) { toast("Fill username, name & 4+ digit PIN"); return; }
                if (db.registerSalesman(u.getText().toString(), n.getText().toString(), ph.getText().toString(), pin.getText().toString()) > 0) {
                    db.loginSalesman(u.getText().toString(), pin.getText().toString()); d.dismiss(); buildUi();
                } else toast("Username exists");
            });
        });
        d.show();
    }

    private void buildUi() {
        ui = new UiKit(db.getThemeMode());
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(ui.bg); root.setFitsSystemWindows(true);

        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(dp(16), dp(12), dp(8), dp(8));
        LinearLayout titles = new LinearLayout(this); titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(ui.text(this, "Sales Tracker", 19f, ui.textPrimary, true));
        subTv = ui.text(this, db.getMeta(ShowroomDb.KEY_EXEC, "Sales Executive") + " • " + ui.themeKey.toUpperCase(Locale.US), 12f, ui.textSecondary, false);
        titles.addView(subTv);
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        FrameLayout more = new FrameLayout(this); more.addView(new UiKit.IconView(this, UiKit.IconView.ICON_MORE, ui.textPrimary, true), new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        more.setOnClickListener(this::menu); top.addView(more, UiKit.lp(dp(42), dp(42), 0, 0, 0, 0));
        root.addView(top);

        ScrollView sv = new ScrollView(this); sv.setFillViewport(true);
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(14), dp(10), dp(14), dp(20));
        sv.addView(content); root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout nav = new LinearLayout(this); nav.setBackgroundColor(ui.navBg); nav.setPadding(dp(2), dp(8), dp(2), dp(10));
        pills.clear(); icons.clear(); labels.clear();
        String[] tNames = {"Home", "Enquiries", "Customers", "Vehicles", "Records"};
        int[] tIcons = {UiKit.IconView.ICON_HOME, UiKit.IconView.ICON_CAL, UiKit.IconView.ICON_ENQ, UiKit.IconView.ICON_CHECK, UiKit.IconView.ICON_TABLE};
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout tab = new LinearLayout(this); tab.setOrientation(LinearLayout.VERTICAL); tab.setGravity(Gravity.CENTER);
            tab.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); activeTab = idx; render(); });
            FrameLayout pl = new FrameLayout(this); UiKit.IconView ic = new UiKit.IconView(this, tIcons[i], ui.textSecondary, i == activeTab);
            pl.addView(ic, new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
            TextView lb = ui.text(this, tNames[i], 10f, ui.textSecondary, true); lb.setSingleLine(true); lb.setEllipsize(TextUtils.TruncateAt.END); lb.setGravity(Gravity.CENTER);
            tab.addView(pl, UiKit.lp(dp(46), dp(28), 0, 0, 0, dp(2))); tab.addView(lb, new LinearLayout.LayoutParams(-1, -2));
            nav.addView(tab, new LinearLayout.LayoutParams(0, -2, 1f));
            pills.add(pl); icons.add(ic); labels.add(lb);
        }
        root.addView(nav); setContentView(root); render();
    }

    private void render() {
        subTv.setText(db.getMeta(ShowroomDb.KEY_EXEC, "Sales Executive") + " • " + ui.themeKey.toUpperCase(Locale.US));
        for (int i = 0; i < 5; i++) {
            boolean sel = i == activeTab;
            pills.get(i).setBackground(sel ? ui.roundRect(this, ui.navPill, 999f, 0, 0) : null);
            icons.get(i).setColor(sel ? ui.textPrimary : ui.textSecondary); labels.get(i).setTextColor(sel ? ui.textPrimary : ui.textSecondary);
        }
        content.removeAllViews();
        List<Enquiry> list = db.getAllEnquiries();
        if (activeTab == 0) {
            LinearLayout r1 = new LinearLayout(this); r1.addView(kpi(String.valueOf(list.size()), "My Enquiries"), wLp(0, dp(6))); r1.addView(kpi(String.valueOf(db.getAllCustomers().size()), "Customers"), wLp(dp(6), 0));
            content.addView(r1, UiKit.lp(-1, -2, 0, 0, 0, dp(12)));
            LinearLayout g1 = new LinearLayout(this); g1.addView(ui.filledPill(this, "+ Enquiry", v -> addEnquiry()), wLp(0, dp(6))); g1.addView(ui.outlinedPill(this, "+ Customer", v -> addCustomer()), wLp(dp(6), 0));
            LinearLayout g2 = new LinearLayout(this); g2.addView(ui.outlinedPill(this, "+ Vehicle", v -> addVehicle()), wLp(0, dp(6))); g2.addView(ui.outlinedPill(this, "Check Update", v -> UpdateChecker.checkForUpdate(this, db.getMeta(ShowroomDb.KEY_UPDATE_URL, UpdateChecker.DEFAULT_MANIFEST_URL), false)), wLp(dp(6), 0));
            content.addView(g1, UiKit.lp(-1, -2, 0, 0, 0, dp(8))); content.addView(g2, UiKit.lp(-1, -2, 0, 0, 0, dp(14)));
            for (Enquiry e : list) content.addView(enqCard(e), UiKit.lp(-1, -2, 0, 0, 0, dp(10)));
        } else if (activeTab == 1 || activeTab == 4) {
            if (activeTab == 4) {
                LinearLayout er = new LinearLayout(this);
                er.addView(ui.filledPill(this, "Export CSV", v -> { pendingExport = db.exportCsv(); saf("sales.csv", "text/csv"); }), wLp(0, dp(6)));
                er.addView(ui.outlinedPill(this, "Export TXT", v -> { pendingExport = db.exportTextReport(); saf("sales.txt", "text/plain"); }), wLp(dp(6), 0));
                content.addView(er, UiKit.lp(-1, -2, 0, 0, 0, dp(12)));
            }
            for (Enquiry e : list) content.addView(enqCard(e), UiKit.lp(-1, -2, 0, 0, 0, dp(10)));
        } else if (activeTab == 2) {
            content.addView(ui.filledPill(this, "+ Customer", v -> addCustomer()), UiKit.lp(-2, -2, 0, 0, 0, dp(12)));
            for (Customer c : db.getAllCustomers()) { LinearLayout card = ui.card(this, 14f); card.addView(ui.text(this, c.name, 15f, ui.textPrimary, true)); card.addView(ui.text(this, c.phone + " • " + c.city, 12f, ui.textSecondary, false)); content.addView(card, UiKit.lp(-1, -2, 0, 0, 0, dp(10))); }
        } else {
            content.addView(ui.filledPill(this, "+ Vehicle", v -> addVehicle()), UiKit.lp(-2, -2, 0, 0, 0, dp(12)));
            for (Vehicle v : db.getAllVehicles()) { LinearLayout card = ui.card(this, 14f); card.addView(ui.text(this, v.model + " " + v.variant, 15f, ui.textPrimary, true)); card.addView(ui.text(this, v.fuel + " • ₹" + v.price, 12f, ui.accentBlue, true)); content.addView(card, UiKit.lp(-1, -2, 0, 0, 0, dp(10))); }
        }
    }

    private LinearLayout enqCard(Enquiry e) {
        LinearLayout c = ui.card(this, 14f); c.addView(ui.text(this, e.code + " • " + e.name, 15f, ui.textPrimary, true));
        c.addView(ui.text(this, e.model + " • " + e.status + " • Next: " + UiKit.formatDate(e.nextFollowUpDate), 12f, ui.textSecondary, false));
        if (!e.remark.isEmpty()) c.addView(ui.text(this, e.remark, 12f, ui.accentBlue, false)); return c;
    }

    private LinearLayout kpi(String n, String l) { LinearLayout c = ui.card(this, 14f); c.addView(ui.text(this, n, 24f, ui.textPrimary, true)); c.addView(ui.text(this, l, 12f, ui.textSecondary, false)); return c; }

    private void addEnquiry() {
        LinearLayout f = new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); int p = dp(16); f.setPadding(p, p, p, p);
        EditText nm = inp("Name *", ""), ph = inp("Phone *", ""), md = inp("Model *", ""), rm = inp("Remark", "");
        Spinner sp = new Spinner(this); sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, STATUS_LIST));
        String[] nxt = {UiKit.addDaysIso(UiKit.todayIso(), 2)};
        TextView dbBtn = ui.outlinedPill(this, "Next: " + UiKit.formatDate(nxt[0]), v -> {
            Calendar c = UiKit.parseIso(nxt[0]);
            new DatePickerDialog(this, dlgTheme(), (dv, y, m, d) -> { nxt[0] = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d); dbBtn.setText("Next: " + UiKit.formatDate(nxt[0])); }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });
        f.addView(nm); f.addView(ph, lpT()); f.addView(md, lpT()); f.addView(sp, lpT()); f.addView(dbBtn, lpT()); f.addView(rm, lpT());
        new AlertDialog.Builder(this, dlgTheme()).setTitle("New Enquiry").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
            if (nm.getText().toString().trim().isEmpty() || md.getText().toString().trim().isEmpty()) { toast("Enter name & model"); return; }
            Enquiry e = new Enquiry(); e.name = nm.getText().toString().trim(); e.phone = ph.getText().toString().trim(); e.model = md.getText().toString().trim();
            e.status = STATUS_LIST[sp.getSelectedItemPosition()]; e.remark = rm.getText().toString().trim(); e.followUpDate = UiKit.todayIso(); e.nextFollowUpDate = nxt[0];
            db.insertEnquiry(e); render();
        }).show();
    }

    private void addCustomer() {
        LinearLayout f = new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); int p = dp(16); f.setPadding(p, p, p, p);
        EditText nm = inp("Name *", ""), ph = inp("Phone", ""), ct = inp("City", ""); f.addView(nm); f.addView(ph, lpT()); f.addView(ct, lpT());
        new AlertDialog.Builder(this, dlgTheme()).setTitle("Add Customer").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
            if (nm.getText().toString().trim().isEmpty()) return;
            Customer c = new Customer(); c.name = nm.getText().toString().trim(); c.phone = ph.getText().toString().trim(); c.city = ct.getText().toString().trim();
            db.insertCustomer(c); render();
        }).show();
    }

    private void addVehicle() {
        LinearLayout f = new LinearLayout(this); f.setOrientation(LinearLayout.VERTICAL); int p = dp(16); f.setPadding(p, p, p, p);
        EditText md = inp("Model *", ""), vr = inp("Variant", ""), pr = inp("Price", "1500000"); pr.setInputType(InputType.TYPE_CLASS_NUMBER);
        Spinner sp = new Spinner(this); sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, FUEL_LIST));
        f.addView(md); f.addView(vr, lpT()); f.addView(sp, lpT()); f.addView(pr, lpT());
        new AlertDialog.Builder(this, dlgTheme()).setTitle("Add Vehicle").setView(f).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
            if (md.getText().toString().trim().isEmpty()) return;
            Vehicle v = new Vehicle(); v.model = md.getText().toString().trim(); v.variant = vr.getText().toString().trim(); v.fuel = FUEL_LIST[sp.getSelectedItemPosition()];
            try { v.price = Long.parseLong(pr.getText().toString().trim()); } catch (Exception ignored) {} v.status = "Available"; db.insertVehicle(v); render();
        }).show();
    }

    private void menu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, 1, 0, "Theme (4 Options)"); pm.getMenu().add(0, 2, 1, "Switch Account"); pm.getMenu().add(0, 3, 2, "Logout");
        pm.setOnMenuItemClickListener(it -> {
            if (it.getItemId() == 1) {
                String[] keys = {"dark", "light", "emerald", "amber"}, names = {"Obsidian Dark", "Daylight Slate", "Racing Emerald", "Titanium Amber"};
                new AlertDialog.Builder(this, dlgTheme()).setTitle("Theme").setItems(names, (d, w) -> { db.setMeta(ShowroomDb.KEY_THEME, keys[w]); buildUi(); }).show();
            } else if (it.getItemId() == 2) showAuth(true);
            else { db.logoutSalesman(); showAuth(false); }
            return true;
        }); pm.show();
    }

    private void saf(String name, String mime) { Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType(mime); i.putExtra(Intent.EXTRA_TITLE, name); startActivityForResult(i, 901); }
    @Override protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (res == RESULT_OK && d != null && d.getData() != null && pendingExport != null) {
            try (OutputStream os = getContentResolver().openOutputStream(d.getData())) { if (os != null) os.write(pendingExport.getBytes(StandardCharsets.UTF_8)); toast("Exported"); } catch (Exception ignored) {}
            pendingExport = null;
        }
    }

    private EditText inp(String h, String v) { EditText e = new EditText(this); e.setHint(h); e.setText(v); e.setHintTextColor(ui.textSecondary); e.setTextColor(ui.textPrimary); int p = dp(10); e.setPadding(p, p, p, p); e.setBackground(ui.roundRect(this, ui.surfaceAlt, 10f, ui.border, 1f)); return e; }
    private LinearLayout.LayoutParams lpT() { return UiKit.lp(-1, -2, 0, dp(8), 0, 0); }
    private LinearLayout.LayoutParams wLp(int l, int r) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f); p.setMargins(l, 0, r, 0); return p; }
    private int dlgTheme() { return ui.dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert; }
    private int dp(float v) { return UiKit.dp(this, v); }
    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
}
