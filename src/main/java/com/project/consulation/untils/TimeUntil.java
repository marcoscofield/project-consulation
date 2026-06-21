package com.project.consulation.untils;


import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * @Author: Ranhong
 * @CreateTime: 2025-08-28 09:51
 * @Description: 时间工具
 * @Version: 1.0
 */
public class TimeUntil {


    /** 工具方法：获取当前时间 */
    public static String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /** 工具方法：获取 N 分钟前的时间 */
    public static String nowMinusMinutes(int minutes) {
        return LocalDateTime.now().minusMinutes(minutes).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }


    public static String calculateTimeDifference(String startTimeStr, String endTimeStr) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        LocalDateTime start = LocalDateTime.parse(startTimeStr, formatter);
        LocalDateTime end = LocalDateTime.parse(endTimeStr, formatter);

        Duration duration = Duration.between(start, end);

        long seconds = duration.getSeconds(); // 总秒数
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        return String.format("%d小时%d分%d秒", hours, minutes, secs);
    }
}
