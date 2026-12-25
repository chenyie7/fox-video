package com.chenyie7.fox.service.file.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * {@link FileNoGenerator} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
class FileNoGeneratorTest {

    @Test
    void shouldGenerate32CharLowercaseHexFileNo() {
        FileNoGenerator generator = new FileNoGenerator();

        String fileNo = generator.generate();

        assertTrue(fileNo.matches("[0-9a-f]{32}"));
    }
}
