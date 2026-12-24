package com.chenyie7.fox.service.auth.sms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

class DevSmsSenderTest {

    @Test
    void devSenderIsActiveByDefault() {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        try {
            context.register(DevSmsSender.class);
            context.refresh();
            assertEquals(1, context.getBeansOfType(SmsSender.class).size());
        } finally {
            context.close();
        }
    }

    @Test
    void devSenderIsDisabledWhenAnotherProviderConfigured() {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        try {
            context.getEnvironment().getPropertySources()
                    .addFirst(new MapPropertySource("test", Map.of("fox.sms.provider", "aliyun")));
            context.register(DevSmsSender.class);
            context.refresh();
            assertEquals(0, context.getBeansOfType(SmsSender.class).size());
        } finally {
            context.close();
        }
    }
}
