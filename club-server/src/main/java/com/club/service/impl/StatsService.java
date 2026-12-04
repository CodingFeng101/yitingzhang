package com.club.service.impl;

import static com.club.util.Rules.require;

import com.club.mapper.Sql;
import com.club.service.Queries;
import com.club.util.ClubTime;
import com.club.util.UserContext;
import com.club.vo.Vo;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StatsService {
    private static final String SIGNUP_TOTALS = """
            LEFT JOIN (
                SELECT activity_id, COUNT(*) AS signup_count,
                       COUNT(CASE WHEN checked_in = 1 THEN 1 END) AS checked_in_count
                FROM activity_signup GROUP BY activity_id
            ) s ON s.activity_id = a.id
            """;
    private static final String FINISHED_RATE = """
            CAST(COALESCE(
                SUM(CASE WHEN a.status = 1 AND a.end_time < CURRENT_TIMESTAMP THEN s.checked_in_count ELSE 0 END)
                / NULLIF(SUM(CASE WHEN a.status = 1 AND a.end_time < CURRENT_TIMESTAMP THEN s.signup_count ELSE 0 END), 0),
                0) AS DECIMAL(8,4)) AS checkin_rate
            """;

    private final Queries query;
    private final ClubService clubs;
    private final ActivityService activities;
    private final NoticeService notices;

    public Map<String, Object> adminOverview() {
        return query.one(new Sql("""
                SELECT
                    (SELECT COUNT(*) FROM user WHERE deleted = 0) AS user_count,
                    (SELECT COUNT(*) FROM user WHERE deleted = 0 AND role = 'STUDENT') AS student_count,
                    (SELECT COUNT(*) FROM user WHERE deleted = 0 AND role = 'LEADER') AS leader_count,
                    (SELECT COUNT(*) FROM club WHERE deleted = 0 AND status = 1) AS club_count,
                    COUNT(*) AS activity_count, COALESCE(SUM(s.signup_count), 0) AS signup_count,
                    (SELECT COUNT(*) FROM club WHERE deleted = 0 AND status = 0) AS pending_club_count,
                    COUNT(CASE WHEN a.status = 0 THEN 1 END) AS pending_activity_count,
                    (SELECT COUNT(*) FROM user WHERE deleted = 0 AND create_time >= CURRENT_DATE) AS today_new_user_count,
                """ + FINISHED_RATE + " FROM activity a " + SIGNUP_TOTALS + " WHERE a.deleted = 0"));
    }

    public List<Map<String, Object>> activityTrend(int months) {
        List<String> periods = months(months);
        var rows = query.rows(new Sql("""
                SELECT DATE_FORMAT(a.start_time, '%Y-%m') AS month, COUNT(*) AS activity_count,
                       COALESCE(SUM(s.signup_count), 0) AS signup_count
                FROM activity a
                """ + SIGNUP_TOTALS + """
                WHERE a.deleted = 0 AND a.status = 1 AND a.start_time >= ? AND a.start_time < ?
                GROUP BY DATE_FORMAT(a.start_time, '%Y-%m')
                """, YearMonth.parse(periods.get(0)).atDay(1).atStartOfDay(),
                YearMonth.parse(periods.get(periods.size() - 1)).plusMonths(1).atDay(1).atStartOfDay()));
        return periods.stream().map(month -> rows.stream().filter(row -> month.equals(row.get("month"))).findFirst()
                .orElseGet(() -> Vo.fields("month", month, "activityCount", 0, "signupCount", 0))).toList();
    }

    public List<Map<String, Object>> clubRank(int limit) {
        positive(limit);
        return query.rows(new Sql("""
                SELECT c.id AS club_id, c.name, COUNT(m.id) AS member_count FROM club c
                LEFT JOIN club_member m ON m.club_id = c.id AND m.status = 1
                WHERE c.deleted = 0 AND c.status = 1 GROUP BY c.id, c.name
                ORDER BY member_count DESC, c.id LIMIT ?
                """, limit));
    }

    public List<Map<String, Object>> categoryDistribution() {
        return query.rows(new Sql("""
                SELECT cat.name, COUNT(DISTINCT c.id) AS club_count, COUNT(m.id) AS member_count
                FROM club_category cat LEFT JOIN club c ON c.category_id = cat.id AND c.status = 1 AND c.deleted = 0
                LEFT JOIN club_member m ON m.club_id = c.id AND m.status = 1
                GROUP BY cat.id, cat.name, cat.sort ORDER BY cat.sort, cat.id
                """));
    }

    public List<Map<String, Object>> activityRank(int limit) {
        positive(limit);
        return query.rows(new Sql("""
                SELECT a.id AS activity_id, a.title, c.name AS club_name, COALESCE(s.signup_count, 0) AS signup_count,
                       COALESCE(s.checked_in_count, 0) AS checked_in_count
                FROM activity a JOIN club c ON c.id = a.club_id AND c.deleted = 0
                """ + SIGNUP_TOTALS + """
                WHERE a.deleted = 0 AND a.status = 1 ORDER BY signup_count DESC, a.id LIMIT ?
                """, limit));
    }

    public Map<String, Object> leaderOverview() {
        long id = clubs.leaderClub(false).getId();
        return query.one(new Sql("""
                SELECT
                    (SELECT COUNT(*) FROM club_member WHERE club_id = ? AND status = 1) AS member_count,
                    (SELECT COUNT(*) FROM club_member WHERE club_id = ? AND status = 0) AS pending_member_count,
                    COUNT(*) AS activity_count, COUNT(CASE WHEN a.status = 0 THEN 1 END) AS pending_activity_count,
                    COALESCE(SUM(s.signup_count), 0) AS signup_total,
                    (SELECT ROUND(AVG(ac.rating), 2) FROM activity_comment ac JOIN activity aa ON aa.id = ac.activity_id
                        WHERE aa.club_id = ? AND aa.deleted = 0) AS avg_rating,
                """ + FINISHED_RATE + " FROM activity a " + SIGNUP_TOTALS + " WHERE a.club_id = ? AND a.deleted = 0",
                id, id, id, id));
    }

    public List<Map<String, Object>> leaderSignups(int limit) {
        positive(limit);
        return query.rows(new Sql("""
                SELECT a.id AS activity_id, a.title, COALESCE(s.signup_count, 0) AS signup_count,
                       COALESCE(s.checked_in_count, 0) AS checked_in_count, a.max_participants
                FROM (SELECT id, title, max_participants, start_time FROM activity
                      WHERE club_id = ? AND status = 1 AND deleted = 0 ORDER BY start_time DESC, id DESC LIMIT ?) a
                """ + SIGNUP_TOTALS + " ORDER BY a.start_time, a.id", clubs.leaderClub(false).getId(), limit));
    }

    public List<Map<String, Object>> memberTrend(int months) {
        long id = clubs.leaderClub(false).getId();
        List<String> periods = months(months);
        var rows = query.rows(new Sql("""
                SELECT DATE_FORMAT(join_time, '%Y-%m') AS month, COUNT(*) AS new_count FROM club_member
                WHERE club_id = ? AND status = 1 AND join_time IS NOT NULL
                GROUP BY DATE_FORMAT(join_time, '%Y-%m') ORDER BY month
                """, id));
        var counts = new java.util.HashMap<String, Long>();
        long total = 0;
        for (var row : rows) {
            String month = (String) row.get("month");
            long count = ((Number) row.get("newCount")).longValue();
            if (month.compareTo(periods.get(0)) < 0) {
                total += count;
            } else {
                counts.put(month, count);
            }
        }
        var result = new java.util.ArrayList<Map<String, Object>>();
        for (String period : periods) {
            long count = counts.getOrDefault(period, 0L);
            total += count;
            result.add(Vo.fields("month", period, "newCount", count, "totalCount", total));
        }
        return result;
    }

    public List<Map<String, Object>> positionDistribution() {
        return query.rows(new Sql("""
                SELECT position, COUNT(*) AS count FROM club_member
                WHERE club_id = ? AND status = 1 GROUP BY position ORDER BY count DESC, position
                """, clubs.leaderClub(false).getId()));
    }

    public Map<String, Object> me() {
        long id = UserContext.id();
        return query.one(new Sql("""
                SELECT
                    (SELECT COUNT(*) FROM club_member m JOIN club c ON c.id = m.club_id AND c.deleted = 0
                        WHERE m.user_id = ? AND m.status = 1) AS joined_club_count,
                    COUNT(s.id) AS signup_count, COUNT(CASE WHEN s.checked_in = 1 THEN 1 END) AS checked_in_count,
                    (SELECT COUNT(*) FROM activity_comment ac JOIN activity a ON a.id = ac.activity_id AND a.deleted = 0
                        WHERE ac.user_id = ?) AS comment_count,
                    (SELECT COUNT(*) FROM message WHERE user_id = ? AND is_read = 0) AS unread_message_count
                FROM activity_signup s JOIN activity a ON a.id = s.activity_id AND a.deleted = 0 WHERE s.user_id = ?
                """, id, id, id, id));
    }

    public Map<String, Object> portal() {
        var counts = query.one(new Sql("""
                SELECT
                    (SELECT COUNT(*) FROM club WHERE status = 1 AND deleted = 0) AS club_count,
                    COUNT(a.id) AS activity_count,
                    (SELECT COUNT(*) FROM user WHERE role = 'STUDENT' AND deleted = 0) AS student_count,
                    COALESCE(SUM(s.signup_count), 0) AS signup_count
                FROM activity a JOIN club c ON c.id = a.club_id AND c.status = 1 AND c.deleted = 0
                """ + SIGNUP_TOTALS + " WHERE a.deleted = 0 AND a.status = 1"));
        counts.put("banners", activities.portalHighlights(true));
        counts.put("hotClubs", clubs.hotClubs());
        counts.put("upcomingActivities", activities.portalHighlights(false));
        counts.put("latestNotices", notices.latest());
        return counts;
    }

    private List<String> months(int months) {
        require(months >= 1 && months <= 120, "月份数量须为 1–120");
        YearMonth current = YearMonth.from(ClubTime.now());
        return IntStream.range(0, months).mapToObj(i -> current.minusMonths(months - 1L - i).toString()).toList();
    }

    private void positive(int limit) {
        require(limit > 0, "条数必须大于 0");
    }
}
