package com.example.tuyendung.entity;

public enum InterviewResponse {
    PENDING, CONFIRMED, DECLINED;

    public String label() {
        return switch (this) {
            case PENDING -> "Chờ ứng viên trả lời";
            case CONFIRMED -> "Đã xác nhận";
            case DECLINED -> "Ứng viên từ chối";
        };
    }
}
