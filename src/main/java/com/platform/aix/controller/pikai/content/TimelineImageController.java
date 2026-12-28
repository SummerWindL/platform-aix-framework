package com.platform.aix.controller.pikai.content;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.security.PikaiJwtAuthFilter;
import com.platform.aix.security.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 时间线图片上传：保存到 /uploads/timeline/，正文只存 URL，避免 base64 把正文与看板接口撑大。
 * 路径不在 /pikai/api 下，因此图片本身可通过普通 <img> 读取。
 */
@RestController
@RequirePermission("timeline:self")
@RequestMapping("pikai/api/image")
@Tag(name = "时间线图片上传", description = "把图片转为 URL，替代 data URL 内嵌")
public class TimelineImageController {

    private static final long MAX_UPLOAD_BYTES = 5L * 1024 * 1024;

    @Operation(summary = "上传时间线图片，返回可访问的 URL")
    @PostMapping(value = "upload", consumes = "multipart/form-data")
    public ApiResponse<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                                   HttpServletRequest request) {
        if (request.getAttribute(PikaiJwtAuthFilter.REQUEST_USER_ID_ATTR) == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择图片");
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new BusinessException(400, "图片大小不能超过 5MB");
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT).split(";")[0].trim();
        String ext;
        if ("image/jpeg".equals(contentType) || "image/jpg".equals(contentType)) {
            ext = "jpg";
        } else if ("image/png".equals(contentType)) {
            ext = "png";
        } else if ("image/webp".equals(contentType)) {
            ext = "webp";
        } else if ("image/gif".equals(contentType)) {
            ext = "gif";
        } else {
            throw new BusinessException(400, "仅支持 JPG / PNG / WebP / GIF 图片");
        }

        try {
            byte[] header = new byte[12];
            int read;
            try (InputStream in = file.getInputStream()) {
                read = in.read(header);
            }
            if (!looksLikeImage(header, read, ext)) {
                throw new BusinessException(400, "文件内容不是合法的图片");
            }

            Path dir = uploadDir();
            Files.createDirectories(dir);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(filename).normalize();
            if (!target.startsWith(dir)) {
                throw new BusinessException(400, "非法文件名");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }

            String relative = "/uploads/timeline/" + filename;
            String url = ServletUriComponentsBuilder.fromCurrentContextPath().path(relative).toUriString();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("url", url);
            data.put("path", relative);
            data.put("name", filename);
            data.put("size", file.getSize());
            return ApiResponse.success(data);
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            throw new BusinessException(500, "图片保存失败，请稍后重试");
        }
    }

    private Path uploadDir() {
        return Paths.get(System.getProperty("user.dir"), "uploads", "timeline").toAbsolutePath().normalize();
    }

    private boolean looksLikeImage(byte[] header, int read, String ext) {
        if (read < 4) return false;
        if ("jpg".equals(ext)) return (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8;
        if ("png".equals(ext)) {
            return (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G';
        }
        if ("gif".equals(ext)) return header[0] == 'G' && header[1] == 'I' && header[2] == 'F';
        if ("webp".equals(ext)) {
            return read >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
        }
        return false;
    }
}
