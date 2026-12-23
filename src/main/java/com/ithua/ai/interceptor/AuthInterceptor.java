package com.ithua.ai.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.util.SessionManager;
import com.ithua.ai.util.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录与角色权限拦截器
 *
 * @author wx
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final SessionManager sessionManager;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String token = resolveToken(request);
        LoginUser user = sessionManager.getUser(token);
        if (user == null) {
            writeJson(response, 401, Result.error(401, "登录已失效，请重新登录"));
            return false;
        }
        if (handler instanceof HandlerMethod handlerMethod) {
            RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
            if (requireRole == null) {
                requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
            }
            if (requireRole != null && !BusinessConstants.ROLE_ADMIN.equals(user.getRole())) {
                writeJson(response, 403, Result.error(403, "无权限执行该操作，仅管理员可访问"));
                return false;
            }
        }
        UserContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && !header.isBlank()) {
            return header.startsWith("Bearer ") ? header.substring(7).trim() : header.trim();
        }
        return request.getParameter("token");
    }

    private void writeJson(HttpServletResponse response, int status, Result<?> result) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(result));
        response.getWriter().flush();
    }
}
