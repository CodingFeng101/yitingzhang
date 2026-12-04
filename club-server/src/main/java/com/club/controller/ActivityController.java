package com.club.controller;

import com.club.annotation.RequireRole;
import com.club.common.PageResult;
import com.club.common.Result;
import com.club.dto.Requests.*;
import com.club.service.impl.ActivityService;
import com.club.service.impl.AttendanceService;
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
@Tag(name = "活动、报名、签到与评价")
public class ActivityController {
    private final ActivityService activities;
    private final AttendanceService attendance;
    private final ExportService exports;

    @GetMapping("/api/activities")
    @Operation(summary = "门户活动列表")
    @SecurityRequirement(name = "bearerAuth")
    public Result<PageResult<Map<String, Object>>> getActivities(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long clubId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String phase,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(activities.portal(keyword, clubId, categoryId, phase, sort, pageNum, pageSize));
    }

    @GetMapping("/api/activities/{id}")
    @Operation(summary = "活动详情")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> getActivitiesById(@PathVariable long id) {
        return Result.ok(activities.detail(id));
    }

    @PostMapping("/api/activities/{id}/signup")
    @Operation(summary = "活动报名")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> postActivitiesSignup(@PathVariable long id,
            @Valid @RequestBody(required = false) Signup form) {
        activities.signup(id, form);
        return Result.ok(null);
    }

    @DeleteMapping("/api/activities/{id}/signup")
    @Operation(summary = "取消报名")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> deleteActivitiesSignup(@PathVariable long id) {
        activities.cancelSignup(id);
        return Result.ok(null);
    }

    @GetMapping("/api/activities/my-signups")
    @Operation(summary = "我报名的活动")
    @SecurityRequirement(name = "bearerAuth")
    public Result<PageResult<Map<String, Object>>> getActivitiesMySignups(@RequestParam(required = false) String phase,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(activities.mySignups(phase, pageNum, pageSize));
    }

    @PostMapping("/api/activities/{id}/checkin")
    @Operation(summary = "签到")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> postActivitiesCheckin(@PathVariable long id,
            @Valid @RequestBody Checkin form) {
        attendance.checkin(id, form);
        return Result.ok(null);
    }

    @GetMapping("/api/activities/{id}/photos")
    @Operation(summary = "活动照片列表")
    @SecurityRequirement(name = "bearerAuth")
    public Result<List<Map<String, Object>>> getActivitiesPhotos(@PathVariable long id) {
        return Result.ok(activities.photos(id));
    }

    @GetMapping("/api/activities/{id}/comments")
    @Operation(summary = "活动评价列表")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> getActivitiesComments(@PathVariable long id,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(activities.comments(id, pageNum, pageSize));
    }

    @PostMapping("/api/activities/{id}/comments")
    @Operation(summary = "评价活动")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> postActivitiesComments(@PathVariable long id,
            @Valid @RequestBody Comment form) {
        activities.comment(id, form);
        return Result.ok(null);
    }

    @GetMapping("/api/leader/activities")
    @Operation(summary = "本社团活动管理")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<PageResult<Map<String, Object>>> getLeaderActivities(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String phase,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(activities.manage(true, null, keyword, status, phase, pageNum, pageSize));
    }

    @PostMapping("/api/leader/activities")
    @Operation(summary = "提交活动审核")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> postLeaderActivities(@Valid @RequestBody ActivityForm form) {
        activities.publish(form);
        return Result.ok(null);
    }

    @PutMapping("/api/leader/activities/{id}")
    @Operation(summary = "修改活动")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> putLeaderActivitiesById(@PathVariable long id,
            @Valid @RequestBody ActivityForm form) {
        activities.update(id, form);
        return Result.ok(null);
    }

    @DeleteMapping("/api/leader/activities/{id}")
    @Operation(summary = "负责人删除活动")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> deleteLeaderActivitiesById(@PathVariable long id) {
        activities.delete(id, true);
        return Result.ok(null);
    }

    @PutMapping("/api/leader/activities/{id}/cancel")
    @Operation(summary = "取消活动")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> putLeaderActivitiesCancel(@PathVariable long id) {
        activities.cancel(id);
        return Result.ok(null);
    }

    @GetMapping("/api/leader/activities/{id}/signups")
    @Operation(summary = "活动报名名单")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<PageResult<Map<String, Object>>> getLeaderActivitiesSignups(@PathVariable long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer checkedIn,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(attendance.signups(id, keyword, checkedIn, pageNum, pageSize));
    }

    @GetMapping("/api/leader/activities/{id}/signups/export")
    @Operation(summary = "导出报名名单")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public void getLeaderActivitiesSignupsExport(@PathVariable long id,
            HttpServletResponse response) throws IOException {
        exports.signups(id, response);
    }

    @PutMapping("/api/leader/signups/{signupId}/checkin")
    @Operation(summary = "手动补签")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> putLeaderSignupsCheckin(@PathVariable long signupId) {
        attendance.manual(signupId);
        return Result.ok(null);
    }

    @PostMapping("/api/leader/activities/{id}/checkin-session")
    @Operation(summary = "发起签到")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Map<String, Object>> postLeaderActivitiesCheckinSession(@PathVariable long id,
            @Valid @RequestBody CheckinSession form) {
        return Result.ok(attendance.start(id, form));
    }

    @GetMapping("/api/leader/activities/{id}/checkin-session")
    @Operation(summary = "查询签到状态")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Map<String, Object>> getLeaderActivitiesCheckinSession(@PathVariable long id) {
        return Result.ok(attendance.state(id));
    }

    @DeleteMapping("/api/leader/activities/{id}/checkin-session")
    @Operation(summary = "结束签到")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> deleteLeaderActivitiesCheckinSession(@PathVariable long id) {
        attendance.end(id);
        return Result.ok(null);
    }

    @PostMapping("/api/leader/activities/{id}/photos")
    @Operation(summary = "添加活动照片")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<List<Map<String, Object>>> postLeaderActivitiesPhotos(@PathVariable long id,
            @Valid @RequestBody Photos form) {
        return Result.ok(activities.addPhotos(id, form));
    }

    @DeleteMapping("/api/leader/photos/{photoId}")
    @Operation(summary = "删除活动照片")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Void> deleteLeaderPhotosById(@PathVariable long photoId) {
        activities.deletePhoto(photoId);
        return Result.ok(null);
    }

    @GetMapping("/api/admin/activities")
    @Operation(summary = "管理活动列表")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<PageResult<Map<String, Object>>> getAdminActivities(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long clubId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String phase,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(activities.manage(false, clubId, keyword, status, phase, pageNum, pageSize));
    }

    @PutMapping("/api/admin/activities/{id}/audit")
    @Operation(summary = "审核活动")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> putAdminActivitiesAudit(@PathVariable long id,
            @Valid @RequestBody Audit form) {
        activities.audit(id, form);
        return Result.ok(null);
    }

    @DeleteMapping("/api/admin/activities/{id}")
    @Operation(summary = "管理员删除活动")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Void> deleteAdminActivitiesById(@PathVariable long id) {
        activities.delete(id, false);
        return Result.ok(null);
    }
}
