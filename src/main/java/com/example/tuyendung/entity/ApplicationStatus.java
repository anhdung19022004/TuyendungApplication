package com.example.tuyendung.entity;

public enum ApplicationStatus {
    SUBMITTED, REVIEWING, ACCEPTED, REJECTED, WITHDRAWN;

    public String label() {
        return switch (this) {
            case SUBMITTED -> "Đã nộp";
            case REVIEWING -> "Đang xem xét";
            case ACCEPTED -> "Được nhận";
            case REJECTED -> "Bị từ chối";
            case WITHDRAWN -> "Đã rút";
        };
    }

    /** Kết quả phản hồi của công ty, hiển thị cho ứng viên. */
    public String companyResponse() {
        return switch (this) {
            case SUBMITTED -> "Chưa phản hồi";
            case REVIEWING -> "Đang chờ duyệt";
            case ACCEPTED -> "Chấp nhận";
            case REJECTED -> "Từ chối";
            case WITHDRAWN -> "Bạn đã rút đơn";
        };
    }

    public String badge() {
        return switch (this) {
            case ACCEPTED -> "good";
            case REJECTED -> "bad";
            case REVIEWING -> "wait";
            case SUBMITTED, WITHDRAWN -> "place";
        };
    }

    /** Chỉ cho phép các bước chuyển trạng thái hợp lệ. */
    public boolean canChangeTo(ApplicationStatus next) {
        return switch (this) {
            case SUBMITTED -> next == REVIEWING || next == REJECTED || next == WITHDRAWN;
            case REVIEWING -> next == ACCEPTED || next == REJECTED || next == WITHDRAWN;
            case ACCEPTED, REJECTED, WITHDRAWN -> false;
        };
    }
}
