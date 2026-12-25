package com.chenyie7.fox.service.auth.sms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class DevSmsSenderTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(DevSmsSender.class);

    @Test
    void shouldRegisterDevSenderWhenProviderNotConfigured() {
        contextRunner.run(context ->
                assertEquals(1, context.getBeansOfType(SmsSender.class).size()));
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
}
