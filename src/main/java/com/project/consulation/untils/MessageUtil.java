package com.project.consulation.untils;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Locale;

/**
 * 国际化消息工具：按当前请求的 Locale（Accept-Language）取 i18n/messages 中的文案。
 * 找不到 key 时返回 key 本身（useCodeAsDefaultMessage=true），保证接口消息不为空。
 */
@Component
public class MessageUtil {

    private static MessageSource messageSource;

    @Resource
    public void setMessageSource(MessageSource messageSource) {
        MessageUtil.messageSource = messageSource;
    }

    /**
     * 取当前请求语言的消息
     *
     * @param code 消息 key
     * @param args 占位参数（对应 properties 中的 {0}、{1}...）
     */
    public static String get(String code, Object... args) {
        return get(code, LocaleContextHolder.getLocale(), args);
    }

    /**
     * 取消息并允许指定中文兜底文案（用于既有默认文案场景，如题库兜底）
     */
    public static String getOrDefault(String code, String defaultMessage, Object... args) {
        if (messageSource == null) {
            return defaultMessage;
        }
        try {
            Locale locale = LocaleContextHolder.getLocale();
            return messageSource.getMessage(code, args, defaultMessage,
                    locale == null ? Locale.SIMPLIFIED_CHINESE : locale);
        } catch (Exception e) {
            return defaultMessage;
        }
    }

    /**
     * 取指定语言的消息（用于异步线程等没有请求上下文的场景）
     */
    public static String get(String code, Locale locale, Object... args) {
        if (messageSource == null) {
            return code;
        }
        try {
            return messageSource.getMessage(code, args, locale == null ? Locale.SIMPLIFIED_CHINESE : locale);
        } catch (Exception e) {
            return code;
        }
    }
}
