package com.club.controller;

import com.club.common.Result;
import com.club.service.impl.UploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@Tag(name = "文件")
public class FileController {
    private final UploadService uploads;

    @PostMapping(value = "/api/files/upload", consumes = "multipart/form-data")
    @Operation(summary = "上传文件")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> postFilesUpload(@RequestPart MultipartFile file, @RequestParam String bizType) throws IOException {
        return Result.ok(uploads.upload(file, bizType));
    }
}
