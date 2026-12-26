package com.platform.aix.tcm.model.enums;

/**
 * 问诊会话状态。
 */
public enum TcmConsultationStatus {
    ANALYZED,
    COMPLETED;

    public static TcmConsultationStatus fromCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return null;
        }
        for (TcmConsultationStatus value : values()) {
            if (value.name().equalsIgnoreCase(code.trim())) {
                return value;
            }
        }
        throw new IllegalArgumentException("不支持的 status：" + code + "，可选：ANALYZED / COMPLETED");
    }
}
