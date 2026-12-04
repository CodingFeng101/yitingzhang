package com.club.controller;

import com.club.annotation.RequireRole;
import com.club.common.PageResult;
import com.club.common.Result;
import com.club.dto.Requests.*;
import com.club.service.impl.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "公告")
public class NoticeController {
    private final NoticeService notices;

    @GetMapping("/api/notices")
    @Operation(summary = "门户公告列表")
    @SecurityRequirement(name = "bearerAuth")
    public Result<PageResult<Map<String, Object>>> getNotices(@RequestParam(required = false) Integer scope,
            @RequestParam(required = false) Long clubId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(notices.list(false, false, scope, clubId, keyword, pageNum, pageSize));
    }

    @GetMapping("/api/notices/{id}")
    @Operation(summary = "公告详情")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> getNoticesById(@PathVariable long id) {
        return Result.ok(notices.detail(id));
    }

    @GetMapping("/api/admin/notices")
    @Operation(summary = "管理公告列表")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<PageResult<Map<String, Object>>> getAdminNotices(@RequestParam(required = false) Integer scope,
            @RequestParam(required = false) Long clubId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(notices.list(true, false, scope, clubId, keyword, pageNum, pageSize));
    }

    @PostMapping("/api/admin/notices")
    @Operation(summary = "发布全局公告")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> postAdminNotices(@Valid @RequestBody Notice form) {
        notices.publish(false, form);
        return Result.ok(null);
    }

    @PutMapping("/api/admin/notices/{id}")
    @Operation(summary = "修改全局公告")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> putAdminNoticesById(@PathVariable long id,
            @Valid @RequestBody Notice form) {
        notices.update(id, false, form);
        return Result.ok(null);
    }

    @DeleteMapping("/api/admin/notices/{id}")
    @Operation(summary = "管理员删除公告")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> deleteAdminNoticesById(@PathVariable long id) {
        notices.delete(id, false);
        return Result.ok(null);
    }

    @GetMapping("/api/leader/notices")
    @Operation(summary = "本社团公告列表")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<PageResult<Map<String, Object>>> getLeaderNotices(@RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(notices.list(false, true, null, null, null, pageNum, pageSize));
    }

    @PostMapping("/api/leader/notices")
    @Operation(summary = "发布社团公告")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> postLeaderNotices(@Valid @RequestBody Notice form) {
        notices.publish(true, form);
        return Result.ok(null);
    }

    @PutMapping("/api/leader/notices/{id}")
    @Operation(summary = "修改社团公告")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> putLeaderNoticesById(@PathVariable long id,
            @Valid @RequestBody Notice form) {
        notices.update(id, true, form);
        return Result.ok(null);
    }

    @DeleteMapping("/api/leader/notices/{id}")
    @Operation(summary = "删除社团公告")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> deleteLeaderNoticesById(@PathVariable long id) {
        notices.delete(id, true);
        return Result.ok(null);
    }
}
