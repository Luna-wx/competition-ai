package com.ithua.ai.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * 用户 API 密钥加密与脱敏工具（AES/CBC/PKCS5Padding）
 * <p>
 * 密钥由应用配置的 app.api-key-secret 派生，数据库中只保存密文；
 * 输出到前端时统一脱敏，保证用户密钥不明文落库、不明文回传。
 *
 * @author wx
 */
@Slf4j
@Component
public class ApiKeyCrypto {

    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
    /** AES/CBC 要求 IV 恰好 16 字节 */
    private static final byte[] FIXED_IV = "wxCompAiIv2026!!".getBytes(StandardCharsets.UTF_8);

    private final SecretKeySpec keySpec;

    public ApiKeyCrypto(@Value("${app.api-key-secret:wx-competition-ai-secret-2026}") String secret) {
        if (FIXED_IV.length != 16) {
            throw new IllegalStateException("API 密钥加密 IV 必须为 16 字节，当前为 " + FIXED_IV.length);
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
            byte[] key = new byte[16];
            System.arraycopy(digest, 0, key, 0, 16);
            this.keySpec = new SecretKeySpec(key, "AES");
        } catch (Exception e) {
            throw new IllegalStateException("初始化 API 密钥加密器失败", e);
        }
    }

    /** 加密明文，失败返回 null */
    public String encrypt(String plain) {
        if (plain == null || plain.isBlank()) {
            return null;
        }
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new IvParameterSpec(FIXED_IV));
            return Base64.getEncoder().encodeToString(cipher.doFinal(plain.trim().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            log.warn("API 密钥加密失败：{}", e.getMessage());
            return null;
        }
    }

    /** 解密密文，失败返回空串（兼容旧数据或密钥变更） */
    public String decrypt(String cipherText) {
        if (cipherText == null || cipherText.isBlank()) {
            return "";
        }
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, new IvParameterSpec(FIXED_IV));
            return new String(cipher.doFinal(Base64.getDecoder().decode(cipherText)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("API 密钥解密失败（可能已更换密钥或数据异常）");
            return "";
        }
    }

    /** 脱敏展示：保留前 4 后 4，中间以星号代替 */
    public static String mask(String plain) {
        if (plain == null || plain.isBlank()) {
            return "";
        }
        String s = plain.trim();
        if (s.length() <= 8) {
            return s.substring(0, 1) + "****" + s.substring(s.length() - 1);
        }
        return s.substring(0, 4) + "********" + s.substring(s.length() - 4);
    }

    /** 对密文直接脱敏（先解密再脱敏） */
    public String maskCipher(String cipherText) {
        return mask(decrypt(cipherText));
    }
}
