package com.project.consulation.untils;


import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-28 09:51
 * @Description: 时间工具
 * @Version: 1.0
 */
public class TimeUntil {

    private static final ZoneId BEIJING_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 工具方法：获取当前时间 */
    public static String now() {
        return LocalDateTime.now(BEIJING_ZONE).format(FORMATTER);
    }

    /** 工具方法：获取 N 分钟前的时间 */
    public static String nowMinusMinutes(int minutes) {
        return LocalDateTime.now(BEIJING_ZONE).minusMinutes(minutes).format(FORMATTER);
    }


    public static String calculateTimeDifference(String startTimeStr, String endTimeStr) {
        LocalDateTime start = LocalDateTime.parse(startTimeStr, FORMATTER);
        LocalDateTime end = LocalDateTime.parse(endTimeStr, FORMATTER);

        Duration duration = Duration.between(start, end);

        long seconds = duration.getSeconds(); // 总秒数
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        return MessageUtil.get("time.costTime", String.valueOf(hours), String.valueOf(minutes), String.valueOf(secs));
    }
}
