package com.chenyie7.fox.service.auth.sms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

import com.chenyie7.fox.service.auth.service.SmsCodeService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.core.StringRedisTemplate;

class DevSmsSenderTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(DevSmsSender.class);

    @Test
    void shouldNotRegisterDevSenderWhenProviderNotConfigured() {
        contextRunner.run(context ->
                assertEquals(0, context.getBeansOfType(SmsSender.class).size()));
    }

    @Test
    void shouldRegisterDevSenderWhenProviderIsDev() {
        contextRunner.withPropertyValues("fox.sms.provider=dev").run(context ->
                assertEquals(1, context.getBeansOfType(SmsSender.class).size()));
    }

    @Test
    void shouldNotRegisterDevSenderWhenAnotherProviderConfigured() {
        contextRunner.withPropertyValues("fox.sms.provider=aliyun").run(context ->
                assertEquals(0, context.getBeansOfType(SmsSender.class).size()));
    }

    @Test
    void shouldFailOnStartupWhenProviderMissingAndSmsCodeServiceRequiresSender() {
        new ApplicationContextRunner()
                .withUserConfiguration(DevSmsSender.class, SmsCodeService.class)
                .withBean(StringRedisTemplate.class, () -> mock(StringRedisTemplate.class))
                .run(context -> assertNotNull(context.getStartupFailure()));
    }
}
