package com.platform.aix.tcm.model;

import lombok.Data;

import java.util.Date;

@Data
public class TcmConsultationListItem {
    private Long id;
    private String ownerId;
    private String patientName;
    private String gender;
    private Integer age;
    private String chiefComplaint;
    private String status;
    private Integer recommendationCount;
    private Date createdAt;
    private Date updatedAt;
    private Date analyzedAt;
    private Date completedAt;
}
