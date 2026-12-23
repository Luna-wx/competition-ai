package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.RegistrationDTO;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.TeamMember;
import com.ithua.ai.entity.query.RegistrationQuery;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.RegistrationVO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 竞赛报名（参赛项目）表 服务类：在线报名、名额控制、报名记录与成长历程
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface IRegistrationService extends IService<Registration> {

    /** 分页查询报名记录（学生仅看到本人，管理员可看全部） */
    PageResult<RegistrationVO> pageRegistrations(RegistrationQuery query, boolean onlyMine);

    /** 报名详情（含团队成员、材料、审查结论） */
    RegistrationVO detail(Long id);

    /** 学生在线报名（校验名额、截止时间、团队与简介规范，名额满自动关闭报名） */
    RegistrationVO createRegistration(RegistrationDTO dto);

    /** 修改报名项目信息与团队成员 */
    RegistrationVO updateRegistration(Long id, RegistrationDTO dto);

    /** 删除报名记录（释放名额；已有成绩的项目不允许删除） */
    void deleteRegistration(Long id);

    /** 团队成员列表 */
    List<TeamMember> members(Long registrationId);

    /** 个人成长历程：历史参赛项目、材料、成绩与成果时间线 */
    Map<String, Object> buildGrowth(Long userId);
}
