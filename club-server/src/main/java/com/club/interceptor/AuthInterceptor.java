package com.club.interceptor;

import com.club.annotation.RequireRole;
import com.club.common.BizException;
import com.club.entity.User;
import com.club.mapper.UserMapper;
import com.club.util.JwtTokens;
import com.club.util.UserContext;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtTokens tokens;
    private final UserMapper users;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method) || "OPTIONS".equals(request.getMethod())) {
            return true;
        }
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BizException(401, "请先登录");
        }
        long id;
        try {
            id = tokens.userId(authorization.substring(7));
        } catch (JwtException | IllegalArgumentException error) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        User user = users.selectById(id);
        if (user == null || user.getStatus() != 1) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        RequireRole role = method.getMethodAnnotation(RequireRole.class);
        if (role == null) {
            role = method.getBeanType().getAnnotation(RequireRole.class);
        }
        if (role != null && Arrays.stream(role.value()).noneMatch(user.getRole()::equals)) {
            throw BizException.forbidden();
        }
        UserContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception error) {
        UserContext.clear();
    }
}
