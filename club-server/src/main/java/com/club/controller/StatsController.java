package com.club.controller;

import com.club.annotation.RequireRole;
import com.club.common.Result;
import com.club.service.impl.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "数据统计")
public class StatsController {
    private final StatsService stats;

    @GetMapping("/api/admin/stats/overview")
    @Operation(summary = "管理员总览")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<Map<String, Object>> getAdminStatsOverview() {
        return Result.ok(stats.adminOverview());
    }

    @GetMapping("/api/admin/stats/activity-trend")
    @Operation(summary = "活动月度趋势")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<List<Map<String, Object>>> getAdminStatsActivityTrend(@RequestParam(defaultValue = "6") int months) {
        return Result.ok(stats.activityTrend(months));
    }

    @GetMapping("/api/admin/stats/club-member-rank")
    @Operation(summary = "社团成员排行")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<List<Map<String, Object>>> getAdminStatsClubMemberRank(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(stats.clubRank(limit));
    }

    @GetMapping("/api/admin/stats/category-distribution")
    @Operation(summary = "分类分布")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<List<Map<String, Object>>> getAdminStatsCategoryDistribution() {
        return Result.ok(stats.categoryDistribution());
    }

    @GetMapping("/api/admin/stats/activity-signup-rank")
    @Operation(summary = "活动报名排行")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("ADMIN")
    public Result<List<Map<String, Object>>> getAdminStatsActivitySignupRank(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(stats.activityRank(limit));
    }

    @GetMapping("/api/leader/stats/overview")
    @Operation(summary = "社团统计总览")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<Map<String, Object>> getLeaderStatsOverview() {
        return Result.ok(stats.leaderOverview());
    }

    @GetMapping("/api/leader/stats/activity-signups")
    @Operation(summary = "社团活动报名统计")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<List<Map<String, Object>>> getLeaderStatsActivitySignups(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(stats.leaderSignups(limit));
    }

    @GetMapping("/api/leader/stats/member-trend")
    @Operation(summary = "成员增长趋势")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<List<Map<String, Object>>> getLeaderStatsMemberTrend(@RequestParam(defaultValue = "6") int months) {
        return Result.ok(stats.memberTrend(months));
    }

    @GetMapping("/api/leader/stats/position-distribution")
    @Operation(summary = "成员职务分布")
    @SecurityRequirement(name = "bearerAuth")
    @RequireRole("LEADER")
    public Result<List<Map<String, Object>>> getLeaderStatsPositionDistribution() {
        return Result.ok(stats.positionDistribution());
    }

    @GetMapping("/api/stats/me")
    @Operation(summary = "个人统计")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> getStatsMe() {
        return Result.ok(stats.me());
    }

    @GetMapping("/api/stats/portal")
    @Operation(summary = "门户首页统计")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Map<String, Object>> getStatsPortal() {
        return Result.ok(stats.portal());
    }
}
