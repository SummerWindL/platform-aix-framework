package com.platform.aix.tcm.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 创建问诊 / 提交四诊信息共用请求。
 * 创建时 chiefComplaint 必填；PUT intake 时所有字段均可省略（null=不修改）。
 */
@Data
@Schema(description = "中医问诊会话请求：主诉与望闻问切四诊输入")
public class TcmConsultationRequest {
    @Schema(description = "患者姓名，<=64 字符", example = "张女士")
    private String patientName;

    @Schema(description = "性别代码：MALE / FEMALE / OTHER / UNKNOWN", example = "FEMALE")
    private String gender;

    @Schema(description = "年龄，0-150", example = "35")
    private Integer age;

    @Schema(description = "主诉，必填，<=2000 字", example = "入睡困难、心悸乏力、纳差两周")
    private String chiefComplaint;

    @Schema(description = "现病史/发病经过，<=5000 字", example = "近两周工作劳累后出现...")
    private String presentIllness;

    @Schema(description = "望诊：面色、舌象等，<=5000 字", example = "面色少华，舌淡，苔薄白")
    private String inspection;

    @Schema(description = "闻诊：语声、气味等，<=5000 字", example = "语声低微")
    private String auscultation;

    @Schema(description = "问诊：寒热、汗、饮食、睡眠、二便等，<=5000 字", example = "入睡困难，易醒，纳差，乏力")
    private String inquiry;

    @Schema(description = "切诊：脉象、腹诊等，<=5000 字", example = "脉细弱")
    private String palpation;
}
