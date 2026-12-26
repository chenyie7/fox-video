package com.chenyie7.fox.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
    void shouldJoinBaseUrlWithoutTrailingSlashWhenResolvingAvatarUrl() {
        AvatarProperties properties = new AvatarProperties();
        properties.setBaseUrl("https://cdn.example.com");
        properties.setDefaultPath("/static/avatar/default.png");
        AvatarUrlResolver noSlashResolver = new AvatarUrlResolver(properties);

        assertEquals("https://cdn.example.com/AVATAR/2026/12/a.jpg",
                noSlashResolver.resolve("/AVATAR/2026/12/a.jpg"));
    }

    @Test
    void shouldReturnEmptyWhenAvatarPathIsNull() {
        assertEquals("", resolver.resolve(null));
    }

    @Test
    void shouldReturnEmptyWhenAvatarPathIsBlank() {
        assertEquals("", resolver.resolve(" "));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "avatar/1.png",
            "https://other.example.com/a.png",
            "//evil.com/a.png",
            "/../evil.png",
            "/a//b.png",
            "/a\\b.png",
            "/a%20b.png",
            "/a.png?x=1"
    })
    void shouldReturnEmptyWhenAvatarPathIsNotWhitelisted(String avatarPath) {
        assertEquals("", resolver.resolve(avatarPath));
    }
}
