package com.ithua.ai.entity.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 参赛材料表
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("material")
public class Material implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属报名 */
    private Long registrationId;

    /** 所属竞赛 */
    private Long competitionId;

    /** 上传学生 */
    private Long userId;

    /** 材料类型：BP-商业计划书，PPT-参赛PPT，PROOF-佐证材料 */
    private String materialType;

    /** 存储文件名 */
    private String fileName;

    /** 原始文件名 */
    private String originalName;

    /** 存储相对路径 */
    private String filePath;

    /** 文件大小(字节) */
    private Long fileSize;

    /** 扩展名 */
    private String fileExt;

    /** 版本号 */
    private Integer version;

    /** 状态：已提交/已审核/需补正 */
    private String status;

    /** 审核意见 */
    private String reviewComment;

    /** 首次上传时间 */
    private LocalDateTime uploadTime;

    /** 最近更新时间 */
    private LocalDateTime updateTime;

}
