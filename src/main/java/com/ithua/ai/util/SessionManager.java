package com.ithua.ai.util;

import com.ithua.ai.entity.vo.LoginUser;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录会话管理：签发随机令牌，默认有效期 12 小时
 *
 * @author wx
 */
@Component
public class SessionManager {

    private static final long EXPIRE_MILLIS = 12L * 60 * 60 * 1000;

    private record Session(LoginUser user, long expireAt) {
    }

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public String create(LoginUser user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, new Session(user, System.currentTimeMillis() + EXPIRE_MILLIS));
        return token;
    }

    public LoginUser getUser(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        Session session = sessions.get(token);
        if (session == null) {
            return null;
        }
        if (session.expireAt() < System.currentTimeMillis()) {
            sessions.remove(token);
            return null;
        }
        return session.user();
    }

    public void remove(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    /** 刷新用户会话中的展示信息（修改资料后同步） */
    public void refreshUser(Long userId, LoginUser newUser) {
        sessions.forEach((token, session) -> {
            if (session.user().getUserId().equals(userId)) {
                sessions.put(token, new Session(newUser, session.expireAt()));
            }
        });
    }
}
