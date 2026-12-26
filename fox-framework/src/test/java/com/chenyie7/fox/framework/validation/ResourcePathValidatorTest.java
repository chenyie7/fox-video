package com.chenyie7.fox.framework.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ResourcePathValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "/avatar/a.png",
            "/AVATAR/2026/12/a.jpg",
            "/static/avatar/default.png",
            "/avatar/..hidden.png",
            "/a_b-c~d.e/f"
    })
    void shouldAcceptWhitelistedRelativePaths(String path) {
        assertTrue(ResourcePathValidator.isValid(path));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "avatar/a.png",
            "https://example.com/a.png",
            "//evil.com/a.png",
            "/../a.png",
            "/a/../b.png",
            "/a//b.png",
            "/..",
            "/a.png?x=1",
            "/a%20b.png",
            "/a\\b.png",
            "/头像.png",
            "/a b.png"
    })
    void shouldRejectInvalidRelativePaths(String path) {
        assertFalse(ResourcePathValidator.isValid(path));
    }

    @Test
    void shouldRejectNullPath() {
        assertFalse(ResourcePathValidator.isValid(null));
    }
}
