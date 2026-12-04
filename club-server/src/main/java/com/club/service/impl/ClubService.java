package com.club.service.impl;

import static com.club.util.Rules.*;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.club.common.BizException;
import com.club.common.PageResult;
import com.club.dto.Requests.Audit;
import com.club.dto.Requests.Category;
import com.club.dto.Requests.ClubApplication;
import com.club.dto.Requests.ClubProfile;
import com.club.dto.Requests.Join;
import com.club.dto.Requests.Position;
import com.club.entity.*;
import com.club.mapper.*;
import com.club.service.Queries;
import com.club.util.ClubTime;
import com.club.util.UserContext;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClubService {
    private static final String CLUB_FIELDS = """
            SELECT c.id, c.name, c.category_id, cat.name AS category_name, c.logo, c.cover, c.intro,
                   c.leader_id, u.real_name AS leader_name, u.avatar AS leader_avatar, c.apply_reason,
                   c.status, c.audit_reason, c.audit_time, c.create_time,
                   (SELECT COUNT(*) FROM club_member m WHERE m.club_id = c.id AND m.status = 1) AS member_count,
                   (SELECT COUNT(*) FROM activity a WHERE a.club_id = c.id AND a.status = 1 AND a.deleted = 0) AS activity_count,
                   mine.status AS my_status
            """;
    private static final String CLUB_FROM = """
             FROM club c JOIN club_category cat ON cat.id = c.category_id
             LEFT JOIN user u ON u.id = c.leader_id AND u.deleted = 0
             LEFT JOIN club_member mine ON mine.club_id = c.id AND mine.user_id = ?
             WHERE c.deleted = 0
            """;
    private static final Set<String> POSITIONS = Set.of("副社长", "部长", "干事", "成员");

    private final ClubMapper clubs;
    private final ClubCategoryMapper categories;
    private final ClubMemberMapper members;
    private final UserMapper users;
    private final ActivityMapper activities;
    private final NoticeMapper notices;
    private final MessageService messages;
    private final Queries query;

    public List<Map<String, Object>> categories() {
        return query.rows(new Sql("""
                SELECT cat.id, cat.name, cat.icon, cat.sort,
                       (SELECT COUNT(*) FROM club c WHERE c.category_id = cat.id AND c.status = 1
                           AND c.deleted = 0) AS club_count
                FROM club_category cat ORDER BY cat.sort, cat.id
                """));
    }

    public void saveCategory(Long id, Category form) {
        ClubCategory category = new ClubCategory();
        category.setName(form.name().strip());
        category.setIcon(form.icon());
        category.setSort(form.sort() == null ? 0 : form.sort());
        try {
            if (id == null) {
                categories.insert(category);
            } else {
                found(categories.selectById(id), "分类");
                categories.update(Wrappers.<ClubCategory>lambdaUpdate().eq(ClubCategory::getId, id)
                        .set(ClubCategory::getName, category.getName()).set(ClubCategory::getIcon, form.icon())
                        .set(ClubCategory::getSort, category.getSort()));
            }
        } catch (DuplicateKeyException error) {
            throw BizException.bad("分类名称已存在");
        }
    }

    @Transactional
    public void deleteCategory(long id) {
        lockCategory(id);
        require(clubs.selectCount(Wrappers.<Club>lambdaQuery().eq(Club::getCategoryId, id)) == 0, "该分类下还有社团，无法删除");
        categories.deleteById(id);
    }

    public PageResult<Map<String, Object>> list(boolean admin, String keyword, Long categoryId, Integer status,
                                                String sort, int pageNum, int pageSize) {
        Sql sql = projection(admin ? ", c.description" : "")
                .keyword(keyword, "c.name", "c.intro").equal("c.category_id", categoryId)
                .equal("c.status", admin ? status : Integer.valueOf(1));
        sql.append(!admin && !"new".equals(sort) ? " ORDER BY member_count DESC, c.id DESC"
                : " ORDER BY c.create_time DESC, c.id DESC");
        return query.page(sql, pageNum, pageSize);
    }

    public List<Map<String, Object>> hotClubs() {
        return query.rows(projection("").and("c.status = 1").append(" ORDER BY member_count DESC, c.id DESC LIMIT 6"));
    }

    public Map<String, Object> detail(long id) {
        visible(id);
        return found(query.one(projection(", c.description").and("c.id = ?", id)), "社团");
    }

    public Club visible(long id) {
        Club club = found(clubs.selectById(id), "社团");
        if (club.getStatus() != 1 && club.getLeaderId() != UserContext.id() && !UserContext.isAdmin()) {
            throw BizException.missing("社团");
        }
        return club;
    }

    public List<Map<String, Object>> applications() {
        return query.rows(projection(", c.description").and("c.leader_id = ?", UserContext.id())
                .append(" ORDER BY c.create_time DESC, c.id DESC"));
    }

    public List<Map<String, Object>> joined() {
        return query.rows(projection(", c.description, mine.position, mine.join_time").and("mine.status = 1")
                .append(" ORDER BY mine.join_time DESC, c.id DESC"));
    }

    @Transactional
    public void apply(Long id, ClubApplication form) {
        User applicant = lockUser(UserContext.id());
        require(!"LEADER".equals(applicant.getRole()), "您已负责一个社团");
        if (!"STUDENT".equals(applicant.getRole())) {
            throw BizException.forbidden();
        }
        require(clubs.selectCount(Wrappers.<Club>lambdaQuery().eq(Club::getLeaderId, applicant.getId())
                .eq(Club::getStatus, 0)) == 0, "您已有待审核的社团申请");

        Club club = new Club();
        if (id != null) {
            club = lockClub(id);
            if (!club.getLeaderId().equals(applicant.getId())) {
                throw BizException.forbidden();
            }
            require(club.getStatus() == 2, "仅已驳回的申请可以重新提交");
        }
        lockCategory(form.categoryId());
        club.setName(form.name().strip());
        club.setCategoryId(form.categoryId());
        club.setLogo(form.logo());
        club.setIntro(form.intro());
        club.setDescription(richText(form.description()));
        club.setApplyReason(form.applyReason());
        club.setLeaderId(applicant.getId());
        club.setStatus(0);
        try {
            if (id == null) {
                clubs.insert(club);
            } else {
                clubs.update(Wrappers.<Club>lambdaUpdate().eq(Club::getId, id)
                        .set(Club::getName, club.getName()).set(Club::getCategoryId, club.getCategoryId())
                        .set(Club::getLogo, club.getLogo()).set(Club::getIntro, club.getIntro())
                        .set(Club::getDescription, club.getDescription()).set(Club::getApplyReason, club.getApplyReason())
                        .set(Club::getStatus, 0).set(Club::getAuditReason, null).set(Club::getAuditTime, null));
            }
        } catch (DuplicateKeyException error) {
            throw BizException.bad("社团名称已存在");
        }
        messages.admins("有新的社团申请待审核", club.getName(), club.getId());
    }

    @Transactional
    public void audit(long id, Audit form) {
        String reason = auditReason(form);
        Club initial = found(clubs.selectById(id), "社团");
        User applicant = form.status() == 1 ? lockUser(initial.getLeaderId()) : null;
        Club club = lockClub(id);
        require(club.getStatus() == 0, "仅待审核的社团可以审核");
        var now = ClubTime.now();
        clubs.update(Wrappers.<Club>lambdaUpdate().eq(Club::getId, id).set(Club::getStatus, form.status())
                .set(Club::getAuditTime, now).set(Club::getAuditReason, reason));
        if (applicant != null) {
            require(applicant.getStatus() == 1 && "STUDENT".equals(applicant.getRole()), "申请人无法成为负责人");
            users.update(Wrappers.<User>lambdaUpdate().eq(User::getId, applicant.getId()).set(User::getRole, "LEADER"));
            ClubMember member = new ClubMember();
            member.setClubId(id);
            member.setUserId(applicant.getId());
            member.setStatus(1);
            member.setPosition("社长");
            member.setJoinTime(now);
            members.insert(member);
        }
        String title = form.status() == 1 ? "社团申请已通过" : "社团申请已驳回";
        messages.send(club.getLeaderId(), "CLUB_AUDIT", title, reason == null ? club.getName() : reason, id);
    }

    @Transactional
    public void changeStatus(long id, int status) {
        status(status, 1, 3);
        Club club = lockClub(id);
        require(club.getStatus() == 1 || club.getStatus() == 3, "仅已通过审核的社团可以启用或停用");
        clubs.update(Wrappers.<Club>lambdaUpdate().eq(Club::getId, id).set(Club::getStatus, status));
    }

    @Transactional
    public void delete(long id) {
        Club initial = found(clubs.selectById(id), "社团");
        users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getId, initial.getLeaderId()).last("FOR UPDATE"));
        Club club = lockClub(id);
        clubs.deleteById(id);
        activities.delete(Wrappers.<Activity>lambdaQuery().eq(Activity::getClubId, id));
        notices.delete(Wrappers.<Notice>lambdaQuery().eq(Notice::getClubId, id));
        query.execute(new Sql("""
                UPDATE checkin_session s JOIN activity a ON a.id = s.activity_id
                SET s.status = 0 WHERE a.club_id = ? AND s.status = 1
                """, id));
        if (club.getStatus() == 1 || club.getStatus() == 3) {
            users.update(Wrappers.<User>lambdaUpdate().eq(User::getId, club.getLeaderId())
                    .eq(User::getRole, "LEADER").set(User::getRole, "STUDENT"));
        }
    }

    public Club leaderClub(boolean write) {
        var filter = Wrappers.<Club>lambdaQuery().eq(Club::getLeaderId, UserContext.id())
                .in(Club::getStatus, 1, 3).last(write ? "LIMIT 1 FOR UPDATE" : "LIMIT 1");
        Club club = clubs.selectOne(filter);
        if (club == null) {
            throw BizException.forbidden();
        }
        require(!write || club.getStatus() == 1, "社团已停用");
        return club;
    }

    @Transactional
    public void update(ClubProfile form) {
        long id = leaderClub(true).getId();
        if (form.categoryId() != null) {
            lockCategory(form.categoryId());
        }
        var changes = Wrappers.<Club>lambdaUpdate().eq(Club::getId, id)
                .set(form.logo() != null, Club::getLogo, emptyToNull(form.logo()))
                .set(form.cover() != null, Club::getCover, emptyToNull(form.cover()))
                .set(form.intro() != null, Club::getIntro, emptyToNull(form.intro()))
                .set(form.description() != null, Club::getDescription, richText(form.description()))
                .set(form.categoryId() != null, Club::getCategoryId, form.categoryId());
        if (changes.getSqlSet() != null) {
            clubs.update(changes);
        }
    }

    public List<Map<String, Object>> publicMembers(long id) {
        visible(id);
        return query.rows(memberProjection(id, true).and("m.status = 1").append(memberOrder()));
    }

    public List<Map<String, Object>> exportMembers() {
        return query.rows(memberProjection(leaderClub(false).getId(), false).and("m.status = 1").append(memberOrder()));
    }

    public PageResult<Map<String, Object>> members(Integer status, String keyword, String position, int pageNum, int pageSize) {
        return query.page(memberProjection(leaderClub(false).getId(), false).equal("m.status", status)
                .equal("m.position", position).keyword(keyword, "u.real_name", "u.student_no").append(memberOrder()),
                pageNum, pageSize);
    }

    @Transactional
    public void join(long id, Join form) {
        lockUser(UserContext.id());
        Club club = lockClub(id);
        require(club.getStatus() == 1, "社团未开放申请");
        ClubMember member = memberOf(id, UserContext.id());
        String reason = form == null ? null : form.applyReason();
        if (member == null) {
            member = new ClubMember();
            member.setClubId(id);
            member.setUserId(UserContext.id());
            member.setApplyReason(reason);
            members.insert(member);
        } else {
            require(member.getStatus() != 1, "您已是该社团成员");
            require(member.getStatus() != 0, "申请正在审批中");
            members.update(Wrappers.<ClubMember>lambdaUpdate().eq(ClubMember::getId, member.getId())
                    .set(ClubMember::getStatus, 0).set(ClubMember::getApplyReason, reason)
                    .set(ClubMember::getPosition, "成员").set(ClubMember::getJoinTime, null));
        }
        messages.send(club.getLeaderId(), "SYSTEM", "有新的入社申请", club.getName(), id);
    }

    @Transactional
    public void quit(long id) {
        Club club = lockClub(id);
        require(club.getLeaderId() != UserContext.id(), "社长不能退出社团");
        ClubMember member = memberOf(id, UserContext.id());
        require(member != null && member.getStatus() == 1, "您不是该社团成员");
        members.deleteById(member.getId());
    }

    @Transactional
    public void auditMember(long id, int status) {
        status(status, 1, 2);
        ClubMember member = ownedMember(id);
        require(member.getStatus() == 0, "仅待审批的申请可以处理");
        members.update(Wrappers.<ClubMember>lambdaUpdate().eq(ClubMember::getId, id)
                .set(ClubMember::getStatus, status).set(ClubMember::getJoinTime, status == 1 ? ClubTime.now() : null));
        messages.send(member.getUserId(), "MEMBER_AUDIT", status == 1 ? "入社申请已通过" : "入社申请已驳回",
                null, member.getClubId());
    }

    @Transactional
    public void position(long id, Position form) {
        ClubMember member = ownedMember(id);
        require(member.getUserId() != UserContext.id(), "不能修改社长职务");
        require(POSITIONS.contains(form.position()), "请选择有效职务");
        require(member.getStatus() == 1, "只能设置已加入成员的职务");
        members.update(Wrappers.<ClubMember>lambdaUpdate().eq(ClubMember::getId, id)
                .set(ClubMember::getPosition, form.position()));
    }

    @Transactional
    public void removeMember(long id) {
        ClubMember member = ownedMember(id);
        require(member.getUserId() != UserContext.id(), "不能移除自己");
        members.deleteById(id);
        messages.send(member.getUserId(), "MEMBER_REMOVED", "您已被移出社团", null, member.getClubId());
    }

    private ClubMember ownedMember(long id) {
        Club club = leaderClub(true);
        ClubMember member = found(members.selectById(id), "成员");
        if (!club.getId().equals(member.getClubId())) {
            throw BizException.forbidden();
        }
        return member;
    }

    private ClubMember memberOf(long clubId, long userId) {
        return members.selectOne(Wrappers.<ClubMember>lambdaQuery().eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, userId));
    }

    private Club lockClub(long id) {
        return found(clubs.selectOne(Wrappers.<Club>lambdaQuery().eq(Club::getId, id).last("FOR UPDATE")), "社团");
    }

    private User lockUser(long id) {
        return found(users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getId, id).last("FOR UPDATE")), "用户");
    }

    private void lockCategory(long id) {
        found(categories.selectOne(Wrappers.<ClubCategory>lambdaQuery().eq(ClubCategory::getId, id).last("FOR UPDATE")), "分类");
    }

    private Sql projection(String extraFields) {
        return new Sql(CLUB_FIELDS + extraFields + CLUB_FROM, UserContext.id());
    }

    private Sql memberProjection(long id, boolean portal) {
        String phone = portal ? "NULL AS phone" : "u.phone";
        return new Sql("""
                SELECT m.id, m.club_id, m.user_id, u.username, u.real_name, u.student_no, u.avatar,
                       u.gender, u.college, u.major,
                """ + phone + """
                , m.position, m.apply_reason, m.status, m.join_time, m.create_time
                FROM club_member m JOIN user u ON u.id = m.user_id AND u.deleted = 0 WHERE m.club_id = ?
                """, id);
    }

    private String memberOrder() {
        return " ORDER BY CASE m.position WHEN '社长' THEN 0 WHEN '副社长' THEN 1 ELSE 2 END, m.join_time, m.id";
    }
}
