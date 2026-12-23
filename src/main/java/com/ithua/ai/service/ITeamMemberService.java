package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.MemberDTO;
import com.ithua.ai.entity.po.TeamMember;

import java.util.List;

/**
 * <p>
 * 项目团队成员表 服务类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
public interface ITeamMemberService extends IService<TeamMember> {

    /** 查询某报名的全部团队成员 */
    List<TeamMember> listByRegistration(Long registrationId);

    /** 整体替换某报名的团队成员（先删后插） */
    void replaceMembers(Long registrationId, List<MemberDTO> members);
}
