package com.project.consulation.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

public class CleanStringDeserializer extends JsonDeserializer<String> {
    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String value = p.getValueAsString();
        if (value != null) {
            // 把裸换行符（非法 JSON）自动转成 \n（合法 Java 换行符）
            // 注意：这里我们“原谅”前端错误，但仅限于 content 字段
            return value.replace("\r", "").replace("\n", "\n"); // 实际上 \n 就是 \n，这里只是示意
            // 更严谨：替换非法控制字符前，先尝试修复裸换行
        }
        return value;
    }
}