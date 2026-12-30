package com.chenyie7.fox.app.controller.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.service.file.dto.CompletePartRequest;
import com.chenyie7.fox.service.file.dto.CompleteUploadRequest;
import com.chenyie7.fox.service.file.dto.InitUploadRequest;
import com.chenyie7.fox.service.file.dto.SignPartsRequest;
import com.chenyie7.fox.service.file.exception.FileErrorCodeEnum;
import com.chenyie7.fox.service.file.service.FileUploadService;
import com.chenyie7.fox.service.file.vo.CompleteUploadVO;
import com.chenyie7.fox.service.file.vo.InitUploadVO;
import com.chenyie7.fox.service.file.vo.SignedPartVO;
import com.chenyie7.fox.service.file.vo.SignPartsVO;
import com.chenyie7.fox.service.file.vo.UploadedPartVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * {@link FileUploadController} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
class FileUploadControllerTest {

    private static final long USER_ID = 1L;

    private static final String FILE_NO = "0123456789abcdef0123456789abcdef";

    private MockMvc mockMvc;

    private FileUploadService fileUploadService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        fileUploadService = mock(FileUploadService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new FileUploadController(fileUploadService, currentUserProvider))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnInitResultWhenInitRequestValid() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        InitUploadVO vo = new InitUploadVO();
        vo.setFileNo(FILE_NO);
        vo.setPartSize(5242880L);
        vo.setPartCount(2);
        when(fileUploadService.initUpload(eq(USER_ID), any(InitUploadRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/api/file/upload/init").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scene\":\"VIDEO_SOURCE\",\"fileName\":\"a.mp4\",\"size\":10485760}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.fileNo").value(FILE_NO))
                .andExpect(jsonPath("$.data.fileId").doesNotExist())
                .andExpect(jsonPath("$.data.partSize").value(5242880))
                .andExpect(jsonPath("$.data.partCount").value(2));

        ArgumentCaptor<InitUploadRequest> captor = ArgumentCaptor.forClass(InitUploadRequest.class);
        verify(fileUploadService).initUpload(eq(USER_ID), captor.capture());
        assertEquals("VIDEO_SOURCE", captor.getValue().getScene());
        assertEquals("a.mp4", captor.getValue().getFileName());
        assertEquals(10485760L, captor.getValue().getSize());
    }

    @Test
    void shouldReturnBadRequestWhenInitRequestMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/api/file/upload/init").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"a.mp4\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(fileUploadService, currentUserProvider);
    }

    @Test
    void shouldReturnFileSizeInvalidWhenInitSizeNotPositive() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(fileUploadService.initUpload(eq(USER_ID), any(InitUploadRequest.class)))
                .thenThrow(new BizException(FileErrorCodeEnum.FILE_SIZE_INVALID));

        mockMvc.perform(post("/api/file/upload/init").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scene\":\"VIDEO_SOURCE\",\"fileName\":\"a.mp4\",\"size\":0}"))
                .andExpect(jsonPath("$.code").value(FileErrorCodeEnum.FILE_SIZE_INVALID.getCode()))
                .andExpect(jsonPath("$.message").value(FileErrorCodeEnum.FILE_SIZE_INVALID.getMessage()));

        verify(fileUploadService).initUpload(eq(USER_ID), any(InitUploadRequest.class));
    }

    @Test
    void shouldReturnBizErrorWhenInitRejectedByService() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(fileUploadService.initUpload(eq(USER_ID), any(InitUploadRequest.class)))
                .thenThrow(new BizException(FileErrorCodeEnum.FILE_TOO_LARGE));

        mockMvc.perform(post("/api/file/upload/init").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scene\":\"VIDEO_COVER\",\"fileName\":\"a.jpg\",\"size\":10485760}"))
                .andExpect(jsonPath("$.code").value(FileErrorCodeEnum.FILE_TOO_LARGE.getCode()))
                .andExpect(jsonPath("$.message").value(FileErrorCodeEnum.FILE_TOO_LARGE.getMessage()));
    }

    @Test
    void shouldReturnSignedPartsWhenSignRequestValid() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        SignedPartVO partOne = new SignedPartVO();
        partOne.setPartNumber(1);
        partOne.setUploadUrl("https://storage.local/part-1");
        SignedPartVO partTwo = new SignedPartVO();
        partTwo.setPartNumber(2);
        partTwo.setUploadUrl("https://storage.local/part-2");
        SignPartsVO vo = new SignPartsVO();
        vo.setParts(Arrays.asList(partOne, partTwo));
        vo.setExpiresInSeconds(900L);
        when(fileUploadService.signParts(eq(USER_ID), any(SignPartsRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/api/file/upload/sign-parts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO + "\",\"partNumbers\":[1,2]}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(900))
                .andExpect(jsonPath("$.data.parts[0].partNumber").value(1))
                .andExpect(jsonPath("$.data.parts[0].uploadUrl").value("https://storage.local/part-1"))
                .andExpect(jsonPath("$.data.parts[1].partNumber").value(2));

        ArgumentCaptor<SignPartsRequest> captor = ArgumentCaptor.forClass(SignPartsRequest.class);
        verify(fileUploadService).signParts(eq(USER_ID), captor.capture());
        assertEquals(FILE_NO, captor.getValue().getFileNo());
        assertEquals(Arrays.asList(1, 2), captor.getValue().getPartNumbers());
    }

    @Test
    void shouldReturnBadRequestWhenSignPartNumbersEmpty() throws Exception {
        mockMvc.perform(post("/api/file/upload/sign-parts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO + "\",\"partNumbers\":[]}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(fileUploadService);
    }

    @Test
    void shouldReturnServiceErrorWhenSignPartNumbersExceedLimit() throws Exception {
        String partNumbers = String.join(",", Collections.nCopies(1001, "1"));
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(fileUploadService.signParts(eq(USER_ID), any(SignPartsRequest.class)))
                .thenThrow(new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER));

        mockMvc.perform(post("/api/file/upload/sign-parts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO + "\",\"partNumbers\":[" + partNumbers + "]}"))
                .andExpect(jsonPath("$.code").value(FileErrorCodeEnum.INVALID_PART_NUMBER.getCode()));

        verify(fileUploadService).signParts(eq(USER_ID), any(SignPartsRequest.class));
    }

    @Test
    void shouldReturnBadRequestWhenSignFileNoMissing() throws Exception {
        mockMvc.perform(post("/api/file/upload/sign-parts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partNumbers\":[1]}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(fileUploadService);
    }

    @Test
    void shouldReturnUploadedPartsWhenListPartsRequested() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        UploadedPartVO part = new UploadedPartVO();
        part.setPartNumber(1);
        part.setEtag("etag-1");
        part.setSize(5242880L);
        when(fileUploadService.listParts(USER_ID, FILE_NO)).thenReturn(Collections.singletonList(part));

        mockMvc.perform(get("/api/file/upload/parts").param("fileNo", FILE_NO))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].partNumber").value(1))
                .andExpect(jsonPath("$.data[0].etag").value("etag-1"))
                .andExpect(jsonPath("$.data[0].size").value(5242880));
    }

    @Test
    void shouldReturnBadRequestWhenListPartsFileNoMissing() throws Exception {
        mockMvc.perform(get("/api/file/upload/parts"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(fileUploadService);
    }

    @Test
    void shouldReturnCompleteResultWhenCompleteRequestValid() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        CompleteUploadVO vo = new CompleteUploadVO();
        vo.setFileNo(FILE_NO);
        vo.setResourcePath("/VIDEO_SOURCE/2026/12/" + FILE_NO + ".mp4");
        vo.setAccessUrl("https://storage.local/get");
        when(fileUploadService.completeUpload(eq(USER_ID), any(CompleteUploadRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/api/file/upload/complete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO
                                + "\",\"parts\":[{\"partNumber\":1,\"etag\":\"etag-1\"}]}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.fileNo").value(FILE_NO))
                .andExpect(jsonPath("$.data.fileId").doesNotExist())
                .andExpect(jsonPath("$.data.resourcePath").value("/VIDEO_SOURCE/2026/12/" + FILE_NO + ".mp4"))
                .andExpect(jsonPath("$.data.accessUrl").value("https://storage.local/get"));

        ArgumentCaptor<CompleteUploadRequest> captor = ArgumentCaptor.forClass(CompleteUploadRequest.class);
        verify(fileUploadService).completeUpload(eq(USER_ID), captor.capture());
        assertEquals(FILE_NO, captor.getValue().getFileNo());
        CompletePartRequest part = captor.getValue().getParts().get(0);
        assertEquals(1, part.getPartNumber());
        assertEquals("etag-1", part.getEtag());
    }

    @Test
    void shouldReturnBadRequestWhenCompletePartsEmpty() throws Exception {
        mockMvc.perform(post("/api/file/upload/complete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO + "\",\"parts\":[]}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(fileUploadService);
    }

    @Test
    void shouldReturnServiceErrorWhenCompletePartsExceedLimit() throws Exception {
        String parts = String.join(",",
                Collections.nCopies(1001, "{\"partNumber\":1,\"etag\":\"etag-1\"}"));
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(fileUploadService.completeUpload(eq(USER_ID), any(CompleteUploadRequest.class)))
                .thenThrow(new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER));

        mockMvc.perform(post("/api/file/upload/complete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO + "\",\"parts\":[" + parts + "]}"))
                .andExpect(jsonPath("$.code").value(FileErrorCodeEnum.INVALID_PART_NUMBER.getCode()));

        verify(fileUploadService).completeUpload(eq(USER_ID), any(CompleteUploadRequest.class));
    }

    @Test
    void shouldReturnBadRequestWhenCompletePartInvalid() throws Exception {
        mockMvc.perform(post("/api/file/upload/complete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO
                                + "\",\"parts\":[{\"partNumber\":0,\"etag\":\"\"}]}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(fileUploadService);
    }

    @Test
    void shouldReturnOkWhenAbortRequestValid() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);

        mockMvc.perform(post("/api/file/upload/abort").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO + "\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(fileUploadService).abortUpload(USER_ID, FILE_NO);
    }

    @Test
    void shouldReturnBadRequestWhenAbortFileNoMissing() throws Exception {
        mockMvc.perform(post("/api/file/upload/abort").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(fileUploadService);
    }
}
