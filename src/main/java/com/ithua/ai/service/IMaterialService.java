package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.po.Material;
import com.ithua.ai.entity.query.MaterialQuery;
import com.ithua.ai.entity.vo.MaterialVO;
import com.ithua.ai.entity.vo.PageResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 参赛材料表 服务类：材料上传、格式校验、截止时间锁、资料提取（批量导出）
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IMaterialService extends IService<Material> {

    /** 学生上传/更新材料：商业计划书（Word）、参赛 PPT（PDF）、佐证材料 */
    MaterialVO upload(Long registrationId, String materialType, MultipartFile file);

    /** 查询某报名的全部材料 */
    List<MaterialVO> listByRegistration(Long registrationId);

    /** 分页查询材料（管理员资料提取列表 / 学生查看本人材料） */
    PageResult<MaterialVO> pageMaterials(MaterialQuery query, boolean onlyMine);

    /** 校验下载权限并返回材料记录（管理员或材料上传者本人） */
    Material requireDownloadable(Long id);

    /** 学生删除本人材料（截止时间后禁止删除） */
    void deleteMaterial(Long id);

    /** 批量打包导出材料（ZIP） */
    byte[] exportZip(MaterialQuery query);

    /** 材料是否处于锁定状态（超过材料提交截止时间或竞赛已进入评审阶段） */
    boolean isLocked(Long registrationId);

    /** 形式审查批量更新某报名的材料审核状态 */
    void markReviewStatus(Long registrationId, String status, String comment);
}
