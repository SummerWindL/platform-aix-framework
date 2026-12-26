package com.platform.aix.tcm.model;

import lombok.Data;

import java.util.Date;

/** zysj.tcm_user：TCM 独立账号。passwordHash 不得进入任何 API 响应。 */
@Data
public class TcmUser {
    private String userId;
    private String email;
    private String displayName;
    private String passwordHash;
    private String role;
    private Boolean enabled;
    private Integer tokenVersion;
    private Date createdAt;
    private Date updatedAt;
}
