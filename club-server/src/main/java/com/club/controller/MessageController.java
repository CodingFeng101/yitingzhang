package com.club.controller;

import com.club.common.PageResult;
import com.club.common.Result;
import com.club.service.impl.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "站内消息")
public class MessageController {
    private final MessageService messages;

    @GetMapping("/api/messages")
    @Operation(summary = "消息列表")
    @SecurityRequirement(name = "bearerAuth")
    public Result<PageResult<Map<String, Object>>> getMessages(@RequestParam(required = false) Integer isRead,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(messages.list(isRead, type, pageNum, pageSize));
    }

    @GetMapping("/api/messages/unread-count")
    @Operation(summary = "未读消息数")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Long> getMessagesUnreadCount() {
        return Result.ok(messages.unread());
    }

    @PutMapping("/api/messages/{id}/read")
    @Operation(summary = "标为已读")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> putMessagesRead(@PathVariable long id) {
        messages.read(id);
        return Result.ok(null);
    }

    @PutMapping("/api/messages/read-all")
    @Operation(summary = "全部标为已读")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> putMessagesReadAll() {
        messages.readAll();
        return Result.ok(null);
    }

    @DeleteMapping("/api/messages/{id}")
    @Operation(summary = "删除消息")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> deleteMessagesById(@PathVariable long id) {
        messages.delete(id);
        return Result.ok(null);
    }
}
