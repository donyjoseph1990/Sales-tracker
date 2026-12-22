package com.salestracker.showroom;

import android.app.Activity;
import java.util.Collections;
import java.util.List;

public class AutoSyncHelper {
    public static final String DEFAULT_WORKER_URL = "https://salestracker.brieftoday.workers.dev";

    public static void syncEnquiryAsync(Activity act, Enquiry e) {
        if (act == null || e == null) return;
        D1SyncClient.pushEnquiries(act, DEFAULT_WORKER_URL, Collections.singletonList(e), null);
    }

    public static void syncAllAsync(Activity act, List<Enquiry> list) {
        if (act == null || list == null || list.isEmpty()) return;
        D1SyncClient.pushEnquiries(act, DEFAULT_WORKER_URL, list, null);
    }
}
