package com.platform.aix.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.platform.aix.common.datacommon.db.domain.Prescription;
import com.platform.aix.common.datacommon.db.service.TCMService;
import com.platform.aix.security.RequirePermission;
import org.elasticsearch.common.collect.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年03月24日 11:40
 * @Description 中医药方
 */
@RestController
@RequirePermission("tcm:consult")
@RequestMapping("/api/tcm")
@Tag(name = "中医药方", description = "中医药方管理接口")
public class TCMController {

    @Autowired
    private TCMService tcmService;

    @Operation(summary = "上传药方文件（已停用，返回 501）")
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(501).body(Map.of("code", 501, "message", "上传接口已停用：原实现为空，需补安全文件存储后再启用"));
    }

    @Operation(summary = "查询全部药方")
    @GetMapping
    public List<Prescription> getAllPrescriptions() {
        return tcmService.getAllPrescriptions();
    }

    @Operation(summary = "新增药方")
    @PostMapping
    public Prescription addPrescription(@RequestBody Prescription prescription) {
        return tcmService.savePrescription(prescription);
    }

    @Operation(summary = "更新药方")
    @PutMapping("/{id}")
    public Prescription updatePrescription(@PathVariable Long id, @RequestBody Prescription prescription) {
        return tcmService.updatePrescription(id, prescription);
    }

    @Operation(summary = "批量删除药方")
    @DeleteMapping
    public void deletePrescriptions(@RequestBody List<Long> ids) {
        tcmService.deletePrescriptions(ids);
    }

    @Operation(summary = "下载药方文件（已停用，返回 501）")
    @GetMapping("/download/{fileName:.+}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileName) {
        return ResponseEntity.status(501).build();
    }
}
