package com.ithua.ai.entity.query;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 材料查询参数
 *
 * @author wx
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialQuery extends PageQuery {

    /** 所属竞赛 */
    private Long competitionId;

    /** 所属报名 */
    private Long registrationId;

    /** 材料类型 */
    private String materialType;

    /** 材料状态 */
    private String status;

    /** 上传学生用户ID */
    private Long userId;
}
