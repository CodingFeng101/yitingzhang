package com.club.service.impl;

import static com.club.util.Rules.*;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.club.common.BizException;
import com.club.common.PageResult;
import com.club.dto.Requests.*;
import com.club.entity.Club;
import com.club.entity.User;
import com.club.mapper.ClubMapper;
import com.club.mapper.Sql;
import com.club.mapper.UserMapper;
import com.club.service.Queries;
import com.club.util.ClubTime;
import com.club.util.JwtTokens;
import com.club.util.UserContext;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {
    private static final String USER_QUERY = """
            SELECT u.id, u.username, u.real_name, u.student_no, u.gender, u.avatar, u.phone, u.email,
                   u.college, u.major, u.bio, u.role, u.status, c.id AS club_id, c.name AS club_name,
                   u.last_login_time, u.create_time
            FROM user u LEFT JOIN club c ON u.role = 'LEADER' AND c.leader_id = u.id
                 AND c.deleted = 0 AND c.status IN (1, 3)
            WHERE u.deleted = 0
            """;

    private final UserMapper users;
    private final ClubMapper clubs;
    private final Queries query;
    private final BCryptPasswordEncoder passwords;
    private final JwtTokens tokens;

    public void register(Registration form, boolean admin) {
        String role = admin && form.role() != null ? form.role() : "STUDENT";
        require("STUDENT".equals(role) || "ADMIN".equals(role), "负责人只能通过社团审核产生");
        User user = new User();
        user.setUsername(form.username());
        user.setPassword(encode(form.password()));
        user.setRealName(form.realName().strip());
        user.setStudentNo(emptyToNull(form.studentNo()));
        user.setGender(form.gender());
        user.setCollege(form.college());
        user.setMajor(form.major());
        user.setPhone(form.phone());
        user.setRole(role);
        try {
            users.insert(user);
        } catch (DuplicateKeyException error) {
            throw duplicateUser(error);
        }
    }

    public Map<String, Object> login(Login form) {
        User user = users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, form.username()));
        require(user != null && matches(form.password(), user.getPassword()), "用户名或密码错误");
        require(user.getStatus() == 1, "账号已被禁用，请联系管理员");
        users.update(Wrappers.<User>lambdaUpdate().eq(User::getId, user.getId())
                .set(User::getLastLoginTime, ClubTime.now()));
        return Map.of("token", tokens.issue(user.getId()), "user", user(user.getId()));
    }

    public Map<String, Object> user(long id) {
        return found(query.one(new Sql(USER_QUERY).and("u.id = ?", id)), "用户");
    }

    public PageResult<Map<String, Object>> list(String keyword, String role, Integer status, int pageNum, int pageSize) {
        return query.page(new Sql(USER_QUERY).keyword(keyword, "u.username", "u.real_name", "u.student_no")
                .equal("u.role", role).equal("u.status", status).append(" ORDER BY u.create_time DESC, u.id DESC"),
                pageNum, pageSize);
    }

    public Map<String, Object> profile(long id, Profile form, boolean admin) {
        found(users.selectById(id), "用户");
        var changes = Wrappers.<User>lambdaUpdate().eq(User::getId, id)
                .set(form.getRealName() != null, User::getRealName, form.getRealName())
                .set(form.getGender() != null, User::getGender, form.getGender())
                .set(form.has("avatar"), User::getAvatar, emptyToNull(form.getAvatar()))
                .set(form.has("phone"), User::getPhone, emptyToNull(form.getPhone()))
                .set(form.has("email"), User::getEmail, emptyToNull(form.getEmail()))
                .set(form.has("college"), User::getCollege, emptyToNull(form.getCollege()))
                .set(form.has("major"), User::getMajor, emptyToNull(form.getMajor()))
                .set(form.has("bio"), User::getBio, emptyToNull(form.getBio()))
                .set(admin && form.has("studentNo"), User::getStudentNo, emptyToNull(form.getStudentNo()));
        if (changes.getSqlSet() != null) {
            try {
                users.update(changes);
            } catch (DuplicateKeyException error) {
                throw duplicateUser(error);
            }
        }
        return user(id);
    }

    @Transactional
    public void password(Password form) {
        User user = found(users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getId, UserContext.id())
                .last("FOR UPDATE")), "用户");
        require(matches(form.oldPassword(), user.getPassword()), "原密码错误");
        setPassword(user.getId(), form.newPassword());
    }

    public void status(long id, int status) {
        com.club.util.Rules.status(status, 0, 1);
        require(id != UserContext.id() || status != 0, "不能禁用自己");
        found(users.selectById(id), "用户");
        users.update(Wrappers.<User>lambdaUpdate().eq(User::getId, id).set(User::getStatus, status));
    }

    public void reset(long id) {
        found(users.selectById(id), "用户");
        setPassword(id, "123456");
    }

    @Transactional
    public void delete(long id) {
        User user = found(users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getId, id)
                .last("FOR UPDATE")), "用户");
        require(!"ADMIN".equals(user.getRole()), "不能删除管理员");
        require(clubs.selectCount(Wrappers.<Club>lambdaQuery().eq(Club::getLeaderId, id)
                .in(Club::getStatus, 1, 3)) == 0, "请先处理该用户负责的社团");
        users.deleteById(id);
        clubs.delete(Wrappers.<Club>lambdaQuery().eq(Club::getLeaderId, id).eq(Club::getStatus, 0));
        query.execute(new Sql("DELETE FROM club_member WHERE user_id = ?", id));
    }

    private void setPassword(long id, String raw) {
        users.update(Wrappers.<User>lambdaUpdate().eq(User::getId, id).set(User::getPassword, encode(raw)));
    }

    private String encode(String raw) {
        require(raw.getBytes(StandardCharsets.UTF_8).length <= 72, "密码内容过长");
        return passwords.encode(raw);
    }

    private boolean matches(String raw, String encoded) {
        return raw.getBytes(StandardCharsets.UTF_8).length <= 72 && passwords.matches(raw, encoded);
    }

    private BizException duplicateUser(DuplicateKeyException error) {
        return BizException.bad(error.getMessage().contains("uk_student_no") ? "学号已被使用" : "用户名已存在");
    }
}
