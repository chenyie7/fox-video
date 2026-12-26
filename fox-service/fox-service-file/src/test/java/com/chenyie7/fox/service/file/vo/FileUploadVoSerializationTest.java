package com.chenyie7.fox.service.file.vo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.framework.config.JacksonConfig;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * 文件上传响应 VO 在 Long 转字符串序列化配置下的数值类型测试。
 *
 * @author chenyie7
 * @date 2026/12/27
 */
class FileUploadVoSerializationTest {

    @Test
    void shouldSerializeMeasureFieldsAsNumbersEvenWhenBoxedLongsBecomeStrings() {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        JsonMapper mapper = builder.build();

        InitUploadVO initUploadVO = new InitUploadVO();
        initUploadVO.setFileNo("file-no");
        initUploadVO.setPartSize(5242880L);
        initUploadVO.setPartCount(2);
        SignPartsVO signPartsVO = new SignPartsVO();
        signPartsVO.setParts(Collections.emptyList());
        signPartsVO.setExpiresInSeconds(900L);
        UploadedPartVO uploadedPartVO = new UploadedPartVO();
        uploadedPartVO.setPartNumber(1);
        uploadedPartVO.setEtag("etag-1");
        uploadedPartVO.setSize(5242880L);

        String initJson = mapper.writeValueAsString(initUploadVO);
        String signJson = mapper.writeValueAsString(signPartsVO);
        String partJson = mapper.writeValueAsString(uploadedPartVO);

        assertTrue(initJson.contains("\"partSize\":5242880"));
        assertFalse(initJson.contains("\"partSize\":\"5242880\""));
        assertTrue(signJson.contains("\"expiresInSeconds\":900"));
        assertFalse(signJson.contains("\"expiresInSeconds\":\"900\""));
        assertTrue(partJson.contains("\"size\":5242880"));
        assertFalse(partJson.contains("\"size\":\"5242880\""));
    }
}
