package com.dimbox.user.controller;

import com.dimbox.common.exception.BizException;
import com.dimbox.common.result.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Paths;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/user/avatar")
public class UploadController {

    // 允许的扩展名白名单
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");

    @Value("${dimbox.upload.dir:./uploads/}")
    private String uploadDir;

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "文件不能为空");
        }

        String original = file.getOriginalFilename();
        String ext = original == null ? "" :
                original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(400, "仅支持 jpg/png/webp");
        }

        String filename = UUID.randomUUID() + "." + ext;

        File dir = Paths.get(uploadDir).toAbsolutePath().toFile();
        if (!dir.exists()) {
            dir.mkdirs();
        }
        file.transferTo(new File(dir, filename));

        return Result.success(Map.of("url", "/api/user/uploads/" + filename));
    }
}
