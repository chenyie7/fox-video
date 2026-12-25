package com.chenyie7.fox.service.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.file.entity.FileUploadTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 文件上传任务 Mapper。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Mapper
public interface FileUploadTaskMapper extends BaseMapper<FileUploadTask> {

    /**
     * 按对外业务编号查询上传任务。
     *
     * @param fileNo 上传任务业务编号
     * @return 上传任务，不存在时返回 null
     */
    FileUploadTask selectByFileNo(@Param("fileNo") String fileNo);
}
