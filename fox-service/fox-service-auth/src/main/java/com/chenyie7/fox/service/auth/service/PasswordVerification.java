package com.chenyie7.fox.service.auth.service;

import org.springframework.security.crypto.bcrypt.BCrypt;

/**
 * 密码校验工具：兼容历史数据中缺失的密码哈希，使用占位哈希做等时校验，避免通过响应耗时枚举账号。
 */
final class PasswordVerification {

    /**
     * 账号不存在或历史数据密码哈希缺失时用于等时校验的占位哈希。
     */
    private static final String DUMMY_PASSWORD_HASH =
            "$2a$10$BD6TDtBOyliHRAbHIQNAHuYnCqnlnhJVTAqgs0f.gpgSV83WSJ2B6";

    private PasswordVerification() {
    }

    /**
     * 校验明文密码与存储哈希；存储哈希为空或空白（历史兼容）时仍执行一次 BCrypt 校验并返回 false。
     */
    static boolean matches(String rawPassword, String storedHash) {
        boolean hasStoredHash = storedHash != null && !storedHash.isBlank();
        String hashToCheck = hasStoredHash ? storedHash : DUMMY_PASSWORD_HASH;
        boolean matched = BCrypt.checkpw(rawPassword, hashToCheck);
        return hasStoredHash && matched;
    }
}
