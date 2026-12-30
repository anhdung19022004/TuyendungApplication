package com.example.tuyendung.entity;

import java.time.Duration;
import java.time.Instant;

public final class TimeAgo {

    private TimeAgo() {
    }

    public static String of(Instant time) {
        Duration passed = Duration.between(time, Instant.now());
        if (passed.toDays() > 0) {
            return passed.toDays() + " ngày trước";
        }
        if (passed.toHours() > 0) {
            return passed.toHours() + " giờ trước";
        }
        return passed.toMinutes() > 0 ? passed.toMinutes() + " phút trước" : "vừa xong";
    }
}
