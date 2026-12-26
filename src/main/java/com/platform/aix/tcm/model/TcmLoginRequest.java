package com.platform.aix.tcm.model;

import lombok.Data;

@Data
public class TcmLoginRequest {
    private String email;
    private String password;
}
