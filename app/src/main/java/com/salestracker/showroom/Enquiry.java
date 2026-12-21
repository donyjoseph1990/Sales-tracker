package com.salestracker.showroom;

import java.util.ArrayList;
import java.util.List;

public class Enquiry {
    public long id;
    public String code = "";
    public String name = "";
    public String phone = "";
    public String model = "";
    public String city = "";
    public String source = "Walk-in";
    public String finance = "Finance";
    public String budget = "";
    public String followUpDate = "";
    public String nextFollowUpDate = "";
    public String status = "Warm";
    public String remark = "";
    public boolean testDrive = false;
    public boolean homeMeet = false;
    public String createdAt = "";
    public List<FollowUpLog> history = new ArrayList<>();

    public static class FollowUpLog {
        public long id;
        public long enquiryId;
        public String logDate = "";
        public String status = "";
        public String remark = "";

        public FollowUpLog() {}

        public FollowUpLog(String logDate, String status, String remark) {
            this.logDate = logDate;
            this.status = status;
            this.remark = remark;
        }
    }
}
