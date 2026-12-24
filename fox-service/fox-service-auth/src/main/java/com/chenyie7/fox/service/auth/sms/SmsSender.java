package com.chenyie7.fox.service.auth.sms;

/**
 * 短信发送器。
 */
public interface SmsSender {

    /**
     * 发送验证码短信。
     */
    void send(String areaCode, String phone, String code);
}
