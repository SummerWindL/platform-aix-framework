package com.platform.aix.tcm.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.util.Date;

/**
 * 表 zysj.tcm_consult_session 的实体。
 */
@Data
public class TcmConsultation {
    private Long id;
    private String ownerId;
    private String patientName;
    private String gender;
    private Integer age;
    private String chiefComplaint;
    private String presentIllness;
    private String inspection;
    private String auscultation;
    private String inquiry;
    private String palpation;
    private String status;

    @JsonIgnore
    private String analysisJson;

    private Integer recommendationCount;
    private Date createdAt;
    private Date updatedAt;
    private Date analyzedAt;
    private Date completedAt;
}
