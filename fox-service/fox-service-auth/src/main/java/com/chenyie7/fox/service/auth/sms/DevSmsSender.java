package com.chenyie7.fox.service.auth.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 开发桩短信发送器：只把验证码打印到日志。
 */
@Slf4j
@Component
public class DevSmsSender implements SmsSender {

    @Override
    public void send(String areaCode, String phone, String code) {
        log.info("【开发桩短信】区号={} 手机号={} 验证码={}", areaCode, phone, code);
    }
}
