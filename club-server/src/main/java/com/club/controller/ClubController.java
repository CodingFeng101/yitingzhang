package com.club.controller;

import com.club.annotation.RequireRole;
import com.club.common.PageResult;
import com.club.common.Result;
import com.club.dto.Requests.*;
import com.club.service.impl.ActivityService;
import com.club.service.impl.ClubService;
import com.club.service.impl.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "社团、分类与成员")
public class ClubController {
    private final ClubService clubs;
    private final ActivityService activities;
    private final ExportService exports;

    @GetMapping("/api/categories")
    @Operation(summary = "分类列表")
    public Result<List<Map<String, Object>>> getCategories() {
        return Result.ok(clubs.categories());
    }

    @PostMapping("/api/admin/categories")
    @Operation(summary = "新增分类")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> postAdminCategories(@Valid @RequestBody Category form) {
        clubs.saveCategory(null, form);
        return Result.ok(null);
    }

    @PutMapping("/api/admin/categories/{id}")
    @Operation(summary = "修改分类")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> putAdminCategoriesById(@PathVariable long id,
            @Valid @RequestBody Category form) {
        clubs.saveCategory(id, form);
        return Result.ok(null);
    }

    @DeleteMapping("/api/admin/categories/{id}")
    @Operation(summary = "删除分类")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> deleteAdminCategoriesById(@PathVariable long id) {
        clubs.deleteCategory(id);
        return Result.ok(null);
    }

    @GetMapping("/api/clubs")
    @Operation(summary = "社团列表")
    @SecurityRequirement(name = "bearerAuth")
    public Result<PageResult<Map<String, Object>>> getClubs(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(clubs.list(false, keyword, categoryId, null, sort, pageNum, pageSize));
    }

    @GetMapping("/api/clubs/{id}")
    @Operation(summary = "社团详情")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> getClubsById(@PathVariable long id) {
        return Result.ok(clubs.detail(id));
    }

    @GetMapping("/api/clubs/{id}/members")
    @Operation(summary = "社团成员")
    @SecurityRequirement(name = "bearerAuth")
    public Result<List<Map<String, Object>>> getClubsMembers(@PathVariable long id) {
        return Result.ok(clubs.publicMembers(id));
    }

    @GetMapping("/api/clubs/{id}/activities")
    @Operation(summary = "社团活动")
    @SecurityRequirement(name = "bearerAuth")
    public Result<PageResult<Map<String, Object>>> getClubsActivities(@PathVariable long id,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(activities.clubActivities(id, pageNum, pageSize));
    }

    @PostMapping("/api/clubs/apply")
    @Operation(summary = "申请创建社团")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> postClubsApply(@Valid @RequestBody ClubApplication form) {
        clubs.apply(null, form);
        return Result.ok(null);
    }

    @PutMapping("/api/clubs/apply/{id}")
    @Operation(summary = "重新提交社团申请")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> putClubsApplyById(@PathVariable long id,
            @Valid @RequestBody ClubApplication form) {
        clubs.apply(id, form);
        return Result.ok(null);
    }

    @GetMapping("/api/clubs/my-applications")
    @Operation(summary = "我的社团申请")
    @SecurityRequirement(name = "bearerAuth")
    public Result<List<Map<String, Object>>> getClubsMyApplications() {
        return Result.ok(clubs.applications());
    }

    @GetMapping("/api/clubs/joined")
    @Operation(summary = "已加入的社团")
    @SecurityRequirement(name = "bearerAuth")
    public Result<List<Map<String, Object>>> getClubsJoined() {
        return Result.ok(clubs.joined());
    }

    @PostMapping("/api/clubs/{id}/join")
    @Operation(summary = "申请加入社团")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> postClubsJoin(@PathVariable long id,
            @Valid @RequestBody(required = false) Join form) {
        clubs.join(id, form);
        return Result.ok(null);
    }

    @PostMapping("/api/clubs/{id}/quit")
    @Operation(summary = "退出社团")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> postClubsQuit(@PathVariable long id) {
        clubs.quit(id);
        return Result.ok(null);
    }

    @GetMapping("/api/leader/club")
    @Operation(summary = "我负责的社团")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Map<String, Object>> getLeaderClub() {
        return Result.ok(clubs.detail(clubs.leaderClub(false).getId()));
    }

    @PutMapping("/api/leader/club")
    @Operation(summary = "维护社团资料")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> putLeaderClub(@Valid @RequestBody ClubProfile form) {
        clubs.update(form);
        return Result.ok(null);
    }

    @GetMapping("/api/leader/members")
    @Operation(summary = "管理社团成员")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<PageResult<Map<String, Object>>> getLeaderMembers(@RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String position,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(clubs.members(status, keyword, position, pageNum, pageSize));
    }

    @PutMapping("/api/leader/members/{id}/audit")
    @Operation(summary = "审批入社申请")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> putLeaderMembersAudit(@PathVariable long id,
            @Valid @RequestBody Status form) {
        clubs.auditMember(id, form.status());
        return Result.ok(null);
    }

    @PutMapping("/api/leader/members/{id}/position")
    @Operation(summary = "设置成员职务")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> putLeaderMembersPosition(@PathVariable long id,
            @Valid @RequestBody Position form) {
        clubs.position(id, form);
        return Result.ok(null);
    }

    @DeleteMapping("/api/leader/members/{id}")
    @Operation(summary = "移除成员")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> deleteLeaderMembersById(@PathVariable long id) {
        clubs.removeMember(id);
        return Result.ok(null);
    }

    @GetMapping("/api/leader/members/export")
    @Operation(summary = "导出社团成员")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public void getLeaderMembersExport(HttpServletResponse response) throws IOException {
        exports.members(response);
    }

    @GetMapping("/api/admin/clubs")
    @Operation(summary = "管理社团列表")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<PageResult<Map<String, Object>>> getAdminClubs(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(clubs.list(true, keyword, categoryId, status, null, pageNum, pageSize));
    }

    @PutMapping("/api/admin/clubs/{id}/audit")
    @Operation(summary = "审核社团创建申请")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> putAdminClubsAudit(@PathVariable long id,
            @Valid @RequestBody Audit form) {
        clubs.audit(id, form);
        return Result.ok(null);
    }

    @PutMapping("/api/admin/clubs/{id}/status")
    @Operation(summary = "启用或停用社团")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> putAdminClubsStatus(@PathVariable long id,
            @Valid @RequestBody Status form) {
        clubs.changeStatus(id, form.status());
        return Result.ok(null);
    }

    @DeleteMapping("/api/admin/clubs/{id}")
    @Operation(summary = "删除社团")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> deleteAdminClubsById(@PathVariable long id) {
        clubs.delete(id);
        return Result.ok(null);
    }
}
