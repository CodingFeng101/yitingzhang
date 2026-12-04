package com.club.controller;

import com.club.annotation.RequireRole;
import com.club.common.PageResult;
import com.club.common.Result;
import com.club.dto.Requests.*;
import com.club.service.impl.AccountService;
import com.club.util.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "认证、个人资料与用户管理")
public class AccountController {
    private final AccountService accounts;

    @PostMapping("/api/auth/register")
    @Operation(summary = "注册")
    public Result<Void> postAuthRegister(@Valid @RequestBody Registration form) {
        accounts.register(form, false);
        return Result.ok(null);
    }

    @PostMapping("/api/auth/login")
    @Operation(summary = "登录")
    public Result<Map<String, Object>> postAuthLogin(@Valid @RequestBody Login form) {
        return Result.ok(accounts.login(form));
    }

    @PostMapping("/api/auth/logout")
    @Operation(summary = "退出登录")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> postAuthLogout() {
        return Result.ok(null);
    }

    @GetMapping("/api/auth/me")
    @Operation(summary = "当前用户资料")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> getAuthMe() {
        return Result.ok(accounts.user(UserContext.id()));
    }

    @PutMapping("/api/user/profile")
    @Operation(summary = "修改个人资料")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> putUserProfile(@Valid @RequestBody Profile form) {
        return Result.ok(accounts.profile(UserContext.id(), form, false));
    }

    @PutMapping("/api/user/password")
    @Operation(summary = "修改密码")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> putUserPassword(@Valid @RequestBody Password form) {
        accounts.password(form);
        return Result.ok(null);
    }

    @GetMapping("/api/admin/users")
    @Operation(summary = "用户列表")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<PageResult<Map<String, Object>>> getAdminUsers(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(accounts.list(keyword, role, status, pageNum, pageSize));
    }

    @PostMapping("/api/admin/users")
    @Operation(summary = "新增用户")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> postAdminUsers(@Valid @RequestBody Registration form) {
        accounts.register(form, true);
        return Result.ok(null);
    }

    @PutMapping("/api/admin/users/{id}")
    @Operation(summary = "修改用户")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> putAdminUsersById(@PathVariable long id,
            @Valid @RequestBody Profile form) {
        accounts.profile(id, form, true);
        return Result.ok(null);
    }

    @PutMapping("/api/admin/users/{id}/status")
    @Operation(summary = "启用或禁用用户")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> putAdminUsersStatus(@PathVariable long id,
            @Valid @RequestBody Status form) {
        accounts.status(id, form.status());
        return Result.ok(null);
    }

    @PutMapping("/api/admin/users/{id}/reset-password")
    @Operation(summary = "重置密码")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> putAdminUsersResetPassword(@PathVariable long id) {
        accounts.reset(id);
        return Result.ok(null);
    }

    @DeleteMapping("/api/admin/users/{id}")
    @Operation(summary = "删除用户")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> deleteAdminUsersById(@PathVariable long id) {
        accounts.delete(id);
        return Result.ok(null);
    }
}
