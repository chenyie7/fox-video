package com.chenyie7.fox.service.video.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.video.entity.Video;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 视频稿件表 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Mapper
public interface VideoMapper extends BaseMapper<Video> {

    /**
     * 用户编辑稿件条件更新：WHERE id=? AND version=? AND status=? AND is_deleted=false，
     * 成功后版本号 + 1。
     */
    int updateForUserEdit(@Param("id") Long id,
                          @Param("expectedVersion") int expectedVersion,
                          @Param("expectedStatus") int expectedStatus,
                          @Param("title") String title,
                          @Param("intro") String intro,
                          @Param("categoryId") Long categoryId,
                          @Param("coverPath") String coverPath,
                          @Param("sourcePath") String sourcePath,
                          @Param("targetStatus") int targetStatus,
                          @Param("rejectReason") String rejectReason,
                          @Param("updateTime") LocalDateTime updateTime);

    /**
     * 用户状态流转条件更新：WHERE id=? AND version=? AND status=? AND is_deleted=false，
     * 成功后版本号 + 1。
     */
    int updateStatusTransition(@Param("id") Long id,
                               @Param("expectedVersion") int expectedVersion,
                               @Param("expectedStatus") int expectedStatus,
                               @Param("targetStatus") int targetStatus,
                               @Param("rejectReason") String rejectReason,
                               @Param("updateTime") LocalDateTime updateTime);

    /**
     * 管理端审核动作条件更新：WHERE id=? AND version=? AND status=? AND is_deleted=false，
     * 成功后版本号 + 1。
     */
    int updateForReview(@Param("id") Long id,
                        @Param("expectedVersion") int expectedVersion,
                        @Param("expectedStatus") int expectedStatus,
                        @Param("targetStatus") int targetStatus,
                        @Param("reviewAdminId") Long reviewAdminId,
                        @Param("reviewTime") LocalDateTime reviewTime,
                        @Param("rejectReason") String rejectReason,
                        @Param("publishTime") LocalDateTime publishTime);

    /**
     * 原子增加播放次数，仅对指定状态且未删除稿件生效，不修改版本号与更新时间。
     */
    int incrementViewCount(@Param("id") Long id, @Param("expectedStatus") int expectedStatus);
}
