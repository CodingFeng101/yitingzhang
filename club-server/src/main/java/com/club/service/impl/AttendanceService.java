package com.club.service.impl;

import static com.club.util.Rules.*;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.club.common.PageResult;
import com.club.dto.Requests.Checkin;
import com.club.entity.Activity;
import com.club.entity.ActivitySignup;
import com.club.entity.CheckinSession;
import com.club.mapper.ActivitySignupMapper;
import com.club.mapper.CheckinSessionMapper;
import com.club.mapper.Sql;
import com.club.service.Queries;
import com.club.util.ClubTime;
import com.club.util.UserContext;
import com.club.vo.Vo;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AttendanceService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final ActivityService activities;
    private final ActivitySignupMapper signups;
    private final CheckinSessionMapper sessions;
    private final Queries query;

    public PageResult<Map<String, Object>> signups(long id, String keyword, Integer checkedIn, int pageNum, int pageSize) {
        activities.owned(id, false);
        if (checkedIn != null) {
            status(checkedIn, 0, 1);
        }
        return query.page(signupProjection(id).keyword(keyword, "u.real_name", "u.student_no")
                .equal("s.checked_in", checkedIn).append(" ORDER BY s.create_time, s.id"), pageNum, pageSize);
    }

    public List<Map<String, Object>> export(long id) {
        activities.owned(id, false);
        return query.rows(signupProjection(id).append(" ORDER BY s.create_time, s.id"));
    }

    @Transactional
    public void checkin(long id, Checkin form) {
        Activity activity = activities.lock(id);
        ActivitySignup signup = activities.signupOf(id, UserContext.id());
        require(activity != null && signup != null, "您未报名该活动");
        require(signup.getCheckedIn() == 0, "您已签到");
        LocalDateTime now = ClubTime.now();
        var session = activeSession(id, now);
        require(activity.getStatus() == 1 && session != null, "当前没有进行中的签到");
        require(session.getCode().equals(form.code()), "签到码错误");
        mark(signup.getId(), 1, now);
    }

    @Transactional
    public void manual(long id) {
        ActivitySignup initial = found(signups.selectById(id), "报名记录");
        Activity activity = activities.owned(initial.getActivityId(), true);
        ActivitySignup signup = found(signups.selectById(id), "报名记录");
        require(activity.getStatus() == 1, "只能为已发布活动补签");
        require(signup.getCheckedIn() == 0, "该报名记录已签到");
        mark(id, 2, ClubTime.now());
    }

    @Transactional
    public Map<String, Object> start(long id, com.club.dto.Requests.CheckinSession form) {
        Activity activity = activities.owned(id, true);
        LocalDateTime now = ClubTime.now();
        require(activity.getStatus() == 1 && !now.isBefore(activity.getStartTime()) && !now.isAfter(activity.getEndTime()),
                "仅进行中的活动可以发起签到");
        close(id);
        var session = new CheckinSession();
        session.setActivityId(id);
        session.setCode(String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000)));
        session.setStartTime(now);
        session.setExpireTime(now.plusMinutes(form.durationMinutes()));
        session.setStatus(1);
        sessions.insert(session);
        return state(id, now);
    }

    public Map<String, Object> state(long id) {
        activities.owned(id, false);
        return state(id, ClubTime.now());
    }

    @Transactional
    public void end(long id) {
        activities.owned(id, true);
        close(id);
    }

    private Map<String, Object> state(long id, LocalDateTime now) {
        var session = activeSession(id, now);
        Map<String, Object> current = session == null ? null : Vo.fields("id", session.getId(), "code", session.getCode(),
                "startTime", session.getStartTime(), "expireTime", session.getExpireTime(), "status", session.getStatus(),
                "remainSeconds", Duration.between(now, session.getExpireTime()).toSeconds());
        var counts = query.one(new Sql("""
                SELECT COUNT(*) AS signup_count, COUNT(CASE WHEN checked_in = 1 THEN 1 END) AS checked_in_count
                FROM activity_signup WHERE activity_id = ?
                """, id));
        var recent = query.rows(new Sql("""
                SELECT u.real_name, u.avatar, s.checkin_time FROM activity_signup s
                LEFT JOIN user u ON u.id = s.user_id AND u.deleted = 0
                WHERE s.activity_id = ? AND s.checked_in = 1 ORDER BY s.checkin_time DESC, s.id DESC LIMIT 10
                """, id));
        return Vo.fields("session", current, "signupCount", counts.get("signupCount"),
                "checkedInCount", counts.get("checkedInCount"), "recent", recent);
    }

    private CheckinSession activeSession(long id, LocalDateTime now) {
        return sessions.selectOne(Wrappers.<CheckinSession>lambdaQuery()
                .eq(CheckinSession::getActivityId, id)
                .eq(CheckinSession::getStatus, 1)
                .ge(CheckinSession::getExpireTime, now)
                .orderByDesc(CheckinSession::getId).last("LIMIT 1"));
    }

    private void close(long id) {
        query.execute(new Sql("UPDATE checkin_session SET status = 0 WHERE activity_id = ? AND status = 1", id));
    }

    private void mark(long id, int type, LocalDateTime now) {
        signups.update(Wrappers.<ActivitySignup>lambdaUpdate().eq(ActivitySignup::getId, id)
                .set(ActivitySignup::getCheckedIn, 1).set(ActivitySignup::getCheckinTime, now)
                .set(ActivitySignup::getCheckinType, type));
    }

    private Sql signupProjection(long id) {
        return new Sql("""
                SELECT s.id, s.activity_id, s.user_id, u.username, u.real_name, u.student_no, u.avatar,
                       u.college, u.major, u.phone, s.remark, s.checked_in, s.checkin_time, s.checkin_type, s.create_time
                FROM activity_signup s LEFT JOIN user u ON u.id = s.user_id AND u.deleted = 0 WHERE s.activity_id = ?
                """, id);
    }
}
