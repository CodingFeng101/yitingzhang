package com.club.util;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class ClubTime {
    public static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ClubTime() {}

    public static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.ofHours(8)).withNano(0);
    }
}
