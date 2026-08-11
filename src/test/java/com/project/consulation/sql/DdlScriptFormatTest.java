package com.project.consulation.sql;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DdlScriptFormatTest {

    @Test
    void difyReportDdlShouldBeCreateOnlyForFreshInstall() throws Exception {
        String ddl = readResource("dify-report-ddl.sql");

        assertFalse(ddl.contains("ALTER TABLE"),
                "dify-report-ddl.sql 现在应是 create-only，不应再包含 ALTER TABLE");
        assertFalse(ddl.contains("DROP COLUMN"),
                "dify-report-ddl.sql 现在应是 create-only，不应再包含清理旧列语句");
        assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS `consulation`"),
                "dify-report-ddl.sql 应直接包含 consulation 的建表语句");
        assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS `consul_no_seq`"),
                "dify-report-ddl.sql 应直接包含 consul_no_seq 咨询编号日期序列表");
        assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS `consulation_detail`"),
                "dify-report-ddl.sql 应直接包含 consulation_detail 的建表语句");
        assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS `consulation_question`"),
                "dify-report-ddl.sql 应直接包含 consulation_question 问题字典表");
        assertTrue(ddl.contains("('Q8', '我们想了解一下贵司是否有国际贸易的经验？是否可以自行进口大型设备？是否具备开立信用证付款的能力？', 8, 'ACTIVE', 0)"),
                "dify-report-ddl.sql 应初始化 Q1-Q8 问题字典数据");
        assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS `dify_chat_session`"),
                "dify-report-ddl.sql 应直接包含 dify_chat_session 的建表语句");
        assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS `dify_report`"),
                "dify-report-ddl.sql 应直接包含 dify_report 的建表语句");
    }

    private String readResource(String path) throws IOException {
        InputStream inputStream = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
        if (inputStream == null) {
            throw new IllegalStateException("未找到资源文件: " + path);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
            return builder.toString();
        }
    }
}
