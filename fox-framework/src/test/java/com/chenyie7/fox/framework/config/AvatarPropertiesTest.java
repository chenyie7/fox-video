package com.chenyie7.fox.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AvatarPropertiesTest {

    private AvatarProperties properties;

    @BeforeEach
    void setUp() {
        properties = new AvatarProperties();
        properties.setBaseUrl("https://cdn.example.com/");
        properties.setDefaultPath("/static/avatar/default.png");
    }

    @Test
    void shouldJoinBaseUrlAndRelativePathWhenResolvingAvatarUrl() {
        assertEquals("https://cdn.example.com/avatar/1.png", properties.resolveUrl("/avatar/1.png"));
    }

    @Test
    void shouldJoinBaseUrlWithoutTrailingSlashAndPathWithoutLeadingSlash() {
        properties.setBaseUrl("https://cdn.example.com");
        assertEquals("https://cdn.example.com/avatar/1.png", properties.resolveUrl("avatar/1.png"));
    }

    @Test
    void shouldReturnNullWhenAvatarPathIsNull() {
        assertNull(properties.resolveUrl(null));
    }

    @Test
    void shouldReturnBlankAsIsWhenAvatarPathIsBlank() {
        assertEquals(" ", properties.resolveUrl(" "));
    }

    @Test
    void shouldKeepAbsoluteUrlWhenAvatarPathIsAbsoluteUrl() {
        assertEquals("https://other.example.com/a.png", properties.resolveUrl("https://other.example.com/a.png"));
    }
}
