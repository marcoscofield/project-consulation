package com.project.consulation.enums;

/*
 * @Description: 咨询状态的枚举类
 * @params:
 * @return:
 * @Author: Ranhong
 * @date:  2025/8/24 14:56
 */

public enum ConsulStatusEnum {


    RUNNING(1, "进行中"),
    FILL_COMPLETE(2, "填写完毕"),
    MANUAL_CLOSE(3, "手动关闭"),
    AI_CLOSE(4, "AI关闭"),
    GIVE_UP(5, "放弃填写"),
    PASS(6, "通过"),
    NOT_PASS(7, "未通过");

    private Integer type;
    private String value;

    private ConsulStatusEnum(Integer type, String value) {
        this.type = type;
        this.value = value;
    }

    public Integer getType() {
        return type;
    }

    public String getValue() {
        return value;
    }

    public static String getEnumByType(Integer type) {
        for (ConsulStatusEnum value : ConsulStatusEnum.values()) {
            if (value.getType().equals(type)) {
                return value.value;
            }
        }
        return null;
    }


}
