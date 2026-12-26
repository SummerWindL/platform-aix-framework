package com.platform.aix.tcm.controller;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.security.RequirePermission;
import com.platform.aix.tcm.model.TcmConsultationDetail;
import com.platform.aix.tcm.model.TcmConsultationPage;
import com.platform.aix.tcm.model.TcmConsultationRequest;
import com.platform.aix.tcm.service.TcmConsultationService;
import com.platform.aix.tcm.security.TcmAccessContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 中医问诊会话接口。
 * 创建时录入主诉与（可选的）望闻问切信息，服务端立即做规则匹配；
 * 之后可以补充四诊、重新分析、完成或删除。
 */
@RestController
@RequirePermission("tcm:consult")
@RequestMapping("/api/tcm/consultation")
@RequiredArgsConstructor
@Tag(name = "中医问诊-会话", description = "中医问诊会话、四诊信息、规则匹配与归档")
public class TcmConsultationController {

    private final TcmConsultationService consultationService;

    @Operation(summary = "创建问诊会话并立即分析",
            description = "主诉必填；其他字段可选。创建后状态为 ANALYZED，analysis 是本次规则匹配快照。")
    @PostMapping("/sessions")
    public ApiResponse<TcmConsultationDetail> create(@RequestBody TcmConsultationRequest request, HttpServletRequest http) {
        return ApiResponse.success(consultationService.create(request, TcmAccessContext.from(http)));
    }

    @Operation(summary = "分页查询问诊会话")
    @GetMapping("/sessions")
    public ApiResponse<TcmConsultationPage> list(
            @Parameter(description = "状态过滤：ANALYZED / COMPLETED")
            @RequestParam(required = false) String status,
            @Parameter(description = "患者姓名或主诉关键字")
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @Parameter(description = "仅 ADMIN 生效：true 时查看全部用户会话")
            @RequestParam(defaultValue = "false") boolean all,
            HttpServletRequest http) {
        return ApiResponse.success(consultationService.list(status, keyword, pageNum, pageSize, all, TcmAccessContext.from(http)));
    }

    @Operation(summary = "查询问诊会话详情")
    @GetMapping("/sessions/{id}")
    public ApiResponse<TcmConsultationDetail> detail(@PathVariable Long id, HttpServletRequest http) {
        return ApiResponse.success(consultationService.getDetail(id, TcmAccessContext.from(http)));
    }

    @Operation(summary = "提交或修改四诊信息并重新分析",
            description = "只更新请求中非 null 的字段；状态必须是 ANALYZED，完成后不允许修改。")
    @PutMapping("/sessions/{id}/intake")
    public ApiResponse<TcmConsultationDetail> updateIntake(@PathVariable Long id,
                                                           @RequestBody TcmConsultationRequest request,
                                                           HttpServletRequest http) {
        return ApiResponse.success(consultationService.updateIntake(id, request, TcmAccessContext.from(http)));
    }

    @Operation(summary = "用当前输入重新执行规则匹配",
            description = "不改变问诊输入，只重新计算 analysis_json、评分和 matchedTerms。")
    @PostMapping("/sessions/{id}/reanalyze")
    public ApiResponse<TcmConsultationDetail> reanalyze(@PathVariable Long id, HttpServletRequest http) {
        return ApiResponse.success(consultationService.reanalyze(id, TcmAccessContext.from(http)));
    }

    @Operation(summary = "完成问诊（归档）")
    @PostMapping("/sessions/{id}/complete")
    public ApiResponse<TcmConsultationDetail> complete(@PathVariable Long id, HttpServletRequest http) {
        return ApiResponse.success(consultationService.complete(id, TcmAccessContext.from(http)));
    }

    @Operation(summary = "删除问诊会话")
    @DeleteMapping("/sessions/{id}")
    public ApiResponse<String> delete(@PathVariable Long id, HttpServletRequest http) {
        consultationService.delete(id, TcmAccessContext.from(http));
        return ApiResponse.success("删除成功");
    }
}
