package com.platform.aix.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.platform.aix.common.datacommon.db.domain.Prescription;
import com.platform.aix.common.datacommon.db.service.TCMService;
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
@RequestMapping("/api/tcm")
@Tag(name = "中医药方", description = "中医药方管理接口")
public class TCMController {

    @Autowired
    private TCMService tcmService;

    @Operation(summary = "上传药方文件")
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        String fileName = tcmService.storeFile(file);
        return ResponseEntity.ok(Map.of(
                "fileName", fileName,
                "filePath", "/api/tcm/download/" + fileName
        ));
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

    @Operation(summary = "下载药方文件")
    @GetMapping("/download/{fileName:.+}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileName) {
        Resource resource = tcmService.loadFile(fileName);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
