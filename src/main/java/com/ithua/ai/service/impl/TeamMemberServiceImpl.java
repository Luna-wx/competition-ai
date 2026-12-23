package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.dto.MemberDTO;
import com.ithua.ai.entity.po.TeamMember;
import com.ithua.ai.mapper.TeamMemberMapper;
import com.ithua.ai.service.ITeamMemberService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 项目团队成员表 服务实现类
 * </p>
 *
 * @author wx
 * @since 2026-12-23
 */
@Service
public class TeamMemberServiceImpl extends ServiceImpl<TeamMemberMapper, TeamMember> implements ITeamMemberService {

    @Override
    public List<TeamMember> listByRegistration(Long registrationId) {
        return lambdaQuery().eq(TeamMember::getRegistrationId, registrationId)
                .orderByAsc(TeamMember::getId).list();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceMembers(Long registrationId, List<MemberDTO> members) {
        lambdaUpdate().eq(TeamMember::getRegistrationId, registrationId).remove();
        if (members == null || members.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<TeamMember> list = new ArrayList<>();
        for (MemberDTO dto : members) {
            list.add(new TeamMember()
                    .setRegistrationId(registrationId)
                    .setName(dto.getName().trim())
                    .setStudentNo(dto.getStudentNo())
                    .setRole(dto.getRole() == null || dto.getRole().isBlank() ? "团队成员" : dto.getRole())
                    .setDuty(dto.getDuty())
                    .setJoinTime(now));
        }
        saveBatch(list);
    }
}
