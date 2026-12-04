package com.club.service.impl;

import static com.club.util.Rules.*;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.club.common.BizException;
import com.club.common.PageResult;
import com.club.dto.Requests.*;
import com.club.entity.*;
import com.club.mapper.*;
import com.club.service.Queries;
import com.club.util.ClubTime;
import com.club.util.UserContext;
import com.club.vo.Vo;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ActivityService {
    private static final String PHASE = """
            CASE WHEN a.status <> 1 THEN NULL
                 WHEN CURRENT_TIMESTAMP < a.signup_start THEN 'NOT_STARTED'
                 WHEN CURRENT_TIMESTAMP <= a.signup_end THEN 'SIGNING_UP'
                 WHEN CURRENT_TIMESTAMP < a.start_time THEN 'SIGNUP_CLOSED'
                 WHEN CURRENT_TIMESTAMP <= a.end_time THEN 'ONGOING'
                 ELSE 'ENDED' END
            """;
    private static final Set<String> PHASES = Set.of("NOT_STARTED", "SIGNING_UP", "SIGNUP_CLOSED", "ONGOING", "ENDED");
    private static final String FIELDS = """
            SELECT a.id, a.club_id, c.name AS club_name, c.logo AS club_logo, a.title, a.cover, a.summary,
                   a.location, a.start_time, a.end_time, a.signup_start, a.signup_end, a.max_participants,
                   (SELECT COUNT(*) FROM activity_signup s WHERE s.activity_id = a.id) AS signup_count,
                   (SELECT COUNT(*) FROM activity_signup s WHERE s.activity_id = a.id AND s.checked_in = 1) AS checked_in_count,
                   a.plan_file_url, a.plan_file_name, a.status, a.audit_reason, a.view_count, a.create_time,
                   (SELECT ROUND(AVG(ac.rating), 2) FROM activity_comment ac WHERE ac.activity_id = a.id) AS avg_rating,
                   (SELECT COUNT(*) FROM activity_comment ac WHERE ac.activity_id = a.id) AS comment_count,
                   u.real_name AS publisher_name, (mine.id IS NOT NULL) AS my_signed_up,
                   (COALESCE(mine.checked_in, 0) = 1) AS my_checked_in, (mc.id IS NOT NULL) AS my_commented,
            """;
    private static final String FROM = """
             FROM activity a JOIN club c ON c.id = a.club_id AND c.deleted = 0
             LEFT JOIN user u ON u.id = a.publisher_id AND u.deleted = 0
             LEFT JOIN activity_signup mine ON mine.activity_id = a.id AND mine.user_id = ?
             LEFT JOIN activity_comment mc ON mc.activity_id = a.id AND mc.user_id = ?
             WHERE a.deleted = 0
            """;
    private static final String PHOTO_FIELDS = """
            SELECT id, activity_id, url, create_time FROM activity_photo
            """;

    private final ActivityMapper activities;
    private final ClubMapper clubs;
    private final ClubService clubService;
    private final ActivitySignupMapper signups;
    private final ActivityCommentMapper comments;
    private final ActivityPhotoMapper photos;
    private final MessageService messages;
    private final Queries query;

    public PageResult<Map<String, Object>> portal(String keyword, Long clubId, Long categoryId, String phase,
                                                  String sort, int pageNum, int pageSize) {
        Sql sql = projection("").and("a.status = 1 AND c.status = 1").keyword(keyword, "a.title", "a.summary")
                .equal("a.club_id", clubId).equal("c.category_id", categoryId);
        filterPhase(sql, phase);
        if ("hot".equals(sort)) {
            sql.append(" ORDER BY signup_count DESC, a.start_time DESC, a.id DESC");
        } else if ("upcoming".equals(sort)) {
            sql.and("a.end_time >= CURRENT_TIMESTAMP").append(" ORDER BY a.start_time, a.id");
        } else {
            sql.append(" ORDER BY a.start_time DESC, a.id DESC");
        }
        return page(sql, pageNum, pageSize);
    }

    public PageResult<Map<String, Object>> clubActivities(long clubId, int pageNum, int pageSize) {
        clubService.visible(clubId);
        return page(projection("").and("a.club_id = ? AND a.status = 1", clubId)
                .append(" ORDER BY a.start_time DESC, a.id DESC"), pageNum, pageSize);
    }

    public PageResult<Map<String, Object>> mySignups(String phase, int pageNum, int pageSize) {
        Sql sql = projection(", mine.create_time AS signup_time").and("mine.id IS NOT NULL");
        filterPhase(sql, phase);
        return page(sql.append(" ORDER BY mine.create_time DESC, a.id DESC"), pageNum, pageSize);
    }

    public PageResult<Map<String, Object>> manage(boolean leader, Long clubId, String keyword, Integer status,
                                                  String phase, int pageNum, int pageSize) {
        if (leader) {
            clubId = clubService.leaderClub(false).getId();
        }
        Sql sql = projection("").equal("a.club_id", clubId).equal("a.status", status).keyword(keyword, "a.title", "a.summary");
        filterPhase(sql, phase);
        return page(sql.append(" ORDER BY a.create_time DESC, a.id DESC"), pageNum, pageSize);
    }

    public List<Map<String, Object>> portalHighlights(boolean banners) {
        Sql sql = projection("").and("a.status = 1 AND c.status = 1");
        if (banners) {
            sql.and("a.start_time > CURRENT_TIMESTAMP AND a.cover IS NOT NULL AND a.cover <> ''")
                    .append(" ORDER BY a.start_time, a.id LIMIT 5");
        } else {
            sql.and("a.start_time >= CURRENT_TIMESTAMP").append(" ORDER BY a.start_time, a.id LIMIT 6");
        }
        return query.rows(sql).stream().map(this::flags).toList();
    }

    public Map<String, Object> detail(long id) {
        visible(id);
        query.execute(new Sql("UPDATE activity SET view_count = view_count + 1 WHERE id = ? AND deleted = 0", id));
        return flags(found(query.one(projection(", a.content").and("a.id = ?", id)), "活动"));
    }

    public Activity visible(long id) {
        Activity activity = found(activities.selectById(id), "活动");
        Club club = clubService.visible(activity.getClubId());
        if (activity.getStatus() != 1 && !UserContext.isAdmin() && club.getLeaderId() != UserContext.id()) {
            throw BizException.missing("活动");
        }
        return activity;
    }

    @Transactional
    public void publish(ActivityForm form) {
        Club club = clubService.leaderClub(true);
        Activity activity = new Activity();
        fill(activity, form);
        activity.setClubId(club.getId());
        activity.setPublisherId(UserContext.id());
        activity.setStatus(0);
        activities.insert(activity);
        messages.admins("有新的活动待审核", activity.getTitle(), activity.getId());
    }

    @Transactional
    public void update(long id, ActivityForm form) {
        Activity activity = owned(id, true);
        require(activity.getStatus() == 0 || activity.getStatus() == 2, "仅待审核或已驳回的活动可以修改");
        fill(activity, form);
        activities.update(Wrappers.<Activity>lambdaUpdate().eq(Activity::getId, id)
                .set(Activity::getTitle, activity.getTitle()).set(Activity::getCover, activity.getCover())
                .set(Activity::getSummary, activity.getSummary()).set(Activity::getContent, activity.getContent())
                .set(Activity::getLocation, activity.getLocation()).set(Activity::getStartTime, activity.getStartTime())
                .set(Activity::getEndTime, activity.getEndTime()).set(Activity::getSignupStart, activity.getSignupStart())
                .set(Activity::getSignupEnd, activity.getSignupEnd()).set(Activity::getMaxParticipants, activity.getMaxParticipants())
                .set(Activity::getPlanFileUrl, activity.getPlanFileUrl()).set(Activity::getPlanFileName, activity.getPlanFileName())
                .set(Activity::getStatus, 0).set(Activity::getAuditReason, null).set(Activity::getAuditTime, null));
        messages.admins("有新的活动待审核", activity.getTitle(), id);
    }

    @Transactional
    public void audit(long id, Audit form) {
        String reason = auditReason(form);
        Activity activity = found(lock(id), "活动");
        require(activity.getStatus() == 0, "仅待审核的活动可以审核");
        activities.update(Wrappers.<Activity>lambdaUpdate().eq(Activity::getId, id).set(Activity::getStatus, form.status())
                .set(Activity::getAuditReason, reason).set(Activity::getAuditTime, ClubTime.now()));
        messages.send(activity.getPublisherId(), "ACTIVITY_AUDIT", form.status() == 1 ? "活动审核已通过" : "活动审核已驳回",
                reason == null ? activity.getTitle() : reason, id);
    }

    @Transactional
    public void delete(long id, boolean leader) {
        Activity activity = leader ? owned(id, true) : found(lock(id), "活动");
        require(!leader || activity.getStatus() != 1 || signupCount(id) == 0, "已有学生报名，不能删除该活动");
        activities.deleteById(id);
        query.execute(new Sql("UPDATE checkin_session SET status = 0 WHERE activity_id = ? AND status = 1", id));
    }

    @Transactional
    public void cancel(long id) {
        Activity activity = owned(id, true);
        require(activity.getStatus() == 1 && !ClubTime.now().isAfter(activity.getEndTime()), "仅未结束的已发布活动可以取消");
        activities.update(Wrappers.<Activity>lambdaUpdate().eq(Activity::getId, id).set(Activity::getStatus, 3));
        query.execute(new Sql("UPDATE checkin_session SET status = 0 WHERE activity_id = ? AND status = 1", id));
        messages.activityCancelled(id, activity.getTitle());
    }

    @Transactional
    public void signup(long id, Signup form) {
        Activity activity = lock(id);
        Club club = activity == null ? null : clubs.selectById(activity.getClubId());
        require(activity != null && activity.getStatus() == 1 && club != null && club.getStatus() == 1,
                "活动不存在或未发布");
        LocalDateTime now = ClubTime.now();
        require(!now.isBefore(activity.getSignupStart()) && !now.isAfter(activity.getSignupEnd()), "不在报名时间内");
        require(signupOf(id, UserContext.id()) == null, "您已报名该活动");
        require(activity.getMaxParticipants() == 0 || signupCount(id) < activity.getMaxParticipants(), "报名人数已满");
        ActivitySignup signup = new ActivitySignup();
        signup.setActivityId(id);
        signup.setUserId(UserContext.id());
        signup.setRemark(form == null ? null : form.remark());
        try {
            signups.insert(signup);
        } catch (DuplicateKeyException error) {
            throw BizException.bad("您已报名该活动");
        }
    }

    @Transactional
    public void cancelSignup(long id) {
        Activity activity = found(lock(id), "活动");
        ActivitySignup signup = signupOf(id, UserContext.id());
        require(signup != null, "您未报名该活动");
        require(signup.getCheckedIn() == 0, "已签到，不能取消报名");
        require(ClubTime.now().isBefore(activity.getSignupEnd()), "报名已截止，不能取消报名");
        signups.deleteById(signup.getId());
    }

    public Map<String, Object> comments(long id, int pageNum, int pageSize) {
        visible(id);
        PageResult<Map<String, Object>> page = query.page(new Sql("""
                SELECT ac.id, ac.activity_id, ac.user_id, u.real_name, u.avatar, ac.rating, ac.content, ac.create_time
                FROM activity_comment ac LEFT JOIN user u ON u.id = ac.user_id AND u.deleted = 0
                WHERE ac.activity_id = ? ORDER BY ac.create_time DESC, ac.id DESC
                """, id), pageNum, pageSize);
        var average = query.one(new Sql("SELECT ROUND(AVG(rating), 2) AS avg_rating FROM activity_comment WHERE activity_id = ?", id));
        return Vo.fields("records", page.records(), "total", page.total(), "pageNum", page.pageNum(),
                "pageSize", page.pageSize(), "avgRating", average.get("avgRating"));
    }

    @Transactional
    public void comment(long id, Comment form) {
        Activity activity = found(lock(id), "活动");
        clubService.visible(activity.getClubId());
        require(activity.getStatus() == 1 && ClubTime.now().isAfter(activity.getEndTime()), "活动结束后才能评价");
        ActivitySignup signup = signupOf(id, UserContext.id());
        require(signup != null && signup.getCheckedIn() == 1, "签到后才能评价");
        ActivityComment comment = new ActivityComment();
        comment.setActivityId(id);
        comment.setUserId(UserContext.id());
        comment.setRating(form.rating());
        comment.setContent(form.content());
        try {
            comments.insert(comment);
        } catch (DuplicateKeyException error) {
            throw BizException.bad("您已评价过该活动");
        }
    }

    public List<Map<String, Object>> photos(long id) {
        visible(id);
        return query.rows(new Sql(PHOTO_FIELDS + "WHERE activity_id = ? ORDER BY create_time, id", id));
    }

    @Transactional
    public List<Map<String, Object>> addPhotos(long id, Photos form) {
        owned(id, true);
        long first = 0;
        long last = 0;
        for (String url : form.urls()) {
            ActivityPhoto photo = new ActivityPhoto();
            photo.setActivityId(id);
            photo.setUrl(url);
            photo.setUploaderId(UserContext.id());
            photos.insert(photo);
            last = photo.getId();
            if (first == 0) {
                first = last;
            }
        }
        return query.rows(new Sql(PHOTO_FIELDS + "WHERE activity_id = ? AND id BETWEEN ? AND ? ORDER BY id", id, first, last));
    }

    @Transactional
    public void deletePhoto(long photoId) {
        ActivityPhoto photo = found(photos.selectById(photoId), "照片");
        owned(photo.getActivityId(), true);
        photos.deleteById(photoId);
    }

    public Activity owned(long id, boolean write) {
        Club club = clubService.leaderClub(write);
        Activity activity = found(write ? lock(id) : activities.selectById(id), "活动");
        if (!club.getId().equals(activity.getClubId())) {
            throw BizException.forbidden();
        }
        return activity;
    }

    Activity lock(long id) {
        return activities.selectOne(Wrappers.<Activity>lambdaQuery().eq(Activity::getId, id).last("FOR UPDATE"));
    }

    ActivitySignup signupOf(long activityId, long userId) {
        return signups.selectOne(Wrappers.<ActivitySignup>lambdaQuery()
                .eq(ActivitySignup::getActivityId, activityId).eq(ActivitySignup::getUserId, userId));
    }

    private long signupCount(long activityId) {
        return signups.selectCount(Wrappers.<ActivitySignup>lambdaQuery().eq(ActivitySignup::getActivityId, activityId));
    }

    private Sql projection(String fields) {
        return new Sql(FIELDS + PHASE + " AS phase" + fields + FROM, UserContext.id(), UserContext.id());
    }

    private void filterPhase(Sql sql, String phase) {
        if (phase != null && !phase.isBlank()) {
            require(PHASES.contains(phase), "活动阶段参数无效");
            sql.and("(" + PHASE + ") = ?", phase);
        }
    }

    private PageResult<Map<String, Object>> page(Sql sql, int pageNum, int pageSize) {
        var result = query.page(sql, pageNum, pageSize);
        return new PageResult<>(result.records().stream().map(this::flags).toList(),
                result.total(), result.pageNum(), result.pageSize());
    }

    private Map<String, Object> flags(Map<String, Object> row) {
        for (String key : List.of("mySignedUp", "myCheckedIn", "myCommented")) {
            if (row.get(key) instanceof Number flag) {
                row.put(key, flag.intValue() != 0);
            }
        }
        return row;
    }

    private void fill(Activity activity, ActivityForm form) {
        require(form.signupStart().isBefore(form.signupEnd()), "报名开始时间必须早于报名结束时间");
        require(!form.signupEnd().isAfter(form.startTime()), "报名结束时间不能晚于活动开始时间");
        require(form.startTime().isBefore(form.endTime()), "活动开始时间必须早于活动结束时间");
        activity.setTitle(form.title().strip());
        activity.setCover(form.cover());
        activity.setSummary(form.summary());
        activity.setContent(richText(form.content()));
        activity.setLocation(form.location().strip());
        activity.setStartTime(form.startTime());
        activity.setEndTime(form.endTime());
        activity.setSignupStart(form.signupStart());
        activity.setSignupEnd(form.signupEnd());
        activity.setMaxParticipants(form.maxParticipants() == null ? 0 : form.maxParticipants());
        activity.setPlanFileUrl(form.planFileUrl());
        activity.setPlanFileName(form.planFileName());
    }
}
