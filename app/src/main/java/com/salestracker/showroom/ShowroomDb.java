package com.salestracker.showroom;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ShowroomDb extends SQLiteOpenHelper {

    private static final String DB_NAME = "sales_tracker.db";
    private static final int DB_VERSION = 1;

    private static final String T_ENQ = "enquiries";
    private static final String T_LOG = "follow_up_logs";
    private static final String T_META = "meta";

    public static final String KEY_EXEC = "exec_name";
    public static final String KEY_SHOWROOM = "showroom_name";
    public static final String KEY_CODE = "showroom_code";
    public static final String KEY_CURRENCY = "currency";
    public static final String KEY_DARK = "dark_mode";
    public static final String KEY_SEQ = "next_seq";
    public static final String KEY_SEEDED = "seeded_v1";

    public ShowroomDb(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_ENQ + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "code TEXT UNIQUE, "
                + "name TEXT NOT NULL, "
                + "phone TEXT, "
                + "model TEXT NOT NULL, "
                + "city TEXT, "
                + "source TEXT, "
                + "finance TEXT, "
                + "budget TEXT, "
                + "follow_up_date TEXT, "
                + "next_follow_up_date TEXT, "
                + "status TEXT, "
                + "remark TEXT, "
                + "test_drive INTEGER DEFAULT 0, "
                + "home_meet INTEGER DEFAULT 0, "
                + "created_at TEXT"
                + ")");

        db.execSQL("CREATE TABLE " + T_LOG + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "enquiry_id INTEGER NOT NULL, "
                + "log_date TEXT, "
                + "status TEXT, "
                + "remark TEXT"
                + ")");

        db.execSQL("CREATE TABLE " + T_META + " ("
                + "k TEXT PRIMARY KEY, "
                + "v TEXT"
                + ")");

        putMetaInternal(db, KEY_SHOWROOM, "Sales Tracker");
        putMetaInternal(db, KEY_EXEC, "Sales Executive");
        putMetaInternal(db, KEY_CODE, "ST01");
        putMetaInternal(db, KEY_CURRENCY, "\u20B9");
        putMetaInternal(db, KEY_DARK, "1");
        putMetaInternal(db, KEY_SEQ, "101");
        putMetaInternal(db, KEY_SEEDED, "1");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future schema migrations go here without dropping user data.
    }

    private void putMetaInternal(SQLiteDatabase db, String key, String val) {
        ContentValues cv = new ContentValues();
        cv.put("k", key);
        cv.put("v", val == null ? "" : val);
        db.insertWithOnConflict(T_META, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void setMeta(String key, String val) {
        putMetaInternal(getWritableDatabase(), key, val);
    }

    public String getMeta(String key, String defVal) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT v FROM " + T_META + " WHERE k = ?", new String[]{key});
        try {
            if (c.moveToFirst()) {
                String res = c.getString(0);
                return res == null ? defVal : res;
            }
            return defVal;
        } finally {
            c.close();
        }
    }

    public boolean isDarkMode() {
        return !"0".equals(getMeta(KEY_DARK, "1"));
    }

    public void ensureInitialSeed() {
        if (false && "0".equals(getMeta(KEY_SEEDED, "0"))) {
            seedDemoData(false);
            setMeta(KEY_SEEDED, "1");
        }
    }

    private String nextCode(SQLiteDatabase db) {
        int seq = 101;
        Cursor c = db.rawQuery("SELECT v FROM " + T_META + " WHERE k = ?", new String[]{KEY_SEQ});
        try {
            if (c.moveToFirst()) {
                try {
                    seq = Integer.parseInt(c.getString(0));
                } catch (NumberFormatException ignored) {
                    seq = 101;
                }
            }
        } finally {
            c.close();
        }
        putMetaInternal(db, KEY_SEQ, String.valueOf(seq + 1));
        return "ENQ-" + seq;
    }

    private ContentValues toValues(Enquiry e) {
        ContentValues cv = new ContentValues();
        cv.put("code", e.code);
        cv.put("name", e.name);
        cv.put("phone", e.phone);
        cv.put("model", e.model);
        cv.put("city", e.city);
        cv.put("source", e.source);
        cv.put("finance", e.finance);
        cv.put("budget", e.budget);
        cv.put("follow_up_date", e.followUpDate);
        cv.put("next_follow_up_date", e.nextFollowUpDate);
        cv.put("status", e.status);
        cv.put("remark", e.remark);
        cv.put("test_drive", e.testDrive ? 1 : 0);
        cv.put("home_meet", e.homeMeet ? 1 : 0);
        cv.put("created_at", e.createdAt);
        return cv;
    }

    public long insertEnquiry(Enquiry e) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (e.code == null || e.code.trim().isEmpty()) {
                e.code = nextCode(db);
            }
            if (e.createdAt == null || e.createdAt.isEmpty()) {
                e.createdAt = UiKit.todayIso();
            }
            long rowId = db.insertOrThrow(T_ENQ, null, toValues(e));
            e.id = rowId;
            if (e.remark != null && !e.remark.trim().isEmpty()) {
                ContentValues lv = new ContentValues();
                lv.put("enquiry_id", rowId);
                lv.put("log_date", e.followUpDate);
                lv.put("status", e.status);
                lv.put("remark", e.remark.trim());
                db.insert(T_LOG, null, lv);
            }
            db.setTransactionSuccessful();
            return rowId;
        } finally {
            db.endTransaction();
        }
    }

    public void updateEnquiry(Enquiry e) {
        SQLiteDatabase db = getWritableDatabase();
        db.update(T_ENQ, toValues(e), "id = ?", new String[]{String.valueOf(e.id)});
    }

    public void updateToggle(long id, boolean isTestDrive, boolean value) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(isTestDrive ? "test_drive" : "home_meet", value ? 1 : 0);
        db.update(T_ENQ, cv, "id = ?", new String[]{String.valueOf(id)});
    }

    public void logFollowUp(long id, String date, String status, String remark,
                            String nextDate, boolean testDrive, boolean homeMeet) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("follow_up_date", date);
            cv.put("status", status);
            cv.put("remark", remark);
            cv.put("next_follow_up_date", nextDate);
            cv.put("test_drive", testDrive ? 1 : 0);
            cv.put("home_meet", homeMeet ? 1 : 0);
            db.update(T_ENQ, cv, "id = ?", new String[]{String.valueOf(id)});

            ContentValues lv = new ContentValues();
            lv.put("enquiry_id", id);
            lv.put("log_date", date);
            lv.put("status", status);
            lv.put("remark", remark);
            db.insert(T_LOG, null, lv);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void deleteEnquiry(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(T_LOG, "enquiry_id = ?", new String[]{String.valueOf(id)});
            db.delete(T_ENQ, "id = ?", new String[]{String.valueOf(id)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void clearAllData() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(T_LOG, null, null);
            db.delete(T_ENQ, null, null);
            putMetaInternal(db, KEY_SEQ, "101");
            putMetaInternal(db, KEY_SEEDED, "1");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Enquiry> getAllEnquiries() {
        List<Enquiry> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, code, name, phone, model, city, source, finance, budget, "
                + "follow_up_date, next_follow_up_date, status, remark, test_drive, home_meet, created_at "
                + "FROM " + T_ENQ + " ORDER BY id DESC", null);
        try {
            while (c.moveToNext()) {
                Enquiry e = new Enquiry();
                e.id = c.getLong(0);
                e.code = safeStr(c.getString(1));
                e.name = safeStr(c.getString(2));
                e.phone = safeStr(c.getString(3));
                e.model = safeStr(c.getString(4));
                e.city = safeStr(c.getString(5));
                e.source = safeStr(c.getString(6));
                e.finance = safeStr(c.getString(7));
                e.budget = safeStr(c.getString(8));
                e.followUpDate = safeStr(c.getString(9));
                e.nextFollowUpDate = safeStr(c.getString(10));
                e.status = safeStr(c.getString(11));
                if (e.status.isEmpty()) e.status = "Warm";
                e.remark = safeStr(c.getString(12));
                e.testDrive = c.getInt(13) == 1;
                e.homeMeet = c.getInt(14) == 1;
                e.createdAt = safeStr(c.getString(15));
                out.add(e);
            }
        } finally {
            c.close();
        }
        return out;
    }

    public List<Enquiry.FollowUpLog> getLogs(long enquiryId) {
        List<Enquiry.FollowUpLog> logs = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, enquiry_id, log_date, status, remark FROM " + T_LOG
                        + " WHERE enquiry_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(enquiryId)});
        try {
            while (c.moveToNext()) {
                Enquiry.FollowUpLog l = new Enquiry.FollowUpLog();
                l.id = c.getLong(0);
                l.enquiryId = c.getLong(1);
                l.logDate = safeStr(c.getString(2));
                l.status = safeStr(c.getString(3));
                l.remark = safeStr(c.getString(4));
                logs.add(l);
            }
        } finally {
            c.close();
        }
        return logs;
    }

    public void seedDemoData(boolean replaceExisting) {
        if (replaceExisting) {
            clearAllData();
        }
        String t = UiKit.todayIso();
        insertSeed("ENQ-101", "Aravind Krishnan", "9847011223", "Hyundai Creta SX (O)",
                "Kochi", "Walk-in", "Exchange + Finance", "18.5L - i20 2018",
                UiKit.addDaysIso(t, -2), UiKit.addDaysIso(t, -1), "Hot",
                "Test drive completed. Waiting for exchange valuation approval.", true, false,
                UiKit.addDaysIso(t, -5));
        insertSeed("ENQ-102", "Fathima Nizar", "9447299881", "Tata Nexon Fearless+ DCA",
                "Kozhikode", "Referral", "Finance", "15.2L - 20% DP",
                UiKit.addDaysIso(t, -1), t, "Hot",
                "Home visit requested with family today 5:30 PM to finalize booking.", true, true,
                UiKit.addDaysIso(t, -4));
        insertSeed("ENQ-103", "Jithin Mathew", "9745066778", "Mahindra XUV 3XO AX5",
                "Kottayam", "Phone Call", "Finance", "13.0L - 5yr Loan",
                UiKit.addDaysIso(t, -3), t, "Warm",
                "Asked waiting period & on-road quote. Test drive pending.", false, false,
                UiKit.addDaysIso(t, -3));
        insertSeed("ENQ-104", "Sreelakshmi Nair", "9895123456", "Maruti Grand Vitara Zeta+",
                "Thrissur", "Showroom Event", "Cash", "19.0L",
                t, UiKit.addDaysIso(t, 2), "Booked",
                "Booking advance received. Share insurance quote before allotment.", true, true,
                UiKit.addDaysIso(t, -6));
        insertSeed("ENQ-105", "Mohammed Shafi", "9633445566", "Kia Seltos HTX Diesel AT",
                "Malappuram", "Phone Call", "Finance", "21.0L",
                UiKit.addDaysIso(t, -2), UiKit.addDaysIso(t, 4), "Cold",
                "Budget slightly high; asked to call back next week.", false, false,
                UiKit.addDaysIso(t, -2));
        insertSeed("ENQ-106", "Deepak Varma", "9526011990", "Toyota Innova Hycross VX",
                "Ernakulam", "Existing Customer", "Cash", "28.5L",
                UiKit.addDaysIso(t, -1), "", "Delivered",
                "Vehicle delivered cleanly with full accessories pack.", true, true,
                UiKit.addDaysIso(t, -10));
        setMeta(KEY_SEQ, "107");
    }

    private void insertSeed(String code, String name, String phone, String model,
                            String city, String source, String finance, String budget,
                            String fuDate, String nextDate, String status, String remark,
                            boolean td, boolean f2f, String createdAt) {
        Enquiry e = new Enquiry();
        e.code = code;
        e.name = name;
        e.phone = phone;
        e.model = model;
        e.city = city;
        e.source = source;
        e.finance = finance;
        e.budget = budget;
        e.followUpDate = fuDate;
        e.nextFollowUpDate = nextDate;
        e.status = status;
        e.remark = remark;
        e.testDrive = td;
        e.homeMeet = f2f;
        e.createdAt = createdAt;
        try {
            insertEnquiry(e);
        } catch (Exception ignored) {
            // Skip if code already exists.
        }
    }

    public String exportCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM for Excel Malayalam compatibility
        sb.append("Enquiry ID,Customer Name,Phone,Car Model,City,Source,Purchase Type,Budget/Exchange,Follow-up Date,Current Status,Remark,Next Follow-up Date,Test Drive,Home / F2F Meet\r\n");
        List<Enquiry> list = getAllEnquiries();
        for (Enquiry e : list) {
            sb.append(csvCell(e.code)).append(',')
              .append(csvCell(e.name)).append(',')
              .append(csvCell(e.phone)).append(',')
              .append(csvCell(e.model)).append(',')
              .append(csvCell(e.city)).append(',')
              .append(csvCell(e.source)).append(',')
              .append(csvCell(e.finance)).append(',')
              .append(csvCell(e.budget)).append(',')
              .append(csvCell(e.followUpDate)).append(',')
              .append(csvCell(e.status)).append(',')
              .append(csvCell(e.remark)).append(',')
              .append(csvCell(e.nextFollowUpDate)).append(',')
              .append(csvCell(e.testDrive ? "Yes" : "No")).append(',')
              .append(csvCell(e.homeMeet ? "Yes" : "No"))
              .append("\r\n");
        }
        return sb.toString();
    }

    private String csvCell(String val) {
        String s = val == null ? "" : val;
        if (!s.isEmpty()) {
            char first = s.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                s = "'" + s;
            }
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    public String exportJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("version", 1);
            root.put("showroomName", getMeta(KEY_SHOWROOM, "Sales Tracker"));
            root.put("execName", getMeta(KEY_EXEC, "Sales Executive"));
            root.put("showroomCode", getMeta(KEY_CODE, "ST01"));
            root.put("currency", getMeta(KEY_CURRENCY, "\u20B9"));
            JSONArray arr = new JSONArray();
            for (Enquiry e : getAllEnquiries()) {
                JSONObject o = new JSONObject();
                o.put("id", e.code);
                o.put("name", e.name);
                o.put("phone", e.phone);
                o.put("model", e.model);
                o.put("city", e.city);
                o.put("source", e.source);
                o.put("finance", e.finance);
                o.put("budget", e.budget);
                o.put("followUpDate", e.followUpDate);
                o.put("nextFollowUpDate", e.nextFollowUpDate);
                o.put("status", e.status);
                o.put("remark", e.remark);
                o.put("testDrive", e.testDrive);
                o.put("homeMeet", e.homeMeet);
                o.put("createdAt", e.createdAt);
                JSONArray hArr = new JSONArray();
                for (Enquiry.FollowUpLog l : getLogs(e.id)) {
                    JSONObject ho = new JSONObject();
                    ho.put("date", l.logDate);
                    ho.put("status", l.status);
                    ho.put("remark", l.remark);
                    hArr.put(ho);
                }
                o.put("history", hArr);
                arr.put(o);
            }
            root.put("enquiries", arr);
            return root.toString(2);
        } catch (JSONException e) {
            return "{}";
        }
    }

    public int importJson(String jsonText, boolean replaceAll) throws JSONException {
        JSONArray arr;
        String trimmed = jsonText.trim();
        if (trimmed.startsWith("[")) {
            arr = new JSONArray(trimmed);
        } else {
            JSONObject root = new JSONObject(trimmed);
            arr = root.getJSONArray("enquiries");
        }

        if (replaceAll) {
            clearAllData();
        }
        Set<String> existingCodes = new HashSet<>();
        for (Enquiry ex : getAllEnquiries()) {
            existingCodes.add(ex.code);
        }

        int added = 0;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Enquiry e = new Enquiry();
                e.code = o.optString("id", "").trim();
                if (e.code.isEmpty() || existingCodes.contains(e.code)) {
                    e.code = nextCode(db);
                }
                existingCodes.add(e.code);
                e.name = o.optString("name", "Unnamed Customer").trim();
                e.phone = o.optString("phone", "").trim();
                e.model = o.optString("model", "Car Model").trim();
                e.city = o.optString("city", "").trim();
                e.source = o.optString("source", "Walk-in").trim();
                e.finance = o.optString("finance", "Finance").trim();
                e.budget = o.optString("budget", "").trim();
                e.followUpDate = o.optString("followUpDate", UiKit.todayIso());
                e.nextFollowUpDate = o.optString("nextFollowUpDate", "");
                e.status = o.optString("status", "Warm");
                e.remark = o.optString("remark", "");
                e.testDrive = o.optBoolean("testDrive", false);
                e.homeMeet = o.optBoolean("homeMeet", false);
                e.createdAt = o.optString("createdAt", UiKit.todayIso());

                long rowId = db.insertOrThrow(T_ENQ, null, toValues(e));
                JSONArray hArr = o.optJSONArray("history");
                if (hArr != null) {
                    for (int j = hArr.length() - 1; j >= 0; j--) {
                        JSONObject ho = hArr.optJSONObject(j);
                        if (ho == null) continue;
                        ContentValues lv = new ContentValues();
                        lv.put("enquiry_id", rowId);
                        lv.put("log_date", ho.optString("date", e.followUpDate));
                        lv.put("status", ho.optString("status", e.status));
                        lv.put("remark", ho.optString("remark", ho.optString("note", "")));
                        db.insert(T_LOG, null, lv);
                    }
                }
                added++;
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return added;
    }

    private String safeStr(String s) {
        return s == null ? "" : s;
    }
}
