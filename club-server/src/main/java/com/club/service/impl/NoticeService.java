package com.club.service.impl;

import static com.club.util.Rules.*;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.club.common.BizException;
import com.club.common.PageResult;
import com.club.dto.Requests;
import com.club.entity.Notice;
import com.club.mapper.NoticeMapper;
import com.club.mapper.Sql;
import com.club.service.Queries;
import com.club.util.UserContext;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NoticeService {
    private static final String PROJECTION = """
            SELECT n.id, n.title, n.content, n.scope, n.club_id, c.name AS club_name,
                   n.publisher_id, u.real_name AS publisher_name, n.is_top, n.view_count, n.create_time
            FROM notice n LEFT JOIN club c ON c.id = n.club_id AND c.deleted = 0
            LEFT JOIN user u ON u.id = n.publisher_id AND u.deleted = 0 WHERE n.deleted = 0
            """;
    private static final String SORT = " ORDER BY n.is_top DESC, n.create_time DESC, n.id DESC";

    private final NoticeMapper notices;
    private final ClubService clubs;
    private final Queries query;

    public PageResult<Map<String, Object>> list(boolean admin, boolean leader, Integer scope, Long clubId,
                                                String keyword, int pageNum, int pageSize) {
        Sql sql = new Sql(PROJECTION);
        if (leader) {
            sql.and("n.scope = 1 AND n.club_id = ?", clubs.leaderClub(false).getId());
        } else if (!admin) {
            portalAccess(sql);
        }
        var result = query.page(sql.equal("n.scope", scope).equal("n.club_id", clubId)
                .keyword(keyword, "n.title", "n.content").append(SORT), pageNum, pageSize);
        return new PageResult<>(result.records().stream().map(this::summary).toList(),
                result.total(), result.pageNum(), result.pageSize());
    }

    public List<Map<String, Object>> latest() {
        return query.rows(portalAccess(new Sql(PROJECTION)).append(SORT + " LIMIT 5"))
                .stream().map(this::summary).toList();
    }

    public Map<String, Object> detail(long id) {
        Sql sql = new Sql(PROJECTION).and("n.id = ?", id);
        if (!UserContext.isAdmin()) {
            portalAccess(sql);
        }
        found(query.one(sql), "公告");
        query.execute(new Sql("UPDATE notice SET view_count = view_count + 1 WHERE id = ? AND deleted = 0", id));
        return found(query.one(sql), "公告");
    }

    @Transactional
    public void publish(boolean leader, Requests.Notice form) {
        Long clubId = leader ? clubs.leaderClub(true).getId() : null;
        String content = richText(form.content());
        Notice notice = new Notice();
        notice.setTitle(form.title().strip());
        notice.setContent(content);
        notice.setScope(leader ? 1 : 0);
        notice.setClubId(clubId);
        notice.setIsTop(form.isTop() == null ? 0 : form.isTop());
        notice.setPublisherId(UserContext.id());
        notices.insert(notice);
    }

    @Transactional
    public void update(long id, boolean leader, Requests.Notice form) {
        manageable(id, leader);
        notices.update(Wrappers.<Notice>lambdaUpdate().eq(Notice::getId, id).set(Notice::getTitle, form.title().strip())
                .set(Notice::getContent, richText(form.content())).set(form.isTop() != null, Notice::getIsTop, form.isTop()));
    }

    @Transactional
    public void delete(long id, boolean leader) {
        manageable(id, leader);
        notices.deleteById(id);
    }

    private Notice manageable(long id, boolean leader) {
        Long clubId = leader ? clubs.leaderClub(true).getId() : null;
        Notice notice = found(notices.selectOne(Wrappers.<Notice>lambdaQuery().eq(Notice::getId, id)
                .last("FOR UPDATE")), "公告");
        if (leader && (notice.getScope() != 1 || !clubId.equals(notice.getClubId()))) {
            throw BizException.forbidden();
        }
        return notice;
    }

    private Sql portalAccess(Sql sql) {
        return sql.and("""
                (n.scope = 0 OR (n.scope = 1 AND c.status = 1 AND EXISTS (
                   SELECT 1 FROM club_member m WHERE m.club_id = n.club_id AND m.user_id = ? AND m.status = 1
                )))
                """, UserContext.id());
    }

    private Map<String, Object> summary(Map<String, Object> row) {
        String text = Jsoup.parse((String) row.remove("content")).text();
        int length = Math.min(100, text.codePointCount(0, text.length()));
        row.put("summary", text.substring(0, text.offsetByCodePoints(0, length)));
        return row;
    }
}
