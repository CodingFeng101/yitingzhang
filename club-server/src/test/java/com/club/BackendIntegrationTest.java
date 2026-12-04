package com.club;

import static org.assertj.core.api.Assertions.assertThat;

import com.club.util.ClubTime;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "CLUB_INTEGRATION_TESTS", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BackendIntegrationTest {
    @Autowired private TestRestTemplate http;
    @Autowired private JdbcTemplate db;

    @Test
    void clubAuditRollsBackAllChangesAndExistingTokenGetsNewRole() {
        String admin = login("admin");
        String username = register();
        String applicant = login(username);
        long applicantId = get("/api/auth/me", applicant).path("id").asLong();
        ok(HttpMethod.POST, "/api/clubs/apply", applicant,
                Map.of("name", username + "社团", "categoryId", 1, "description", "<p>活动介绍</p>"));
        long clubId = get("/api/clubs/my-applications", applicant).get(0).path("id").asLong();

        // 预插入同一成员，触发审核事务最后阶段的唯一键冲突。
        db.update("INSERT INTO club_member (club_id, user_id, status) VALUES (?, ?, 0)", clubId, applicantId);
        assertThat(call(HttpMethod.PUT, "/api/admin/clubs/" + clubId + "/audit", admin, Map.of("status", 1))
                .path("code").asInt()).isEqualTo(400);
        assertThat(db.queryForObject("SELECT status FROM club WHERE id = ?", Integer.class, clubId)).isZero();
        assertThat(get("/api/auth/me", applicant).path("role").asText()).isEqualTo("STUDENT");
        assertThat(db.queryForObject("SELECT COUNT(*) FROM message WHERE user_id = ? AND type = 'CLUB_AUDIT'",
                Long.class, applicantId)).isZero();

        db.update("DELETE FROM club_member WHERE club_id = ? AND user_id = ?", clubId, applicantId);
        ok(HttpMethod.PUT, "/api/admin/clubs/" + clubId + "/audit", admin, Map.of("status", 1));
        assertThat(get("/api/auth/me", applicant).path("role").asText()).isEqualTo("LEADER");
        assertThat(get("/api/leader/club", applicant).path("id").asLong()).isEqualTo(clubId);
        assertThat(db.queryForObject("SELECT position FROM club_member WHERE club_id = ? AND user_id = ?",
                String.class, clubId, applicantId)).isEqualTo("社长");
        assertThat(get("/api/messages", applicant).path("records").get(0).path("type").asText()).isEqualTo("CLUB_AUDIT");

        String student = login("student1");
        ok(HttpMethod.POST, "/api/clubs/" + clubId + "/join", student, Map.of("applyReason", "希望参与活动"));
        long memberId = get("/api/leader/members?status=0", applicant).path("records").get(0).path("id").asLong();
        ok(HttpMethod.PUT, "/api/leader/members/" + memberId + "/audit", applicant, Map.of("status", 1));
        assertThat(get("/api/clubs/" + clubId, student).path("myStatus").asInt()).isEqualTo(1);

        ok(HttpMethod.PUT, "/api/admin/clubs/" + clubId + "/status", admin, Map.of("status", 3));
        assertThat(call(HttpMethod.PUT, "/api/leader/club", applicant, Map.of("intro", "更新简介"))
                .path("msg").asText()).isEqualTo("社团已停用");
        ok(HttpMethod.DELETE, "/api/admin/clubs/" + clubId, admin, null);
        assertThat(get("/api/auth/me", applicant).path("role").asText()).isEqualTo("STUDENT");
    }

    @Test
    void concurrentSignupHonorsCapacityAndSignupRules() throws Exception {
        String admin = login("admin");
        String leader = login("leader1");
        long activity = publish(admin, leader, 1);
        List<String> students = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            students.add(login("student" + i));
        }
        String path = "/api/activities/" + activity + "/signup";
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(students.size());
        try {
            List<Callable<JsonNode>> requests = students.stream().<Callable<JsonNode>>map(token -> () -> {
                start.await();
                return call(HttpMethod.POST, path, token, Map.of());
            }).toList();
            var pending = requests.stream().map(executor::submit).toList();
            start.countDown();
            int winner = -1;
            for (int i = 0; i < pending.size(); i++) {
                var result = pending.get(i).get();
                if (result.path("code").asInt() == 200) {
                    assertThat(winner).isEqualTo(-1);
                    winner = i;
                } else {
                    assertThat(result.path("msg").asText()).isEqualTo("报名人数已满");
                }
            }
            assertThat(winner).isGreaterThanOrEqualTo(0);
            assertThat(call(HttpMethod.POST, path, students.get(winner), Map.of()).path("msg").asText())
                    .isEqualTo("您已报名该活动");
            assertThat(get("/api/activities/" + activity, students.get(winner)).path("mySignedUp").asBoolean()).isTrue();
            ok(HttpMethod.DELETE, path, students.get(winner), null);
            ok(HttpMethod.POST, path, students.get((winner + 1) % students.size()), Map.of());
        } finally {
            executor.shutdownNow();
            ok(HttpMethod.DELETE, "/api/admin/activities/" + activity, admin, null);
        }
    }

    @Test
    void checkinExpiryAndRulesLeadToRatingAndReadableExports() throws Exception {
        String admin = login("admin");
        String leader = login("leader1");
        String student = login("student1");
        long id = publish(admin, leader, 10);
        String activity = "/api/activities/" + id;
        String session = "/api/leader/activities/" + id + "/checkin-session";
        try {
            assertThat(call(HttpMethod.POST, activity + "/checkin", student, Map.of("code", "000000"))
                    .path("msg").asText()).isEqualTo("您未报名该活动");
            ok(HttpMethod.POST, activity + "/signup", student, Map.of("remark", "期待参加"));
            assertThat(call(HttpMethod.POST, activity + "/checkin", student, Map.of("code", "000000"))
                    .path("msg").asText()).isEqualTo("当前没有进行中的签到");
            db.update("""
                    UPDATE activity SET signup_end = DATE_SUB(NOW(), INTERVAL 3 MINUTE),
                      start_time = DATE_SUB(NOW(), INTERVAL 2 MINUTE) WHERE id = ?
                    """, id);
            JsonNode first = ok(HttpMethod.POST, session, leader, Map.of("durationMinutes", 10)).path("session");
            db.update("UPDATE checkin_session SET expire_time = DATE_SUB(NOW(), INTERVAL 1 SECOND) WHERE id = ?",
                    first.path("id").asLong());
            assertThat(get(session, leader).path("session").isNull()).isTrue();
            assertThat(call(HttpMethod.POST, activity + "/checkin", student, Map.of("code", first.path("code").asText()))
                    .path("msg").asText()).isEqualTo("当前没有进行中的签到");

            String code = ok(HttpMethod.POST, session, leader, Map.of("durationMinutes", 10))
                    .path("session").path("code").asText();
            assertThat(code).matches("[0-9]{6}");
            String wrongCode = code.equals("000000") ? "000001" : "000000";
            assertThat(call(HttpMethod.POST, activity + "/checkin", student, Map.of("code", wrongCode))
                    .path("msg").asText()).isEqualTo("签到码错误");
            ok(HttpMethod.POST, activity + "/checkin", student, Map.of("code", code));
            assertThat(call(HttpMethod.POST, activity + "/checkin", student, Map.of("code", code))
                    .path("msg").asText()).isEqualTo("您已签到");
            assertThat(get(session, leader).path("checkedInCount").asInt()).isEqualTo(1);
            assertThat(call(HttpMethod.DELETE, activity + "/signup", student, null).path("msg").asText())
                    .isEqualTo("已签到，不能取消报名");
            ok(HttpMethod.DELETE, session, leader, null);

            db.update("UPDATE activity SET end_time = DATE_SUB(NOW(), INTERVAL 1 MINUTE) WHERE id = ?", id);
            var empty = get(activity + "/comments", student);
            assertThat(empty.path("total").asInt()).isZero();
            assertThat(empty.path("avgRating").isNull()).isTrue();
            ok(HttpMethod.POST, activity + "/comments", student, Map.of("rating", 5, "content", "活动很精彩"));
            var detail = get(activity, student);
            assertThat(detail.path("phase").asText()).isEqualTo("ENDED");
            assertThat(detail.path("myCheckedIn").asBoolean()).isTrue();
            assertThat(detail.path("myCommented").asBoolean()).isTrue();
            assertThat(get(activity + "/comments", student).path("avgRating").asInt()).isEqualTo(5);

            var workbook = http.exchange("/api/leader/activities/" + id + "/signups/export",
                    HttpMethod.GET, entity(leader, null), byte[].class);
            assertThat(workbook.getHeaders().getFirst("Content-Disposition")).contains("filename*=UTF-8''");
            try (var xlsx = new XSSFWorkbook(new ByteArrayInputStream(workbook.getBody()))) {
                var sheet = xlsx.getSheet("报名名单");
                assertThat(sheet.getRow(0).getCell(1).getStringCellValue()).isEqualTo("姓名");
                assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("陈子涵");
                assertThat(sheet.getRow(1).getCell(7).getStringCellValue()).isEqualTo("是");
            }
        } finally {
            ok(HttpMethod.DELETE, "/api/admin/activities/" + id, admin, null);
        }
    }

    @Test
    void permissionsAndAllStatsRespondUsingDemoData() {
        String student = login("student1");
        String leader = login("leader1");
        String admin = login("admin");
        assertThat(call(HttpMethod.GET, "/api/auth/me", null, null).path("code").asInt()).isEqualTo(401);
        assertThat(call(HttpMethod.GET, "/api/admin/users", student, null).path("code").asInt()).isEqualTo(403);
        assertThat(call(HttpMethod.DELETE, "/api/leader/activities/2", leader, null).path("code").asInt()).isEqualTo(403);
        for (String path : List.of("overview", "activity-trend", "club-member-rank", "category-distribution", "activity-signup-rank")) {
            assertThat(get("/api/admin/stats/" + path, admin).size()).isPositive();
        }
        for (String path : List.of("overview", "activity-signups", "member-trend", "position-distribution")) {
            assertThat(get("/api/leader/stats/" + path, leader).size()).isPositive();
        }
        for (String path : List.of("me", "portal")) {
            assertThat(get("/api/stats/" + path, student).size()).isPositive();
        }
        assertThat(get("/api/admin/stats/activity-trend?months=12", admin).get(0).path("activityCount").asInt()).isZero();

        String username = register();
        String token = login(username);
        long id = get("/api/auth/me", token).path("id").asLong();
        ok(HttpMethod.PUT, "/api/admin/users/" + id + "/status", admin, Map.of("status", 0));
        assertThat(call(HttpMethod.GET, "/api/auth/me", token, null).path("code").asInt()).isEqualTo(401);
        ok(HttpMethod.DELETE, "/api/admin/users/" + id, admin, null);
        assertThat(http.getForEntity("/doc.html", String.class).getStatusCode().is2xxSuccessful()).isTrue();
    }

    private long publish(String admin, String leader, int capacity) {
        LocalDateTime now = ClubTime.now();
        String title = "集成测试活动-" + suffix();
        ok(HttpMethod.POST, "/api/leader/activities", leader, Map.of(
                "title", title, "content", "<p>活动详情</p>", "location", "活动中心",
                "signupStart", format(now.minusHours(1)), "signupEnd", format(now.plusHours(1)),
                "startTime", format(now.plusHours(2)), "endTime", format(now.plusHours(3)), "maxParticipants", capacity));
        long id = get("/api/leader/activities?keyword=" + title, leader)
                .path("records").get(0).path("id").asLong();
        ok(HttpMethod.PUT, "/api/admin/activities/" + id + "/audit", admin, Map.of("status", 1));
        return id;
    }

    private String register() {
        String username = "itest_" + suffix();
        ok(HttpMethod.POST, "/api/auth/register", null, Map.of(
                "username", username, "password", "123456", "realName", "集成测试学生", "role", "ADMIN"));
        return username;
    }

    private static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static String format(LocalDateTime time) {
        return ClubTime.FORMAT.format(time);
    }

    private String login(String username) {
        JsonNode data = ok(HttpMethod.POST, "/api/auth/login", null, Map.of("username", username, "password", "123456"));
        assertThat(data.path("user").has("password")).isFalse();
        return data.path("token").asText();
    }

    private JsonNode get(String path, String token) {
        return ok(HttpMethod.GET, path, token, null);
    }

    private JsonNode ok(HttpMethod method, String path, String token, Object body) {
        JsonNode result = call(method, path, token, body);
        assertThat(result.path("code").asInt()).as("%s %s 请求结果 %s", method, path, result).isEqualTo(200);
        return result.path("data");
    }

    private JsonNode call(HttpMethod method, String path, String token, Object body) {
        ResponseEntity<JsonNode> response = http.exchange(path, method, entity(token, body), JsonNode.class);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        return response.getBody();
    }

    private static HttpEntity<Object> entity(String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return new HttpEntity<>(body, headers);
    }
}
