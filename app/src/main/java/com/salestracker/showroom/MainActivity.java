package com.salestracker.showroom;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int TAB_HOME = 0;
    private static final int TAB_ENQUIRIES = 1;
    private static final int TAB_FOLLOWUPS = 2;
    private static final int TAB_PENDING = 3;
    private static final int TAB_RECORDS = 4;

    private static final int REQ_EXPORT_FILE = 2001;
    private static final int REQ_IMPORT_FILE = 2002;
    private static final int MAX_IO_BYTES = 5 * 1024 * 1024;

    private static final String[] STATUS_LIST = {"Hot", "Warm", "Cold", "Booked", "Delivered", "Lost"};
    private static final String[] SOURCE_LIST = {"Walk-in", "Phone Call", "Referral", "Showroom Event", "Website", "Existing Customer"};
    private static final String[] FINANCE_LIST = {"Finance", "Cash", "Exchange + Finance", "Undecided"};
    private static final String[] CURRENCY_LIST = {"\u20B9", "SAR ", "AED ", "$"};

    private ShowroomDb db;
    private UiKit ui;

    private LinearLayout rootLayout;
    private LinearLayout topBar;
    private TextView titleTv;
    private TextView subTv;
    private UiKit.IconView refreshIcon;
    private UiKit.IconView moreIcon;
    private ScrollView mainScroll;
    private LinearLayout contentContainer;
    private LinearLayout bottomNav;

    private int activeTab = TAB_HOME;
    private String enqFilter = "All";
    private String enqSort = "next_asc";
    private String fuFilter = "due";
    private String pendingFilter = "td_pending";

    private String pendingExportContent = null;
    private OnBackInvokedCallback backCallback = null;
    private boolean backCallbackRegistered = false;

    private final List<NavTabRefs> navRefs = new ArrayList<>();

    private static class NavTabRefs {
        LinearLayout root;
        FrameLayout pill;
        UiKit.IconView icon;
        TextView label;
        int iconType;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new ShowroomDb(this);
        db.ensureInitialSeed();
        ui = new UiKit(db.isDarkMode());

        if (savedInstanceState != null) {
            activeTab = savedInstanceState.getInt("activeTab", TAB_HOME);
            enqFilter = savedInstanceState.getString("enqFilter", "All");
            fuFilter = savedInstanceState.getString("fuFilter", "due");
            pendingFilter = savedInstanceState.getString("pendingFilter", "td_pending");
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback = () -> {
                if (activeTab != TAB_HOME) {
                    switchTab(TAB_HOME);
                }
            };
        }

        buildShellAndRender();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("activeTab", activeTab);
        outState.putString("enqFilter", enqFilter);
        outState.putString("fuFilter", fuFilter);
        outState.putString("pendingFilter", pendingFilter);
    }

    private void buildShellAndRender() {
        ui = new UiKit(db.isDarkMode());

        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(ui.bg);

        // Edge-to-edge WindowInsets handling (mandatory on Android 15/16 API 35/36)
        rootLayout.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars()
                                | WindowInsets.Type.displayCutout()
                                | WindowInsets.Type.ime()
                );
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return WindowInsets.CONSUMED;
            } else {
                v.setPadding(
                        insets.getSystemWindowInsetLeft(),
                        insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(),
                        insets.getSystemWindowInsetBottom()
                );
                return insets.consumeSystemWindowInsets();
            }
        });

        applySystemBarAppearance(!ui.dark);

        // --- Top App Bar (mirrors Safety-PRO / 50669.jpg) ---
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(ui.bg);
        topBar.setPadding(dp(18), dp(12), dp(10), dp(10));

        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(LinearLayout.VERTICAL);
        titleTv = ui.text(this, "", 20f, ui.textPrimary, true);
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        subTv = ui.text(this, "", 12.5f, ui.textSecondary, false);
        subTv.setSingleLine(true);
        subTv.setEllipsize(TextUtils.TruncateAt.END);
        titleWrap.addView(titleTv);
        titleWrap.addView(subTv, UiKit.lp(-2, -2, 0, dp(1), 0, 0));

        LinearLayout.LayoutParams twLp = new LinearLayout.LayoutParams(0, -2, 1f);
        topBar.addView(titleWrap, twLp);

        // Refresh button (no search icon!)
        FrameLayout refreshBtn = new FrameLayout(this);
        refreshBtn.setBackground(ui.rippleRound(this, Color.TRANSPARENT, 999f, 0, 0));
        refreshIcon = new UiKit.IconView(this, UiKit.IconView.ICON_REFRESH, ui.textPrimary, false);
        FrameLayout.LayoutParams icLp = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER);
        refreshBtn.addView(refreshIcon, icLp);
        refreshBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            renderCurrentTab();
            toast("Data refreshed");
        });
        topBar.addView(refreshBtn, UiKit.lp(dp(42), dp(42), 0, 0, dp(2), 0));

        // 3-dot Overflow Menu button
        FrameLayout moreBtn = new FrameLayout(this);
        moreBtn.setBackground(ui.rippleRound(this, Color.TRANSPARENT, 999f, 0, 0));
        moreIcon = new UiKit.IconView(this, UiKit.IconView.ICON_MORE, ui.textPrimary, true);
        moreBtn.addView(moreIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        moreBtn.setOnClickListener(this::showOverflowMenu);
        topBar.addView(moreBtn, UiKit.lp(dp(42), dp(42), 0, 0, 0, 0));

        rootLayout.addView(topBar, new LinearLayout.LayoutParams(-1, -2));

        // Subtle divider below header
        View topDiv = new View(this);
        topDiv.setBackgroundColor(ui.border);
        rootLayout.addView(topDiv, new LinearLayout.LayoutParams(-1, Math.max(1, dp(0.6f))));

        // --- Scrollable Main Content ---
        mainScroll = new ScrollView(this);
        mainScroll.setFillViewport(true);
        mainScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(16), dp(14), dp(16), dp(24));
        mainScroll.addView(contentContainer, new FrameLayout.LayoutParams(-1, -2));
        rootLayout.addView(mainScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        // --- Bottom Navigation Bar (5 Tabs mirroring Safety-PRO / 50669.jpg) ---
        View navDiv = new View(this);
        navDiv.setBackgroundColor(ui.border);
        rootLayout.addView(navDiv, new LinearLayout.LayoutParams(-1, Math.max(1, dp(0.6f))));

        bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setGravity(Gravity.CENTER_VERTICAL);
        bottomNav.setBackgroundColor(ui.navBg);
        bottomNav.setPadding(dp(4), dp(8), dp(4), dp(10));
        navRefs.clear();

        String[] labels = {"Home", "Enquiries", "Follow-Ups", "Pending", "Records"};
        int[] icons = {
                UiKit.IconView.ICON_HOME,
                UiKit.IconView.ICON_ENQ,
                UiKit.IconView.ICON_CAL,
                UiKit.IconView.ICON_CHECK,
                UiKit.IconView.ICON_TABLE
        };

        for (int i = 0; i < 5; i++) {
            final int tabIdx = i;
            NavTabRefs ref = new NavTabRefs();
            ref.iconType = icons[i];
            ref.root = new LinearLayout(this);
            ref.root.setOrientation(LinearLayout.VERTICAL);
            ref.root.setGravity(Gravity.CENTER_HORIZONTAL);
            ref.root.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                switchTab(tabIdx);
            });

            ref.pill = new FrameLayout(this);
            ref.icon = new UiKit.IconView(this, icons[i], ui.textSecondary, i == activeTab);
            ref.pill.addView(ref.icon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
            ref.root.addView(ref.pill, UiKit.lp(dp(56), dp(30), 0, 0, 0, dp(4)));

            ref.label = ui.text(this, labels[i], 11.2f, ui.textSecondary, true);
            ref.label.setSingleLine(true);
            ref.root.addView(ref.label);

            navRefs.add(ref);
            bottomNav.addView(ref.root, new LinearLayout.LayoutParams(0, -2, 1f));
        }

        rootLayout.addView(bottomNav, new LinearLayout.LayoutParams(-1, -2));

        setContentView(rootLayout);
        rootLayout.requestApplyInsets();

        updateHeaderAndNav();
        renderCurrentTab();
        updateBackRegistration();
    }

    private void switchTab(int tab) {
        activeTab = tab;
        updateHeaderAndNav();
        renderCurrentTab();
        mainScroll.post(() -> mainScroll.scrollTo(0, 0));
        updateBackRegistration();
    }

    private void updateHeaderAndNav() {
        String showroom = db.getMeta(ShowroomDb.KEY_SHOWROOM, "Sales Tracker");
        String exec = db.getMeta(ShowroomDb.KEY_EXEC, "Sales Executive");
        String code = db.getMeta(ShowroomDb.KEY_CODE, "ST01");

        if (activeTab == TAB_HOME) {
            titleTv.setText(showroom);
            subTv.setText(exec + " \u2022 " + code);
        } else if (activeTab == TAB_ENQUIRIES) {
            titleTv.setText("Enquiries");
            subTv.setText("All showroom leads \u2022 " + code);
        } else if (activeTab == TAB_FOLLOWUPS) {
            titleTv.setText("Follow-Ups");
            subTv.setText("Due, overdue & upcoming schedule");
        } else if (activeTab == TAB_PENDING) {
            titleTv.setText("Pending Checks");
            subTv.setText("Test Drive & Home / F2F Meet");
        } else {
            titleTv.setText("Records");
            subTv.setText("Column table & offline backup");
        }

        for (int i = 0; i < navRefs.size(); i++) {
            NavTabRefs r = navRefs.get(i);
            boolean sel = (i == activeTab);
            r.pill.setBackground(sel ? ui.roundRect(this, ui.navPill, 999f, 0, 0) : null);
            r.icon.setColor(sel ? ui.textPrimary : ui.textSecondary);
            r.label.setTextColor(sel ? ui.textPrimary : ui.textSecondary);
        }
    }

    private void renderCurrentTab() {
        contentContainer.removeAllViews();
        List<Enquiry> all = db.getAllEnquiries();

        if (activeTab == TAB_HOME) {
            renderHome(all);
        } else if (activeTab == TAB_ENQUIRIES) {
            renderEnquiries(all);
        } else if (activeTab == TAB_FOLLOWUPS) {
            renderFollowUps(all);
        } else if (activeTab == TAB_PENDING) {
            renderPending(all);
        } else {
            renderRecords(all);
        }
    }

    /* =====================================================================
       TAB 0: HOME — Direct Match to Safety-PRO / 50669.jpg Layout Style
       ===================================================================== */
    private void renderHome(List<Enquiry> all) {
        int total = all.size();
        int overdue = 0, dueToday = 0, tdYes = 0, f2fYes = 0;
        List<Enquiry> priority = new ArrayList<>();
        for (Enquiry e : all) {
            String dk = UiKit.dueKind(e);
            if ("overdue".equals(dk)) { overdue++; priority.add(e); }
            else if ("today".equals(dk)) { dueToday++; priority.add(e); }
            if (e.testDrive) tdYes++;
            if (e.homeMeet) f2fYes++;
        }
        sortByNextDate(priority);

        // 1. Top Showroom Code Banner Card (like "Company Code / LN8L29 / Copy")
        LinearLayout heroCard = ui.card(this, 18f);
        LinearLayout heroRow = new LinearLayout(this);
        heroRow.setOrientation(LinearLayout.HORIZONTAL);
        heroRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout heroLeft = new LinearLayout(this);
        heroLeft.setOrientation(LinearLayout.VERTICAL);
        String code = db.getMeta(ShowroomDb.KEY_CODE, "ST01");
        heroLeft.addView(ui.text(this, "Showroom Code (share summary)", 12.5f, ui.textSecondary, false));
        TextView bigCode = ui.text(this, code, 28f, ui.textPrimary, true);
        bigCode.setLetterSpacing(0.06f);
        heroLeft.addView(bigCode, UiKit.lp(-2, -2, 0, dp(4), 0, 0));
        heroRow.addView(heroLeft, new LinearLayout.LayoutParams(0, -2, 1f));

        final int fTotal = total, fDue = overdue + dueToday, fTd = tdYes, fF2f = f2fYes;
        TextView copyBtn = ui.outlinedPill(this, "Copy", v -> {
            String summary = db.getMeta(ShowroomDb.KEY_SHOWROOM, "Sales Tracker")
                    + " (" + code + ")\nExecutive: " + db.getMeta(ShowroomDb.KEY_EXEC, "Sales Executive")
                    + "\nTotal Enquiries: " + fTotal
                    + "\nDue / Overdue: " + fDue
                    + "\nTest Drive Done: " + fTd
                    + "\nHome / F2F Done: " + fF2f;
            copyToClipboard("Sales Tracker Summary", summary);
            toast("Summary copied");
        });
        heroRow.addView(copyBtn, UiKit.lp(-2, -2, dp(10), 0, 0, 0));
        heroCard.addView(heroRow);
        contentContainer.addView(heroCard, UiKit.lp(-1, -2, 0, 0, 0, dp(14)));

        // 2. 2x2 KPI Stat Grid (like Active Team / Vehicles / Documents / Pending Leaves)
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(kpiCard(String.valueOf(total), "Total Enquiries", v -> switchTab(TAB_ENQUIRIES)),
                weightLp(0, dp(6)));
        row1.addView(kpiCard(String.valueOf(overdue + dueToday), "Due / Overdue", v -> {
            fuFilter = "due";
            switchTab(TAB_FOLLOWUPS);
        }), weightLp(dp(6), 0));
        contentContainer.addView(row1, UiKit.lp(-1, -2, 0, 0, 0, dp(12)));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.addView(kpiCard(String.valueOf(tdYes), "Test Drive (Yes)", v -> {
            pendingFilter = "td_pending";
            switchTab(TAB_PENDING);
        }), weightLp(0, dp(6)));
        row2.addView(kpiCard(String.valueOf(f2fYes), "Home / F2F (Yes)", v -> {
            pendingFilter = "f2f_pending";
            switchTab(TAB_PENDING);
        }), weightLp(dp(6), 0));
        contentContainer.addView(row2, UiKit.lp(-1, -2, 0, 0, 0, dp(16)));

        // 3. Horizontal Action Pill Row (exact "+ Team" filled pill + outlined pills style!)
        HorizontalScrollView hScroll = new HorizontalScrollView(this);
        hScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout pillRow = new LinearLayout(this);
        pillRow.setOrientation(LinearLayout.HORIZONTAL);

        pillRow.addView(ui.filledPill(this, "+ Enquiry", v -> showEnquiryDialog(null)),
                UiKit.lp(-2, -2, 0, 0, dp(10), 0));
        pillRow.addView(ui.outlinedPill(this, "+ Follow-Up", v -> showPickForLogDialog(all)),
                UiKit.lp(-2, -2, 0, 0, dp(10), 0));
        pillRow.addView(ui.outlinedPill(this, "EMI Calc", v -> showEmiDialog()),
                UiKit.lp(-2, -2, 0, 0, dp(10), 0));
        pillRow.addView(ui.outlinedPill(this, "Export CSV", v -> startExport("sales-tracker-" + UiKit.todayIso() + ".csv", "text/csv", db.exportCsv())),
                UiKit.lp(-2, -2, 0, 0, dp(10), 0));
        pillRow.addView(ui.outlinedPill(this, "Records", v -> switchTab(TAB_RECORDS)),
                UiKit.lp(-2, -2, 0, 0, 0, 0));

        hScroll.addView(pillRow);
        contentContainer.addView(hScroll, UiKit.lp(-1, -2, 0, 0, 0, dp(20)));

        // 4. Priority Follow-Ups Section (Overdue & Due Today)
        LinearLayout secHead = new LinearLayout(this);
        secHead.setOrientation(LinearLayout.HORIZONTAL);
        secHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView secTitle = ui.text(this, "Priority Follow-Ups (" + priority.size() + ")", 15f, ui.textPrimary, true);
        secHead.addView(secTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView seeAll = ui.text(this, "View all", 12.5f, ui.accentBlue, true);
        seeAll.setPadding(dp(8), dp(4), dp(4), dp(4));
        seeAll.setOnClickListener(v -> { fuFilter = "due"; switchTab(TAB_FOLLOWUPS); });
        secHead.addView(seeAll);
        contentContainer.addView(secHead, UiKit.lp(-1, -2, dp(2), 0, dp(2), dp(10)));

        if (priority.isEmpty()) {
            LinearLayout empty = ui.card(this, 18f);
            empty.addView(ui.text(this, "All caught up for today", 15f, ui.textPrimary, true));
            empty.addView(ui.text(this, "No overdue or today follow-ups pending. Tap + Enquiry to add a showroom lead.", 12.5f, ui.textSecondary, false),
                    UiKit.lp(-1, -2, 0, dp(4), 0, 0));
            contentContainer.addView(empty);
        } else {
            int limit = Math.min(priority.size(), 6);
            for (int i = 0; i < limit; i++) {
                contentContainer.addView(buildEnquiryCard(priority.get(i)),
                        UiKit.lp(-1, -2, 0, 0, 0, dp(12)));
            }
        }
    }

    private LinearLayout kpiCard(String number, String label, View.OnClickListener onClick) {
        LinearLayout c = ui.card(this, 16f);
        c.setBackground(ui.rippleRound(this, ui.card, 16f, ui.border, 0.8f));
        c.setOnClickListener(onClick);
        TextView numTv = ui.text(this, number, 26f, ui.textPrimary, true);
        TextView lblTv = ui.text(this, label, 12.5f, ui.textSecondary, false);
        c.addView(numTv);
        c.addView(lblTv, UiKit.lp(-2, -2, 0, dp(4), 0, 0));
        return c;
    }

    private LinearLayout.LayoutParams weightLp(int leftMargin, int rightMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(leftMargin, 0, rightMargin, 0);
        return p;
    }

    /* =====================================================================
       TAB 1: ENQUIRIES — Full Showroom Lead Cards (Zero Search!)
       ===================================================================== */
    private void renderEnquiries(List<Enquiry> all) {
        // Status filter chips (tap-only, no search)
        HorizontalScrollView hScroll = new HorizontalScrollView(this);
        hScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] filters = {"All", "Hot", "Warm", "Cold", "Booked", "Delivered", "Lost"};
        for (String f : filters) {
            final String fVal = f;
            boolean active = f.equals(enqFilter);
            TextView chip = active
                    ? ui.filledPill(this, f, v -> { enqFilter = fVal; renderCurrentTab(); })
                    : ui.outlinedPill(this, f, v -> { enqFilter = fVal; renderCurrentTab(); });
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            chipRow.addView(chip, UiKit.lp(-2, -2, 0, 0, dp(8), 0));
        }
        hScroll.addView(chipRow);
        contentContainer.addView(hScroll, UiKit.lp(-1, -2, 0, 0, 0, dp(12)));

        // Action row: + Enquiry & Sort cycle
        LinearLayout actBar = new LinearLayout(this);
        actBar.setOrientation(LinearLayout.HORIZONTAL);
        actBar.setGravity(Gravity.CENTER_VERTICAL);
        actBar.addView(ui.filledPill(this, "+ Enquiry", v -> showEnquiryDialog(null)),
                UiKit.lp(-2, -2, 0, 0, dp(10), 0));
        actBar.addView(ui.outlinedPill(this, "Sort: " + sortLabel(enqSort), v -> {
            if ("next_asc".equals(enqSort)) enqSort = "fu_desc";
            else if ("fu_desc".equals(enqSort)) enqSort = "status";
            else if ("status".equals(enqSort)) enqSort = "name";
            else enqSort = "next_asc";
            renderCurrentTab();
        }));
        contentContainer.addView(actBar, UiKit.lp(-1, -2, 0, 0, 0, dp(14)));

        List<Enquiry> filtered = new ArrayList<>();
        for (Enquiry e : all) {
            if ("All".equals(enqFilter) || fEquals(e.status, enqFilter)) {
                filtered.add(e);
            }
        }
        sortList(filtered, enqSort);

        contentContainer.addView(ui.text(this, "Showing " + filtered.size() + " of " + all.size() + " enquiries",
                12f, ui.textSecondary, false), UiKit.lp(-1, -2, dp(2), 0, 0, dp(8)));

        if (filtered.isEmpty()) {
            showEmptyCard("No enquiries in this status", "Tap + Enquiry to add a new car showroom customer.");
            return;
        }
        for (Enquiry e : filtered) {
            contentContainer.addView(buildEnquiryCard(e), UiKit.lp(-1, -2, 0, 0, 0, dp(12)));
        }
    }

    /* =====================================================================
       TAB 2: FOLLOW-UPS — Priority Due / Overdue / Today / Upcoming
       ===================================================================== */
    private void renderFollowUps(List<Enquiry> all) {
        String[][] defs = {
                {"due", "Due & Overdue"},
                {"overdue", "Overdue"},
                {"today", "Today"},
                {"upcoming", "Upcoming"},
                {"all", "All"}
        };
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] d : defs) {
            final String fid = d[0];
            boolean act = fid.equals(fuFilter);
            TextView chip = act
                    ? ui.filledPill(this, d[1], v -> { fuFilter = fid; renderCurrentTab(); })
                    : ui.outlinedPill(this, d[1], v -> { fuFilter = fid; renderCurrentTab(); });
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            row.addView(chip, UiKit.lp(-2, -2, 0, 0, dp(8), 0));
        }
        hs.addView(row);
        contentContainer.addView(hs, UiKit.lp(-1, -2, 0, 0, 0, dp(14)));

        List<Enquiry> list = new ArrayList<>();
        for (Enquiry e : all) {
            String dk = UiKit.dueKind(e);
            if ("due".equals(fuFilter) && ("overdue".equals(dk) || "today".equals(dk))) list.add(e);
            else if ("overdue".equals(fuFilter) && "overdue".equals(dk)) list.add(e);
            else if ("today".equals(fuFilter) && "today".equals(dk)) list.add(e);
            else if ("upcoming".equals(fuFilter) && "upcoming".equals(dk)) list.add(e);
            else if ("all".equals(fuFilter)) list.add(e);
        }
        sortByNextDate(list);

        if (list.isEmpty()) {
            showEmptyCard("No follow-ups here", "Switch filter tab or log a new follow-up date.");
            return;
        }
        for (Enquiry e : list) {
            contentContainer.addView(buildEnquiryCard(e), UiKit.lp(-1, -2, 0, 0, 0, dp(12)));
        }
    }

    /* =====================================================================
       TAB 3: PENDING — Test Drive & Home / F2F Meet Yes/No Checklists
       ===================================================================== */
    private void renderPending(List<Enquiry> all) {
        int tdOpen = 0, f2fOpen = 0;
        for (Enquiry e : all) {
            if (!"closed".equals(UiKit.dueKind(e))) {
                if (!e.testDrive) tdOpen++;
                if (!e.homeMeet) f2fOpen++;
            }
        }
        LinearLayout sum = new LinearLayout(this);
        sum.setOrientation(LinearLayout.HORIZONTAL);
        sum.addView(kpiCard(String.valueOf(tdOpen), "TD Pending", v -> { pendingFilter = "td_pending"; renderCurrentTab(); }),
                weightLp(0, dp(6)));
        sum.addView(kpiCard(String.valueOf(f2fOpen), "F2F Pending", v -> { pendingFilter = "f2f_pending"; renderCurrentTab(); }),
                weightLp(dp(6), 0));
        contentContainer.addView(sum, UiKit.lp(-1, -2, 0, 0, 0, dp(14)));

        String[][] defs = {
                {"td_pending", "TD Pending"},
                {"td_done", "TD Done"},
                {"f2f_pending", "F2F Pending"},
                {"f2f_done", "F2F Done"}
        };
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] d : defs) {
            final String pid = d[0];
            boolean act = pid.equals(pendingFilter);
            TextView chip = act
                    ? ui.filledPill(this, d[1], v -> { pendingFilter = pid; renderCurrentTab(); })
                    : ui.outlinedPill(this, d[1], v -> { pendingFilter = pid; renderCurrentTab(); });
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            row.addView(chip, UiKit.lp(-2, -2, 0, 0, dp(8), 0));
        }
        hs.addView(row);
        contentContainer.addView(hs, UiKit.lp(-1, -2, 0, 0, 0, dp(14)));

        List<Enquiry> list = new ArrayList<>();
        for (Enquiry e : all) {
            boolean closed = "closed".equals(UiKit.dueKind(e));
            if ("td_pending".equals(pendingFilter) && !e.testDrive && !closed) list.add(e);
            else if ("td_done".equals(pendingFilter) && e.testDrive) list.add(e);
            else if ("f2f_pending".equals(pendingFilter) && !e.homeMeet && !closed) list.add(e);
            else if ("f2f_done".equals(pendingFilter) && e.homeMeet) list.add(e);
        }
        sortByNextDate(list);

        if (list.isEmpty()) {
            showEmptyCard("Checklist clear!", "Tap any Yes / No switch on Enquiries to update status.");
            return;
        }
        for (Enquiry e : list) {
            contentContainer.addView(buildEnquiryCard(e), UiKit.lp(-1, -2, 0, 0, 0, dp(12)));
        }
    }

    /* =====================================================================
       TAB 4: RECORDS — Scrollable Column Table (Voice Note Column View!)
       ===================================================================== */
    private void renderRecords(List<Enquiry> all) {
        HorizontalScrollView actScroll = new HorizontalScrollView(this);
        actScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        actRow.addView(ui.filledPill(this, "Export CSV", v -> startExport("sales-tracker-" + UiKit.todayIso() + ".csv", "text/csv", db.exportCsv())),
                UiKit.lp(-2, -2, 0, 0, dp(8), 0));
        actRow.addView(ui.outlinedPill(this, "Backup JSON", v -> startExport("sales-tracker-backup-" + UiKit.todayIso() + ".json", "application/json", db.exportJson())),
                UiKit.lp(-2, -2, 0, 0, dp(8), 0));
        actRow.addView(ui.outlinedPill(this, "Restore JSON", v -> startImport()),
                UiKit.lp(-2, -2, 0, 0, dp(8), 0));
        actRow.addView(ui.outlinedPill(this, "EMI Calc", v -> showEmiDialog()));
        actScroll.addView(actRow);
        contentContainer.addView(actScroll, UiKit.lp(-1, -2, 0, 0, 0, dp(14)));

        LinearLayout tblCard = ui.card(this, 0f);
        HorizontalScrollView hScroll = new HorizontalScrollView(this);
        LinearLayout table = new LinearLayout(this);
        table.setOrientation(LinearLayout.VERTICAL);

        int[] widths = {dp(170), dp(104), dp(200), dp(112), dp(102), dp(104), dp(118)};
        String[] headers = {"Enquiry", "Follow-up Date", "Status / Remark", "Next Follow-up", "Test Drive", "Home / F2F", "Actions"};

        LinearLayout hRow = new LinearLayout(this);
        hRow.setOrientation(LinearLayout.HORIZONTAL);
        hRow.setBackgroundColor(ui.surfaceAlt);
        hRow.setPadding(dp(8), dp(11), dp(8), dp(11));
        for (int i = 0; i < headers.length; i++) {
            TextView th = ui.text(this, headers[i], 11f, ui.textSecondary, true);
            th.setPadding(dp(6), 0, dp(6), 0);
            hRow.addView(th, new LinearLayout.LayoutParams(widths[i], -2));
        }
        table.addView(hRow);

        List<Enquiry> rows = new ArrayList<>(all);
        sortByNextDate(rows);

        if (rows.isEmpty()) {
            TextView emp = ui.text(this, "No records yet. Tap + Enquiry on Home or Enquiries.", 13f, ui.textSecondary, false);
            emp.setPadding(dp(16), dp(24), dp(16), dp(24));
            table.addView(emp);
        } else {
            for (int r = 0; r < rows.size(); r++) {
                final Enquiry e = rows.get(r);
                View line = new View(this);
                line.setBackgroundColor(ui.border);
                table.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(0.6f))));

                LinearLayout dRow = new LinearLayout(this);
                dRow.setOrientation(LinearLayout.HORIZONTAL);
                dRow.setGravity(Gravity.CENTER_VERTICAL);
                dRow.setPadding(dp(8), dp(10), dp(8), dp(10));

                // Col 0: Enquiry
                LinearLayout c0 = new LinearLayout(this);
                c0.setOrientation(LinearLayout.VERTICAL);
                c0.setPadding(dp(6), 0, dp(6), 0);
                c0.addView(ui.text(this, e.name, 12.5f, ui.textPrimary, true));
                c0.addView(ui.text(this, e.code + " \u2022 " + e.model, 10.5f, ui.textSecondary, false));
                c0.addView(ui.text(this, e.phone, 10.5f, ui.textSecondary, false));
                dRow.addView(c0, new LinearLayout.LayoutParams(widths[0], -2));

                // Col 1: Follow-up Date
                TextView c1 = ui.text(this, UiKit.formatDate(e.followUpDate), 11.5f, ui.textPrimary, false);
                c1.setPadding(dp(6), 0, dp(6), 0);
                dRow.addView(c1, new LinearLayout.LayoutParams(widths[1], -2));

                // Col 2: Current Status / Remark
                LinearLayout c2 = new LinearLayout(this);
                c2.setOrientation(LinearLayout.VERTICAL);
                c2.setPadding(dp(6), 0, dp(6), 0);
                int[] sc = ui.statusColors(e.status);
                c2.addView(ui.badge(this, e.status, sc[0], sc[1]), UiKit.lp(-2, -2, 0, 0, 0, dp(4)));
                c2.addView(ui.text(this, e.remark.isEmpty() ? "-" : e.remark, 11f, ui.textPrimary, false));
                dRow.addView(c2, new LinearLayout.LayoutParams(widths[2], -2));

                // Col 3: Next Follow-up Date
                String dk = UiKit.dueKind(e);
                int nBg = "overdue".equals(dk) ? ui.errBg : "today".equals(dk) ? ui.infoBg : ui.surfaceAlt;
                int nFg = "overdue".equals(dk) ? ui.errFg : "today".equals(dk) ? ui.accentBlue : ui.textSecondary;
                FrameLayout c3 = new FrameLayout(this);
                c3.setPadding(dp(6), 0, dp(6), 0);
                c3.addView(ui.badge(this, UiKit.formatDate(e.nextFollowUpDate), nBg, nFg), new FrameLayout.LayoutParams(-2, -2));
                dRow.addView(c3, new LinearLayout.LayoutParams(widths[3], -2));

                // Col 4: Test Drive Yes/No Toggle
                dRow.addView(miniYnSwitch(e.testDrive, val -> {
                    db.updateToggle(e.id, true, val);
                    renderCurrentTab();
                    toast("Test Drive: " + (val ? "Yes" : "No"));
                }), new LinearLayout.LayoutParams(widths[4], -2));

                // Col 5: Home/F2F Yes/No Toggle
                dRow.addView(miniYnSwitch(e.homeMeet, val -> {
                    db.updateToggle(e.id, false, val);
                    renderCurrentTab();
                    toast("Home / F2F Meet: " + (val ? "Yes" : "No"));
                }), new LinearLayout.LayoutParams(widths[5], -2));

                // Col 6: Quick Actions
                LinearLayout c6 = new LinearLayout(this);
                c6.setOrientation(LinearLayout.HORIZONTAL);
                c6.setPadding(dp(4), 0, dp(4), 0);
                c6.addView(smallBtn("Log", ui.infoBg, ui.accentBlue, v -> showQuickLogDialog(e)),
                        UiKit.lp(-2, -2, 0, 0, dp(6), 0));
                c6.addView(smallBtn("Edit", ui.surfaceAlt, ui.textPrimary, v -> showEnquiryDialog(e)));
                dRow.addView(c6, new LinearLayout.LayoutParams(widths[6], -2));

                table.addView(dRow);
            }
        }

        hScroll.addView(table);
        tblCard.addView(hScroll);
        contentContainer.addView(tblCard);
        contentContainer.addView(ui.text(this, "Swipe table left/right to see all columns. 100% offline SQLite storage.",
                11.5f, ui.textSecondary, false), UiKit.lp(-1, -2, dp(4), dp(8), 0, 0));
    }

    /* =====================================================================
       REUSABLE ENQUIRY CARD (Exact Dark Material 3 Tonal Look)
       ===================================================================== */
    private LinearLayout buildEnquiryCard(final Enquiry e) {
        String dk = UiKit.dueKind(e);
        int strokeCol = "overdue".equals(dk) ? Color.parseColor("#8A3A3A") : ui.border;
        LinearLayout c = ui.card(this, 14f);
        c.setBackground(ui.roundRect(this, ui.card, 16f, strokeCol, "overdue".equals(dk) ? 1.2f : 0.8f));

        // Top row: ID/Name/Model + Status/Due badges
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.TOP);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        String meta = e.code + (e.city.isEmpty() ? "" : " \u2022 " + e.city);
        info.addView(ui.text(this, meta, 10.8f, ui.accentBlue, true));
        info.addView(ui.text(this, e.name, 16f, ui.textPrimary, true), UiKit.lp(-1, -2, 0, dp(2), 0, 0));
        String subLine = e.model + (e.phone.isEmpty() ? "" : " \u2022 " + e.phone);
        info.addView(ui.text(this, subLine, 12.2f, ui.textSecondary, false), UiKit.lp(-1, -2, 0, dp(1), 0, 0));
        head.addView(info, new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout badges = new LinearLayout(this);
        badges.setOrientation(LinearLayout.VERTICAL);
        badges.setGravity(Gravity.END);
        int[] sc = ui.statusColors(e.status);
        badges.addView(ui.badge(this, e.status, sc[0], sc[1]), UiKit.lp(-2, -2, dp(6), 0, 0, dp(4)));

        String dueTxt = "overdue".equals(dk) ? "Overdue" : "today".equals(dk) ? "Today"
                : "upcoming".equals(dk) ? "Upcoming" : "closed".equals(dk) ? "Closed" : "Unset";
        int dBg = "overdue".equals(dk) ? ui.errBg : "today".equals(dk) ? ui.infoBg : ui.surfaceAlt;
        int dFg = "overdue".equals(dk) ? ui.errFg : "today".equals(dk) ? ui.accentBlue : ui.textSecondary;
        badges.addView(ui.badge(this, dueTxt, dBg, dFg));
        head.addView(badges);
        c.addView(head);

        // Dates row (Follow-up Date | Next Follow-up Date)
        LinearLayout dRow = new LinearLayout(this);
        dRow.setOrientation(LinearLayout.HORIZONTAL);
        dRow.addView(miniBox("FOLLOW-UP DATE", UiKit.formatDate(e.followUpDate)), weightLp(0, dp(5)));
        dRow.addView(miniBox("NEXT FOLLOW-UP", UiKit.formatDate(e.nextFollowUpDate)), weightLp(dp(5), 0));
        c.addView(dRow, UiKit.lp(-1, -2, 0, dp(10), 0, 0));

        // Current Status / Remark box
        LinearLayout rBox = miniBox("CURRENT STATUS / REMARK", e.remark.isEmpty() ? "No remark added yet." : e.remark);
        c.addView(rBox, UiKit.lp(-1, -2, 0, dp(8), 0, 0));

        // Yes / No Toggles (Test Drive | Home / F2F Meet)
        LinearLayout ynRow = new LinearLayout(this);
        ynRow.setOrientation(LinearLayout.HORIZONTAL);
        ynRow.addView(ynToggleCard("Test Drive", e.testDrive, val -> {
            db.updateToggle(e.id, true, val);
            renderCurrentTab();
            toast("Test Drive: " + (val ? "Yes" : "No"));
        }), weightLp(0, dp(5)));
        ynRow.addView(ynToggleCard("Home / F2F Meet", e.homeMeet, val -> {
            db.updateToggle(e.id, false, val);
            renderCurrentTab();
            toast("Home / F2F Meet: " + (val ? "Yes" : "No"));
        }), weightLp(dp(5), 0));
        c.addView(ynRow, UiKit.lp(-1, -2, 0, dp(8), 0, 0));

        // Action row
        HorizontalScrollView actScroll = new HorizontalScrollView(this);
        actScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout acts = new LinearLayout(this);
        acts.setOrientation(LinearLayout.HORIZONTAL);
        acts.addView(smallBtn("Log Update", ui.pillFilledBg, ui.pillFilledFg, v -> showQuickLogDialog(e)),
                UiKit.lp(-2, -2, 0, 0, dp(6), 0));
        acts.addView(smallBtn("Call", ui.surfaceAlt, ui.textPrimary, v -> dialPhone(e.phone)),
                UiKit.lp(-2, -2, 0, 0, dp(6), 0));
        acts.addView(smallBtn("SMS", ui.surfaceAlt, ui.textPrimary, v -> sendSms(e)),
                UiKit.lp(-2, -2, 0, 0, dp(6), 0));
        acts.addView(smallBtn("Share", ui.surfaceAlt, ui.textPrimary, v -> shareEnquiry(e)),
                UiKit.lp(-2, -2, 0, 0, dp(6), 0));
        acts.addView(smallBtn("Edit", ui.surfaceAlt, ui.textPrimary, v -> showEnquiryDialog(e)),
                UiKit.lp(-2, -2, 0, 0, dp(6), 0));
        acts.addView(smallBtn("Del", ui.errBg, ui.errFg, v -> confirmDelete(e)));
        actScroll.addView(acts);
        c.addView(actScroll, UiKit.lp(-1, -2, 0, dp(10), 0, 0));

        return c;
    }

    private LinearLayout miniBox(String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(7), dp(10), dp(7));
        box.setBackground(ui.roundRect(this, ui.surfaceAlt, 10f, 0, 0));
        TextView lt = ui.text(this, label, 9.5f, ui.textSecondary, true);
        lt.setLetterSpacing(0.05f);
        TextView vt = ui.text(this, value, 12.2f, ui.textPrimary, false);
        box.addView(lt);
        box.addView(vt, UiKit.lp(-1, -2, 0, dp(2), 0, 0));
        return box;
    }

    private interface BoolListener {
        void onChange(boolean value);
    }

    private LinearLayout ynToggleCard(String title, boolean currentVal, final BoolListener listener) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(9), dp(6), dp(7), dp(6));
        card.setBackground(ui.roundRect(this, ui.surfaceAlt, 10f, ui.border, 0.7f));

        TextView label = ui.text(this, title, 11f, ui.textPrimary, true);
        card.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(miniYnSwitch(currentVal, listener));
        return card;
    }

    private LinearLayout miniYnSwitch(boolean currentVal, final BoolListener listener) {
        LinearLayout sw = new LinearLayout(this);
        sw.setOrientation(LinearLayout.HORIZONTAL);
        sw.setGravity(Gravity.CENTER_VERTICAL);
        sw.setPadding(dp(2), dp(2), dp(2), dp(2));
        sw.setBackground(ui.roundRect(this, ui.bg, 999f, 0, 0));

        TextView yesTv = ui.text(this, "Yes", 10.5f, currentVal ? ui.okFg : ui.textSecondary, true);
        yesTv.setPadding(dp(8), dp(4), dp(8), dp(4));
        yesTv.setBackground(currentVal ? ui.roundRect(this, ui.okBg, 999f, 0, 0) : null);
        yesTv.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            listener.onChange(true);
        });

        TextView noTv = ui.text(this, "No", 10.5f, !currentVal ? ui.errFg : ui.textSecondary, true);
        noTv.setPadding(dp(8), dp(4), dp(8), dp(4));
        noTv.setBackground(!currentVal ? ui.roundRect(this, ui.errBg, 999f, 0, 0) : null);
        noTv.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            listener.onChange(false);
        });

        sw.addView(yesTv);
        sw.addView(noTv);
        return sw;
    }

    private TextView smallBtn(String text, int bgColor, int fgColor, View.OnClickListener click) {
        TextView tv = ui.text(this, text, 11.8f, fgColor, true);
        tv.setPadding(dp(12), dp(6), dp(12), dp(6));
        tv.setBackground(ui.rippleRound(this, bgColor, 999f, 0, 0));
        tv.setOnClickListener(click);
        return tv;
    }

    private void showEmptyCard(String title, String sub) {
        LinearLayout card = ui.card(this, 20f);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(ui.text(this, title, 15.5f, ui.textPrimary, true));
        TextView s = ui.text(this, sub, 12.5f, ui.textSecondary, false);
        s.setGravity(Gravity.CENTER);
        card.addView(s, UiKit.lp(-1, -2, 0, dp(6), 0, dp(12)));
        card.addView(ui.filledPill(this, "+ Add Enquiry", v -> showEnquiryDialog(null)));
        contentContainer.addView(card);
    }

    /* =====================================================================
       NATIVE OVERFLOW MENU (3-Dot Button — Exact Safety-PRO Pattern)
       ===================================================================== */
    private void showOverflowMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, 1, 0, "Car Loan EMI Calculator");
        pm.getMenu().add(0, 2, 1, "Showroom Profile");
        pm.getMenu().add(0, 3, 2, db.isDarkMode() ? "Switch to Light Mode" : "Switch to Dark Mode");
        pm.getMenu().add(0, 4, 3, "Export CSV");
        pm.getMenu().add(0, 5, 4, "Backup JSON");
        pm.getMenu().add(0, 6, 5, "Restore JSON");
        pm.getMenu().add(0, 7, 6, "Load Sample Data");
        pm.getMenu().add(0, 8, 7, "Clear All Data");
        pm.getMenu().add(0, 9, 8, "Privacy Policy");

        pm.setOnMenuItemClickListener((MenuItem item) -> {
            switch (item.getItemId()) {
                case 1: showEmiDialog(); return true;
                case 2: showProfileDialog(); return true;
                case 3:
                    db.setMeta(ShowroomDb.KEY_DARK, db.isDarkMode() ? "0" : "1");
                    buildShellAndRender();
                    return true;
                case 4: startExport("sales-tracker-" + UiKit.todayIso() + ".csv", "text/csv", db.exportCsv()); return true;
                case 5: startExport("sales-tracker-backup-" + UiKit.todayIso() + ".json", "application/json", db.exportJson()); return true;
                case 6: startImport(); return true;
                case 7: confirmLoadDemo(); return true;
                case 8: confirmClearAll(); return true;
                case 9: showPrivacyDialog(); return true;
                default: return false;
            }
        });
        pm.show();
    }

    /* =====================================================================
       NATIVE DIALOGS (Add/Edit, Quick Log, Pick Log, EMI, Profile, Privacy)
       ===================================================================== */
    private int dialogTheme() {
        return ui.dark
                ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
    }

    private EditText styledInput(String hint, String value, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(ui.textSecondary);
        et.setTextColor(ui.textPrimary);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        et.setText(value == null ? "" : value);
        et.setInputType(inputType);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        et.setBackground(ui.roundRect(this, ui.surfaceAlt, 10f, ui.border, 1f));
        return et;
    }

    private Spinner styledSpinner(String[] items, String selected) {
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(ui.textPrimary);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                return tv;
            }
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setTextColor(ui.textPrimary);
                tv.setBackgroundColor(ui.card);
                tv.setPadding(dp(14), dp(12), dp(14), dp(12));
                return tv;
            }
        };
        sp.setAdapter(ad);
        sp.setBackground(ui.roundRect(this, ui.surfaceAlt, 10f, ui.border, 1f));
        sp.setPadding(dp(8), dp(6), dp(8), dp(6));
        for (int i = 0; i < items.length; i++) {
            if (items[i].equalsIgnoreCase(selected)) {
                sp.setSelection(i);
                break;
            }
        }
        return sp;
    }

    private void addField(LinearLayout parent, String label, View field) {
        parent.addView(ui.text(this, label, 11.2f, ui.textSecondary, true),
                UiKit.lp(-1, -2, 0, dp(8), 0, dp(4)));
        parent.addView(field, new LinearLayout.LayoutParams(-1, -2));
    }

    private void pickDate(String initialIso, final TextView targetBtn, final String[] storeRef) {
        Calendar cal = UiKit.parseIso(initialIso);
        DatePickerDialog dlg = new DatePickerDialog(
                this,
                dialogTheme(),
                (view, year, month, dayOfMonth) -> {
                    String iso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    storeRef[0] = iso;
                    targetBtn.setText(UiKit.formatDate(iso));
                },
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        );
        dlg.show();
    }

    private void showEnquiryDialog(final Enquiry existing) {
        boolean isEdit = (existing != null);
        ScrollView sv = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(12));
        sv.addView(form);

        final EditText etName = styledInput("e.g., Rahul Menon", isEdit ? existing.name : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final EditText etPhone = styledInput("e.g., 9847012345", isEdit ? existing.phone : "", InputType.TYPE_CLASS_PHONE);
        final EditText etModel = styledInput("e.g., Hyundai Creta SX (O)", isEdit ? existing.model : "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final Spinner spStatus = styledSpinner(STATUS_LIST, isEdit ? existing.status : "Warm");
        final EditText etRemark = styledInput("Customer feedback / Malayalam remark...", isEdit ? existing.remark : "",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etRemark.setMinLines(2);
        final EditText etCity = styledInput("e.g., Kochi", isEdit ? existing.city : "", InputType.TYPE_CLASS_TEXT);
        final Spinner spSource = styledSpinner(SOURCE_LIST, isEdit ? existing.source : "Walk-in");
        final Spinner spFinance = styledSpinner(FINANCE_LIST, isEdit ? existing.finance : "Finance");
        final EditText etBudget = styledInput("e.g., 16L / Swift 2019", isEdit ? existing.budget : "", InputType.TYPE_CLASS_TEXT);

        final String[] fuDateRef = {isEdit && !existing.followUpDate.isEmpty() ? existing.followUpDate : UiKit.todayIso()};
        final String[] nextDateRef = {isEdit ? existing.nextFollowUpDate : UiKit.addDaysIso(UiKit.todayIso(), 2)};
        final boolean[] tdRef = {isEdit && existing.testDrive};
        final boolean[] f2fRef = {isEdit && existing.homeMeet};

        final TextView fuBtn = ui.outlinedPill(this, UiKit.formatDate(fuDateRef[0]), null);
        fuBtn.setOnClickListener(v -> pickDate(fuDateRef[0], fuBtn, fuDateRef));

        final TextView nextBtn = ui.outlinedPill(this, nextDateRef[0].isEmpty() ? "Tap to pick date" : UiKit.formatDate(nextDateRef[0]), null);
        nextBtn.setOnClickListener(v -> pickDate(nextDateRef[0].isEmpty() ? UiKit.todayIso() : nextDateRef[0], nextBtn, nextDateRef));

        addField(form, "Customer Name *", etName);
        addField(form, "Phone Number *", etPhone);
        addField(form, "Car Model / Variant *", etModel);
        addField(form, "Current Status", spStatus);
        addField(form, "Follow-up Date", fuBtn);
        addField(form, "Next Follow-up Date", nextBtn);

        // Quick +Days chips
        LinearLayout quickDays = new LinearLayout(this);
        quickDays.setOrientation(LinearLayout.HORIZONTAL);
        for (final int d : new int[]{1, 2, 3, 7}) {
            quickDays.addView(smallBtn("+" + d + "d", ui.surfaceAlt, ui.textPrimary, v -> {
                String iso = UiKit.addDaysIso(UiKit.todayIso(), d);
                nextDateRef[0] = iso;
                nextBtn.setText(UiKit.formatDate(iso));
            }), UiKit.lp(-2, -2, 0, dp(6), dp(6), 0));
        }
        form.addView(quickDays);

        // Test Drive & Home / F2F Meet Yes/No toggles
        final LinearLayout[] tdBox = new LinearLayout[1];
        final LinearLayout[] f2fBox = new LinearLayout[1];
        final Runnable refreshYn = new Runnable() {
            @Override
            public void run() {
                if (tdBox[0] != null) {
                    tdBox[0].removeAllViews();
                    tdBox[0].addView(ynToggleCard("Test Drive", tdRef[0], val -> { tdRef[0] = val; run(); }),
                            new LinearLayout.LayoutParams(-1, -2));
                }
                if (f2fBox[0] != null) {
                    f2fBox[0].removeAllViews();
                    f2fBox[0].addView(ynToggleCard("Home / F2F Meet", f2fRef[0], val -> { f2fRef[0] = val; run(); }),
                            new LinearLayout.LayoutParams(-1, -2));
                }
            }
        };
        tdBox[0] = new LinearLayout(this);
        f2fBox[0] = new LinearLayout(this);
        form.addView(tdBox[0], UiKit.lp(-1, -2, 0, dp(10), 0, dp(6)));
        form.addView(f2fBox[0], UiKit.lp(-1, -2, 0, 0, 0, dp(4)));
        refreshYn.run();

        addField(form, "Current Status / Remark", etRemark);
        addField(form, "City / Location", etCity);
        addField(form, "Enquiry Source", spSource);
        addField(form, "Purchase Type", spFinance);
        addField(form, "Est. Budget / Exchange Car", etBudget);

        if (isEdit) {
            List<Enquiry.FollowUpLog> logs = db.getLogs(existing.id);
            if (!logs.isEmpty()) {
                form.addView(ui.text(this, "Follow-Up History", 12f, ui.accentBlue, true),
                        UiKit.lp(-1, -2, 0, dp(12), 0, dp(4)));
                for (Enquiry.FollowUpLog lg : logs) {
                    form.addView(miniBox(UiKit.formatDate(lg.logDate) + " \u2022 " + lg.status, lg.remark),
                            UiKit.lp(-1, -2, 0, 0, 0, dp(6)));
                }
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this, dialogTheme())
                .setTitle(isEdit ? "Edit " + existing.code : "New Car Enquiry")
                .setView(sv)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(isEdit ? "Update" : "Save", null)
                .create();

        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nm = etName.getText().toString().trim();
            String ph = etPhone.getText().toString().trim();
            String md = etModel.getText().toString().trim();
            if (nm.isEmpty() || ph.isEmpty() || md.isEmpty()) {
                toast("Please enter Name, Phone & Car Model");
                return;
            }
            Enquiry target = isEdit ? existing : new Enquiry();
            target.name = nm;
            target.phone = ph;
            target.model = md;
            target.status = STATUS_LIST[spStatus.getSelectedItemPosition()];
            target.followUpDate = fuDateRef[0];
            target.nextFollowUpDate = nextDateRef[0];
            target.remark = etRemark.getText().toString().trim();
            target.city = etCity.getText().toString().trim();
            target.source = SOURCE_LIST[spSource.getSelectedItemPosition()];
            target.finance = FINANCE_LIST[spFinance.getSelectedItemPosition()];
            target.budget = etBudget.getText().toString().trim();
            target.testDrive = tdRef[0];
            target.homeMeet = f2fRef[0];

            if (isEdit) {
                db.updateEnquiry(target);
                toast("Updated " + target.code);
            } else {
                db.insertEnquiry(target);
                toast("Added " + target.code);
            }
            dialog.dismiss();
            renderCurrentTab();
        }));
        dialog.show();
    }

    private void showPickForLogDialog(final List<Enquiry> all) {
        if (all.isEmpty()) {
            toast("Add an enquiry first");
            showEnquiryDialog(null);
            return;
        }
        String[] items = new String[all.size()];
        for (int i = 0; i < all.size(); i++) {
            Enquiry e = all.get(i);
            items[i] = e.code + " - " + e.name + " (" + e.model + ")";
        }
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Select Enquiry to Log")
                .setItems(items, (d, which) -> showQuickLogDialog(all.get(which)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showQuickLogDialog(final Enquiry e) {
        ScrollView sv = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(12));
        sv.addView(form);

        form.addView(ui.text(this, e.code + " \u2022 " + e.name + " (" + e.model + ")", 13f, ui.accentBlue, true));

        final String[] fuDateRef = {UiKit.todayIso()};
        final String[] nextDateRef = {UiKit.addDaysIso(UiKit.todayIso(), 3)};
        final boolean[] tdRef = {e.testDrive};
        final boolean[] f2fRef = {e.homeMeet};

        final TextView fuBtn = ui.outlinedPill(this, UiKit.formatDate(fuDateRef[0]), null);
        fuBtn.setOnClickListener(v -> pickDate(fuDateRef[0], fuBtn, fuDateRef));
        final Spinner spStatus = styledSpinner(STATUS_LIST, e.status);
        final EditText etRemark = styledInput("What happened in this call/visit?", "",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etRemark.setMinLines(2);
        final TextView nextBtn = ui.outlinedPill(this, UiKit.formatDate(nextDateRef[0]), null);
        nextBtn.setOnClickListener(v -> pickDate(nextDateRef[0], nextBtn, nextDateRef));

        addField(form, "Follow-up Date", fuBtn);
        addField(form, "Current Status", spStatus);

        final LinearLayout tdBox = new LinearLayout(this);
        final LinearLayout f2fBox = new LinearLayout(this);
        final Runnable refreshYn = new Runnable() {
            @Override
            public void run() {
                tdBox.removeAllViews();
                tdBox.addView(ynToggleCard("Test Drive", tdRef[0], val -> { tdRef[0] = val; run(); }),
                        new LinearLayout.LayoutParams(-1, -2));
                f2fBox.removeAllViews();
                f2fBox.addView(ynToggleCard("Home / F2F Meet", f2fRef[0], val -> { f2fRef[0] = val; run(); }),
                        new LinearLayout.LayoutParams(-1, -2));
            }
        };
        form.addView(tdBox, UiKit.lp(-1, -2, 0, dp(10), 0, dp(6)));
        form.addView(f2fBox, UiKit.lp(-1, -2, 0, 0, 0, dp(4)));
        refreshYn.run();

        addField(form, "Updated Remark *", etRemark);
        addField(form, "Next Follow-up Date", nextBtn);

        LinearLayout qRow = new LinearLayout(this);
        qRow.setOrientation(LinearLayout.HORIZONTAL);
        for (final int d : new int[]{1, 2, 3, 7, 14}) {
            qRow.addView(smallBtn("+" + d + "d", ui.surfaceAlt, ui.textPrimary, v -> {
                String iso = UiKit.addDaysIso(UiKit.todayIso(), d);
                nextDateRef[0] = iso;
                nextBtn.setText(UiKit.formatDate(iso));
            }), UiKit.lp(-2, -2, 0, dp(6), dp(5), 0));
        }
        form.addView(qRow);

        AlertDialog dialog = new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Log Follow-Up")
                .setView(sv)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save Update", null)
                .create();

        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String note = etRemark.getText().toString().trim();
            if (note.isEmpty()) {
                toast("Please write a remark");
                return;
            }
            db.logFollowUp(e.id, fuDateRef[0], STATUS_LIST[spStatus.getSelectedItemPosition()],
                    note, nextDateRef[0], tdRef[0], f2fRef[0]);
            dialog.dismiss();
            renderCurrentTab();
            toast("Follow-up logged for " + e.code);
        }));
        dialog.show();
    }

    private void showEmiDialog() {
        final String cur = db.getMeta(ShowroomDb.KEY_CURRENCY, "\u20B9");
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(12), dp(18), dp(12));
        sv.addView(body);

        LinearLayout hero = ui.card(this, 14f);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.addView(ui.text(this, "ESTIMATED MONTHLY EMI", 10.5f, ui.textSecondary, true));
        final TextView emiValTv = ui.text(this, cur + "0", 28f, ui.accentBlue, true);
        hero.addView(emiValTv, UiKit.lp(-2, -2, 0, dp(4), 0, 0));
        body.addView(hero, UiKit.lp(-1, -2, 0, 0, 0, dp(10)));

        LinearLayout statRow = new LinearLayout(this);
        statRow.setOrientation(LinearLayout.HORIZONTAL);
        final TextView pTv = ui.text(this, cur + "0", 13.5f, ui.textPrimary, true);
        final TextView iTv = ui.text(this, cur + "0", 13.5f, ui.warnFg, true);
        LinearLayout pBox = new LinearLayout(this);
        pBox.setOrientation(LinearLayout.VERTICAL);
        pBox.setPadding(dp(10), dp(8), dp(10), dp(8));
        pBox.setBackground(ui.roundRect(this, ui.surfaceAlt, 10f, 0, 0));
        pBox.addView(ui.text(this, "LOAN PRINCIPAL", 9.5f, ui.textSecondary, true));
        pBox.addView(pTv);
        LinearLayout iBox = new LinearLayout(this);
        iBox.setOrientation(LinearLayout.VERTICAL);
        iBox.setPadding(dp(10), dp(8), dp(10), dp(8));
        iBox.setBackground(ui.roundRect(this, ui.surfaceAlt, 10f, 0, 0));
        iBox.addView(ui.text(this, "TOTAL INTEREST", 9.5f, ui.textSecondary, true));
        iBox.addView(iTv);
        statRow.addView(pBox, weightLp(0, dp(5)));
        statRow.addView(iBox, weightLp(dp(5), 0));
        body.addView(statRow, UiKit.lp(-1, -2, 0, 0, 0, dp(10)));

        LinearLayout donutRow = new LinearLayout(this);
        donutRow.setOrientation(LinearLayout.HORIZONTAL);
        donutRow.setGravity(Gravity.CENTER);
        final UiKit.DonutView donut = new UiKit.DonutView(this, ui.accentBlue, Color.parseColor("#E08A1E"));
        donutRow.addView(donut, UiKit.lp(dp(96), dp(96), 0, 0, dp(16), 0));
        final TextView totTv = ui.text(this, "Total: " + cur + "0", 13f, ui.textPrimary, true);
        donutRow.addView(totTv);
        body.addView(donutRow, UiKit.lp(-1, -2, 0, 0, 0, dp(10)));

        final EditText etPrice = styledInput("On-road price", "1500000", InputType.TYPE_CLASS_NUMBER);
        final TextView dpLbl = ui.text(this, "Down Payment: 20%", 11.5f, ui.textSecondary, true);
        final SeekBar sbDp = new SeekBar(this); sbDp.setMax(80); sbDp.setProgress(20);
        final TextView rateLbl = ui.text(this, "Interest Rate: 9.0% p.a.", 11.5f, ui.textSecondary, true);
        final SeekBar sbRate = new SeekBar(this); sbRate.setMax(160); sbRate.setProgress(50); // 4.0 to 20.0
        final TextView moLbl = ui.text(this, "Tenure: 60 months (5.0 yr)", 11.5f, ui.textSecondary, true);
        final SeekBar sbMo = new SeekBar(this); sbMo.setMax(12); sbMo.setProgress(8); // 12 + p*6 = 12..84

        addField(body, "On-Road Car Price", etPrice);
        body.addView(dpLbl, UiKit.lp(-1, -2, 0, dp(8), 0, dp(2)));
        body.addView(sbDp);
        body.addView(rateLbl, UiKit.lp(-1, -2, 0, dp(8), 0, dp(2)));
        body.addView(sbRate);
        body.addView(moLbl, UiKit.lp(-1, -2, 0, dp(8), 0, dp(2)));
        body.addView(sbMo);

        final String[] lastShareText = {""};
        final Runnable recalc = () -> {
            long price = 0L;
            try { price = Math.max(0L, Long.parseLong(etPrice.getText().toString().trim())); } catch (NumberFormatException ignored) {}
            int dpPct = sbDp.getProgress();
            double rate = 4.0 + sbRate.getProgress() * 0.1;
            int months = 12 + sbMo.getProgress() * 6;
            long principal = Math.round(price * (1.0 - dpPct / 100.0));
            double r = rate / 12.0 / 100.0;
            long emi;
            if (r == 0.0) {
                emi = Math.round((double) principal / months);
            } else {
                double pow = Math.pow(1.0 + r, months);
                emi = Math.round((principal * r * pow) / (pow - 1.0));
            }
            long total = emi * months;
            long interest = Math.max(0L, total - principal);

            dpLbl.setText("Down Payment: " + dpPct + "% (" + UiKit.formatMoney(price - principal, cur) + ")");
            rateLbl.setText(String.format(Locale.US, "Interest Rate: %.1f%% p.a.", rate));
            moLbl.setText(String.format(Locale.US, "Tenure: %d months (%.1f yr)", months, months / 12.0));
            emiValTv.setText(UiKit.formatMoney(emi, cur));
            pTv.setText(UiKit.formatMoney(principal, cur));
            iTv.setText(UiKit.formatMoney(interest, cur));
            totTv.setText("Total: " + UiKit.formatMoney(total, cur));
            donut.setValues(principal, interest);

            lastShareText[0] = db.getMeta(ShowroomDb.KEY_SHOWROOM, "Sales Tracker")
                    + " - Car Loan Quote\n"
                    + "On-Road Price: " + UiKit.formatMoney(price, cur) + "\n"
                    + "Down Payment: " + dpPct + "%\n"
                    + "Loan Amount: " + UiKit.formatMoney(principal, cur) + "\n"
                    + String.format(Locale.US, "Rate: %.1f%% p.a. (%d months)\n", rate, months)
                    + "Monthly EMI: " + UiKit.formatMoney(emi, cur) + "\n"
                    + "Total Payable: " + UiKit.formatMoney(total, cur);
        };

        etPrice.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { recalc.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        SeekBar.OnSeekBarChangeListener sbl = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { recalc.run(); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };
        sbDp.setOnSeekBarChangeListener(sbl);
        sbRate.setOnSeekBarChangeListener(sbl);
        sbMo.setOnSeekBarChangeListener(sbl);
        recalc.run();

        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Car Loan EMI Calculator")
                .setView(sv)
                .setNeutralButton("Share Quote", (d, w) -> sharePlainText("Car Loan Quote", lastShareText[0]))
                .setPositiveButton("Close", null)
                .show();
    }

    private void showProfileDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(12));

        final EditText etShowroom = styledInput("Showroom Name", db.getMeta(ShowroomDb.KEY_SHOWROOM, "Sales Tracker"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final EditText etExec = styledInput("Executive Name", db.getMeta(ShowroomDb.KEY_EXEC, "Sales Executive"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final EditText etCode = styledInput("e.g., ST01", db.getMeta(ShowroomDb.KEY_CODE, "ST01"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        final Spinner spCur = styledSpinner(CURRENCY_LIST, db.getMeta(ShowroomDb.KEY_CURRENCY, "\u20B9"));

        addField(form, "Showroom Name", etShowroom);
        addField(form, "Sales Executive Name", etExec);
        addField(form, "Showroom Code", etCode);
        addField(form, "Currency Symbol", spCur);

        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Showroom Profile")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String s = etShowroom.getText().toString().trim();
                    String ex = etExec.getText().toString().trim();
                    String cd = etCode.getText().toString().trim();
                    db.setMeta(ShowroomDb.KEY_SHOWROOM, s.isEmpty() ? "Sales Tracker" : s);
                    db.setMeta(ShowroomDb.KEY_EXEC, ex.isEmpty() ? "Sales Executive" : ex);
                    db.setMeta(ShowroomDb.KEY_CODE, cd.isEmpty() ? "ST01" : cd);
                    db.setMeta(ShowroomDb.KEY_CURRENCY, CURRENCY_LIST[spCur.getSelectedItemPosition()]);
                    updateHeaderAndNav();
                    renderCurrentTab();
                    toast("Profile saved");
                })
                .show();
    }

    private void showPrivacyDialog() {
        String msg = "Effective Date: December 21, 2026\n\n"
                + "Sales Tracker is a native, offline Android app built with zero network permissions, zero third-party SDKs, and zero cloud auto-backup.\n\n"
                + "- Zero Data Collection: No customer names, phone numbers, remarks, or device identifiers leave your phone.\n"
                + "- Local SQLite Storage: All enquiries and follow-up logs are stored privately on this device.\n"
                + "- Optional Intents: Call, SMS, Share, and CSV/JSON export open your device's default apps/file picker only when you tap them.\n"
                + "- Delete Anytime: Remove individual enquiries or use Clear All Data from the top menu.";
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Privacy Policy")
                .setMessage(msg)
                .setPositiveButton("Close", null)
                .show();
    }

    private void confirmDelete(final Enquiry e) {
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Delete " + e.code + "?")
                .setMessage("Remove " + e.name + " (" + e.model + ") and its follow-up history?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    db.deleteEnquiry(e.id);
                    renderCurrentTab();
                    toast("Deleted " + e.code);
                })
                .show();
    }

    private void confirmLoadDemo() {
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Load Sample Data?")
                .setMessage("Replace current enquiries with 6 demo car showroom leads?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Load Demo", (d, w) -> {
                    db.seedDemoData(true);
                    renderCurrentTab();
                    toast("Demo showroom data loaded");
                })
                .show();
    }

    private void confirmClearAll() {
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Clear All Data?")
                .setMessage("This permanently deletes all enquiries and follow-up logs on this device.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete Everything", (d, w) -> {
                    db.clearAllData();
                    renderCurrentTab();
                    toast("All data cleared");
                })
                .show();
    }

    /* =====================================================================
       SORTING, INTENTS, BACKUP / RESTORE (SAF — Zero Storage Permissions!)
       ===================================================================== */
    private void sortByNextDate(List<Enquiry> list) {
        sortList(list, "next_asc");
    }

    private void sortList(List<Enquiry> list, final String mode) {
        Collections.sort(list, new Comparator<Enquiry>() {
            @Override
            public int compare(Enquiry a, Enquiry b) {
                if ("fu_desc".equals(mode)) {
                    return safeCmpDesc(a.followUpDate, b.followUpDate);
                }
                if ("status".equals(mode)) {
                    int pa = statusRank(a.status), pb = statusRank(b.status);
                    if (pa != pb) return Integer.compare(pa, pb);
                }
                if ("name".equals(mode)) {
                    return a.name.compareToIgnoreCase(b.name);
                }
                // next_asc default
                String na = a.nextFollowUpDate.isEmpty() ? "9999-99-99" : a.nextFollowUpDate;
                String nb = b.nextFollowUpDate.isEmpty() ? "9999-99-99" : b.nextFollowUpDate;
                int c = na.compareTo(nb);
                if (c != 0) return c;
                return Integer.compare(statusRank(a.status), statusRank(b.status));
            }
        });
    }

    private int statusRank(String status) {
        if ("Hot".equalsIgnoreCase(status)) return 1;
        if ("Warm".equalsIgnoreCase(status)) return 2;
        if ("Booked".equalsIgnoreCase(status)) return 3;
        if ("Cold".equalsIgnoreCase(status)) return 4;
        if ("Delivered".equalsIgnoreCase(status)) return 5;
        return 6;
    }

    private int safeCmpDesc(String a, String b) {
        String sa = a == null ? "" : a;
        String sb = b == null ? "" : b;
        return sb.compareTo(sa);
    }

    private String sortLabel(String mode) {
        if ("fu_desc".equals(mode)) return "Latest";
        if ("status".equals(mode)) return "Status";
        if ("name".equals(mode)) return "A-Z";
        return "Soonest";
    }

    private boolean fEquals(String a, String b) {
        return a != null && a.equalsIgnoreCase(b);
    }

    private void dialPhone(String rawPhone) {
        StringBuilder sb = new StringBuilder();
        if (rawPhone != null) {
            for (int i = 0; i < rawPhone.length(); i++) {
                char ch = rawPhone.charAt(i);
                if ((ch >= '0' && ch <= '9') || (ch == '+' && sb.length() == 0)) {
                    sb.append(ch);
                }
            }
        }
        if (sb.length() == 0) {
            toast("Invalid phone number");
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + sb)));
        } catch (ActivityNotFoundException ex) {
            toast("No phone app found");
        }
    }

    private void sendSms(Enquiry e) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < e.phone.length(); i++) {
            char ch = e.phone.charAt(i);
            if ((ch >= '0' && ch <= '9') || (ch == '+' && sb.length() == 0)) {
                sb.append(ch);
            }
        }
        if (sb.length() == 0) {
            toast("Invalid phone number");
            return;
        }
        String msg = "Hello " + e.name + ", greeting from "
                + db.getMeta(ShowroomDb.KEY_SHOWROOM, "Sales Tracker")
                + "! Following up regarding " + e.model
                + (e.nextFollowUpDate.isEmpty() ? "" : " (next follow-up: " + UiKit.formatDate(e.nextFollowUpDate) + ")")
                + ".";
        try {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + sb));
            intent.putExtra("sms_body", msg);
            startActivity(intent);
        } catch (ActivityNotFoundException ex) {
            toast("No SMS app found");
        }
    }

    private void shareEnquiry(Enquiry e) {
        String body = e.code + " - " + e.name
                + "\nPhone: " + e.phone
                + "\nModel: " + e.model
                + "\nStatus: " + e.status
                + "\nFollow-up: " + UiKit.formatDate(e.followUpDate)
                + "\nNext Follow-up: " + UiKit.formatDate(e.nextFollowUpDate)
                + "\nTest Drive: " + (e.testDrive ? "Yes" : "No")
                + "\nHome / F2F Meet: " + (e.homeMeet ? "Yes" : "No")
                + "\nRemark: " + (e.remark.isEmpty() ? "-" : e.remark);
        sharePlainText("Enquiry " + e.code, body);
    }

    private void sharePlainText(String subject, String body) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, subject);
            send.putExtra(Intent.EXTRA_TEXT, body);
            startActivity(Intent.createChooser(send, subject));
        } catch (ActivityNotFoundException ex) {
            toast("No share app available");
        }
    }

    private void copyToClipboard(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
        }
    }

    private void startExport(String fileName, String mimeType, String content) {
        if (content == null || content.length() > MAX_IO_BYTES) {
            toast("Data too large to export");
            return;
        }
        pendingExportContent = content;
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType(mimeType);
            intent.putExtra(Intent.EXTRA_TITLE, fileName);
            startActivityForResult(intent, REQ_EXPORT_FILE);
        } catch (ActivityNotFoundException ex) {
            pendingExportContent = null;
            toast("File picker unavailable");
        }
    }

    private void startImport() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT_FILE);
        } catch (ActivityNotFoundException ex) {
            toast("File picker unavailable");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (requestCode == REQ_EXPORT_FILE) pendingExportContent = null;
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_FILE) {
            String out = pendingExportContent;
            pendingExportContent = null;
            if (out == null) return;
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) throw new IOException("Stream null");
                os.write(out.getBytes(StandardCharsets.UTF_8));
                os.flush();
                toast("Exported successfully");
            } catch (Exception ex) {
                toast("Export failed: " + ex.getMessage());
            }
        } else if (requestCode == REQ_IMPORT_FILE) {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) throw new IOException("Stream null");
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n, total = 0;
                while ((n = is.read(buf)) != -1) {
                    total += n;
                    if (total > MAX_IO_BYTES) throw new IOException("File > 5 MB");
                    bos.write(buf, 0, n);
                }
                final String json = bos.toString(StandardCharsets.UTF_8.name());
                new AlertDialog.Builder(this, dialogTheme())
                        .setTitle("Restore JSON Backup")
                        .setMessage("Merge with current enquiries or Replace everything?")
                        .setNegativeButton("Cancel", null)
                        .setNeutralButton("Merge", (d, w) -> runImport(json, false))
                        .setPositiveButton("Replace", (d, w) -> runImport(json, true))
                        .show();
            } catch (Exception ex) {
                toast("Import failed: " + ex.getMessage());
            }
        }
    }

    private void runImport(String json, boolean replace) {
        try {
            int added = db.importJson(json, replace);
            renderCurrentTab();
            toast((replace ? "Restored " : "Merged ") + added + " enquiries");
        } catch (Exception ex) {
            toast("Invalid JSON backup");
        }
    }

    @SuppressWarnings("deprecation")
    private void applySystemBarAppearance(boolean lightBg) {
        Window window = getWindow();
        if (window == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController ctrl = window.getInsetsController();
            if (ctrl != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                ctrl.setSystemBarsAppearance(lightBg ? mask : 0, mask);
            }
        } else {
            View decor = window.getDecorView();
            int flags = decor.getSystemUiVisibility();
            if (lightBg) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            } else {
                flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
                }
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    private void updateBackRegistration() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backCallback != null) {
            OnBackInvokedDispatcher d = getOnBackInvokedDispatcher();
            boolean shouldIntercept = (activeTab != TAB_HOME);
            if (shouldIntercept && !backCallbackRegistered) {
                d.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
                backCallbackRegistered = true;
            } else if (!shouldIntercept && backCallbackRegistered) {
                d.unregisterOnBackInvokedCallback(backCallback);
                backCallbackRegistered = false;
            }
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && activeTab != TAB_HOME) {
            switchTab(TAB_HOME);
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backCallbackRegistered && backCallback != null) {
            try {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
            } catch (Exception ignored) {}
            backCallbackRegistered = false;
        }
        if (db != null) {
            db.close();
            db = null;
        }
        super.onDestroy();
    }

    private int dp(float v) {
        return UiKit.dp(this, v);
    }

    private void toast(String msg) {
        if (msg != null && !msg.isEmpty()) {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        }
    }
}
