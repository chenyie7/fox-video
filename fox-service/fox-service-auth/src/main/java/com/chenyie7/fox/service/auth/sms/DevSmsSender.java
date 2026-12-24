package com.chenyie7.fox.service.auth.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 开发桩短信发送器：只把验证码打印到日志。
 * 仅在 fox.sms.provider=dev（或未配置）时生效；配置其他服务商时不会注册，避免线上误用。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "fox.sms", name = "provider", havingValue = "dev", matchIfMissing = true)
public class DevSmsSender implements SmsSender {

    @Override
    public void send(String areaCode, String phone, String code) {
        log.info("【开发桩短信】区号={} 手机号={} 验证码={}", areaCode, phone, code);
    }
}
