package com.salestracker.showroom;

import android.app.Activity;
import java.util.Collections;

public class AutoSyncHelper {
    public static final String DEFAULT_WORKER_URL = "https://salestracker.brieftoday.workers.dev";

    public static void syncEnquiryAsync(Activity act, Enquiry e) {
        if (e == null) return;
        D1SyncClient.pushEnquiries(act, DEFAULT_WORKER_URL, Collections.singletonList(e), null);
    }
}
