package com.chenyie7.fox.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AvatarUrlResolverTest {

    private AvatarUrlResolver resolver;

    @BeforeEach
    void setUp() {
        AvatarProperties properties = new AvatarProperties();
        properties.setBaseUrl("https://cdn.example.com/");
        properties.setDefaultPath("/static/avatar/default.png");
        resolver = new AvatarUrlResolver(properties);
    }

    @Test
    void shouldJoinBaseUrlAndRelativePathWhenResolvingAvatarUrl() {
        assertEquals("https://cdn.example.com/avatar/1.png", resolver.resolve("/avatar/1.png"));
    }

    @Test
    void shouldJoinBaseUrlWithoutTrailingSlashAndPathWithoutLeadingSlash() {
        AvatarProperties properties = new AvatarProperties();
        properties.setBaseUrl("https://cdn.example.com");
        properties.setDefaultPath("/static/avatar/default.png");
        AvatarUrlResolver noSlashResolver = new AvatarUrlResolver(properties);

        assertEquals("https://cdn.example.com/avatar/1.png", noSlashResolver.resolve("avatar/1.png"));
    }

    @Test
    void shouldReturnEmptyWhenAvatarPathIsNull() {
        assertEquals("", resolver.resolve(null));
    }

    @Test
    void shouldReturnEmptyWhenAvatarPathIsBlank() {
        assertEquals("", resolver.resolve(" "));
    }

    @Test
    void shouldTreatProtocolRelativePathAsRelativePath() {
        assertEquals("https://cdn.example.com//evil.com/a.png", resolver.resolve("//evil.com/a.png"));
    }
}
