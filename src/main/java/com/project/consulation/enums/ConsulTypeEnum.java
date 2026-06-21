package com.project.consulation.enums;

/*
 * @Description: 咨询状态的枚举类
 * @params:
 * @return:
 * @Author: Ranhong
 * @date:  2025/8/24 14:56
 */

public enum ConsulTypeEnum {

    CONSUL_NEED_PURCHASE_EQUIPMENT(1,"新项目需要采购设备"),
    CONSUL_NEED_TECHNOLOGY(2,"了解贵司的设备和技术"),
    CONSUL_NEED_PURCHASE(3,"为新工艺寻找合适的设备"),
    CONSUL_NEED_UPGRADE(4,"为现有的贵司设备升级"),
    CONSUL_NEED_MAINTAIN(5,"为现有的贵司保养维护"),
    CONSUL_NEED_PART(6,"采购备件"),
    CONSUL_OTHER(7,"其他");

    private Integer type;
    private String value;

    private ConsulTypeEnum(Integer type, String value) {
        this.type = type;
        this.value = value;
    }

    public Integer getType() {
        return type;
    }

    public String getValue() {
        return value;
    }

    public String getEnumByType(Integer type) {
        for (ConsulTypeEnum value : ConsulTypeEnum.values()) {
            if (value.getType().equals(type)) {
                return value.value;
            }
        }
        return null;
    }



}
