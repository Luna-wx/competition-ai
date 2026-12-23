package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.constants.BusinessConstants;
import com.ithua.ai.entity.po.Competition;
import com.ithua.ai.entity.po.Material;
import com.ithua.ai.entity.po.Registration;
import com.ithua.ai.entity.po.User;
import com.ithua.ai.entity.query.MaterialQuery;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.MaterialVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.CompetitionMapper;
import com.ithua.ai.mapper.MaterialMapper;
import com.ithua.ai.mapper.RegistrationMapper;
import com.ithua.ai.mapper.UserMapper;
import com.ithua.ai.service.IMaterialService;
import com.ithua.ai.util.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * <p>
 * 参赛材料表 服务实现类
 * </p>
 * 材料提交规则：
 * 1. 商业计划书仅支持 Word（.doc/.docx）；参赛 PPT 仅支持 PDF（.pdf）；佐证材料支持 PDF/Word/图片/ZIP；
 * 2. 单个文件不超过 50MB；
 * 3. 到达竞赛“材料提交截止时间”或竞赛进入评审阶段后，禁止上传、修改、删除材料（截止时间锁）；
 * 4. 同一项目同一类型材料可覆盖上传，版本号自动 +1。
 *
 * @author wx
 * @since 2026-12-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialServiceImpl extends ServiceImpl<MaterialMapper, Material> implements IMaterialService {

    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final RegistrationMapper registrationMapper;
    private final CompetitionMapper competitionMapper;
    private final UserMapper userMapper;

    /** 上传文件存储根目录（application.yaml 中 app.upload-dir 配置） */
    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MaterialVO upload(Long registrationId, String materialType, MultipartFile file) {
        LoginUser loginUser = UserContext.require();
        Registration reg = registrationMapper.selectById(registrationId);
        if (reg == null) {
            throw new BusinessException("报名记录不存在");
        }
        if (!loginUser.isAdmin() && !reg.getUserId().equals(loginUser.getUserId())) {
            throw new BusinessException(403, "只能为本人报名的项目上传材料");
        }
        // 材料类型与扩展名校验
        String type = materialType == null ? "" : materialType.trim().toUpperCase();
        if (!BusinessConstants.MATERIAL_TYPES.contains(type)) {
            throw new BusinessException("材料类型不合法，可选：BP（商业计划书）、PPT（参赛PPT）、PROOF（佐证材料）");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException("文件大小不能超过 50MB");
        }
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().trim();
        if (originalName.isEmpty()) {
            throw new BusinessException("文件名不能为空");
        }
        // 仅保留文件名部分，防止路径穿越
        originalName = originalName.replace("\\", "/");
        originalName = originalName.substring(originalName.lastIndexOf('/') + 1);
        String ext = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0 && dot < originalName.length() - 1) {
            ext = originalName.substring(dot + 1).toLowerCase();
        }
        checkExtension(type, ext);

        // 报名状态与截止时间锁校验
        if (BusinessConstants.REG_REJECTED.equals(reg.getStatus())) {
            throw new BusinessException("项目形式审查不通过，不能提交材料");
        }
        LocalDateTime now = LocalDateTime.now();
        Competition comp = competitionMapper.selectById(reg.getCompetitionId());
        if (comp != null) {
            if (comp.getSubmitDeadline() != null && now.isAfter(comp.getSubmitDeadline())) {
                throw new BusinessException("已超过材料提交截止时间（" + TIME_FMT.format(comp.getSubmitDeadline()) + "），禁止上传或修改材料");
            }
            if (BusinessConstants.COMP_REVIEWING.equals(comp.getStatus())
                    || BusinessConstants.COMP_PUBLICITY.equals(comp.getStatus())
                    || BusinessConstants.COMP_FINISHED.equals(comp.getStatus())) {
                throw new BusinessException("竞赛已进入“" + comp.getStatus() + "”阶段，材料已锁定，禁止上传或修改");
            }
        }

        // 保存文件：uploads/materials/{竞赛ID}/{报名ID}/{类型}_{随机}.{扩展名}
        String relativeDir = "materials/" + reg.getCompetitionId() + "/" + reg.getId();
        String storedName = type + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "." + ext;
        String relativePath = relativeDir + "/" + storedName;
        Path target = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(relativePath).normalize();
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("材料文件保存失败：{}", e.getMessage(), e);
            throw new BusinessException("文件保存失败，请稍后重试");
        }

        // 同一类型材料覆盖上传：版本号 +1，旧文件删除
        Material old = lambdaQuery().eq(Material::getRegistrationId, registrationId)
                .eq(Material::getMaterialType, type).one();
        Material material;
        if (old != null) {
            deleteStoredFile(old.getFilePath());
            material = old;
            material.setVersion((old.getVersion() == null ? 1 : old.getVersion()) + 1)
                    .setStatus(BusinessConstants.MATERIAL_SUBMITTED)
                    .setReviewComment(null);
        } else {
            material = new Material()
                    .setRegistrationId(registrationId)
                    .setCompetitionId(reg.getCompetitionId())
                    .setUploadTime(now)
                    .setVersion(1)
                    .setStatus(BusinessConstants.MATERIAL_SUBMITTED);
        }
        material.setUserId(loginUser.getUserId())
                .setMaterialType(type)
                .setFileName(storedName)
                .setOriginalName(originalName)
                .setFilePath(relativePath)
                .setFileSize(file.getSize())
                .setFileExt(ext)
                .setUpdateTime(now);
        if (old != null) {
            // reviewComment 需要显式置空，updateById 默认忽略 null 字段
            lambdaUpdate().eq(Material::getId, old.getId())
                    .set(Material::getReviewComment, null)
                    .set(Material::getStatus, BusinessConstants.MATERIAL_SUBMITTED)
                    .set(Material::getVersion, material.getVersion())
                    .set(Material::getUserId, material.getUserId())
                    .set(Material::getFileName, material.getFileName())
                    .set(Material::getOriginalName, material.getOriginalName())
                    .set(Material::getFilePath, material.getFilePath())
                    .set(Material::getFileSize, material.getFileSize())
                    .set(Material::getFileExt, material.getFileExt())
                    .set(Material::getUpdateTime, now)
                    .update();
        } else {
            save(material);
        }
        return toVoList(List.of(material)).get(0);
    }

    private void checkExtension(String type, String ext) {
        if (BusinessConstants.MAT_BP.equals(type) && !BusinessConstants.BP_EXTENSIONS.contains(ext)) {
            throw new BusinessException("商业计划书仅支持 Word 文档（.doc / .docx），当前文件类型：." + ext);
        }
        if (BusinessConstants.MAT_PPT.equals(type) && !BusinessConstants.PPT_EXTENSIONS.contains(ext)) {
            throw new BusinessException("参赛 PPT 仅支持 PDF 文件（.pdf），当前文件类型：." + ext);
        }
        if (BusinessConstants.MAT_PROOF.equals(type) && !BusinessConstants.PROOF_EXTENSIONS.contains(ext)) {
            throw new BusinessException("佐证材料仅支持 PDF、Word、图片（.jpg/.jpeg/.png）或 ZIP 压缩包，当前文件类型：." + ext);
        }
    }

    private void deleteStoredFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Path path = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(relativePath).normalize();
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("旧材料文件删除失败：{}", e.getMessage());
        }
    }

    @Override
    public List<MaterialVO> listByRegistration(Long registrationId) {
        Registration reg = registrationMapper.selectById(registrationId);
        if (reg == null) {
            throw new BusinessException("报名记录不存在");
        }
        LoginUser loginUser = UserContext.require();
        if (!loginUser.isAdmin() && !reg.getUserId().equals(loginUser.getUserId())) {
            throw new BusinessException(403, "无权查看他人的参赛材料");
        }
        List<Material> list = lambdaQuery().eq(Material::getRegistrationId, registrationId)
                .orderByAsc(Material::getMaterialType).list();
        return toVoList(list);
    }

    @Override
    public PageResult<MaterialVO> pageMaterials(MaterialQuery query, boolean onlyMine) {
        LoginUser loginUser = UserContext.require();
        Long userId = onlyMine || !loginUser.isAdmin() ? loginUser.getUserId() : query.getUserId();
        long current = query.getCurrent() == null || query.getCurrent() < 1 ? 1 : query.getCurrent();
        long size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), 100);
        Page<Material> page = lambdaQuery()
                .eq(userId != null, Material::getUserId, userId)
                .eq(query.getCompetitionId() != null, Material::getCompetitionId, query.getCompetitionId())
                .eq(query.getRegistrationId() != null, Material::getRegistrationId, query.getRegistrationId())
                .eq(notBlank(query.getMaterialType()), Material::getMaterialType, query.getMaterialType())
                .eq(notBlank(query.getStatus()), Material::getStatus, query.getStatus())
                .and(notBlank(query.getKeyword()), w -> w.like(Material::getOriginalName, query.getKeyword())
                        .or().like(Material::getFileName, query.getKeyword()))
                .orderByDesc(Material::getUpdateTime)
                .page(new Page<>(current, size));
        List<MaterialVO> records = toVoList(page.getRecords());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public Material requireDownloadable(Long id) {
        Material material = getById(id);
        if (material == null) {
            throw new BusinessException("材料不存在或已删除");
        }
        LoginUser loginUser = UserContext.require();
        if (!loginUser.isAdmin() && !material.getUserId().equals(loginUser.getUserId())) {
            throw new BusinessException(403, "无权下载他人的参赛材料");
        }
        return material;
    }

    @Override
    public void deleteMaterial(Long id) {
        Material material = getById(id);
        if (material == null) {
            throw new BusinessException("材料不存在或已删除");
        }
        LoginUser loginUser = UserContext.require();
        if (!loginUser.isAdmin() && !material.getUserId().equals(loginUser.getUserId())) {
            throw new BusinessException(403, "只能删除本人上传的材料");
        }
        if (isLocked(material.getRegistrationId())) {
            throw new BusinessException("已超过材料提交截止时间或竞赛已进入评审阶段，禁止删除材料");
        }
        removeById(id);
        deleteStoredFile(material.getFilePath());
    }

    @Override
    public byte[] exportZip(MaterialQuery query) {
        List<Material> materials = lambdaQuery()
                .eq(query.getCompetitionId() != null, Material::getCompetitionId, query.getCompetitionId())
                .eq(query.getRegistrationId() != null, Material::getRegistrationId, query.getRegistrationId())
                .eq(notBlank(query.getMaterialType()), Material::getMaterialType, query.getMaterialType())
                .eq(notBlank(query.getStatus()), Material::getStatus, query.getStatus())
                .orderByAsc(Material::getCompetitionId, Material::getRegistrationId, Material::getMaterialType)
                .list();
        if (materials.isEmpty()) {
            throw new BusinessException("没有符合条件的参赛材料可导出");
        }
        Map<Long, Registration> regMap = registrationMapper.selectBatchIds(
                        materials.stream().map(Material::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        int count = 0;
        try (ZipOutputStream zos = new ZipOutputStream(bos, java.nio.charset.StandardCharsets.UTF_8)) {
            for (Material m : materials) {
                Path path = Paths.get(uploadDir).toAbsolutePath().normalize()
                        .resolve(m.getFilePath() == null ? "" : m.getFilePath()).normalize();
                if (!Files.exists(path) || !Files.isRegularFile(path)) {
                    log.warn("材料文件缺失，已跳过：{}", m.getFilePath());
                    continue;
                }
                Registration reg = regMap.get(m.getRegistrationId());
                String folder = (reg == null ? "未知项目" : reg.getCode() + "_" + reg.getProjectName());
                folder = safeName(folder);
                String typeName = BusinessConstants.MATERIAL_TYPE_NAMES.getOrDefault(m.getMaterialType(), m.getMaterialType());
                String entryName = folder + "/" + typeName + "/" + safeName(m.getOriginalName());
                zos.putNextEntry(new ZipEntry(entryName));
                Files.copy(path, zos);
                zos.closeEntry();
                count++;
            }
            if (count == 0) {
                throw new BusinessException("所选材料的文件均已丢失，无法导出");
            }
        } catch (IOException e) {
            log.error("材料打包导出失败：{}", e.getMessage(), e);
            throw new BusinessException("材料打包导出失败，请稍后重试");
        }
        return bos.toByteArray();
    }

    @Override
    public boolean isLocked(Long registrationId) {
        Registration reg = registrationMapper.selectById(registrationId);
        if (reg == null) {
            return true;
        }
        Competition comp = competitionMapper.selectById(reg.getCompetitionId());
        if (comp == null) {
            return true;
        }
        if (comp.getSubmitDeadline() != null && LocalDateTime.now().isAfter(comp.getSubmitDeadline())) {
            return true;
        }
        return BusinessConstants.COMP_REVIEWING.equals(comp.getStatus())
                || BusinessConstants.COMP_PUBLICITY.equals(comp.getStatus())
                || BusinessConstants.COMP_FINISHED.equals(comp.getStatus());
    }

    @Override
    public void markReviewStatus(Long registrationId, String status, String comment) {
        lambdaUpdate().eq(Material::getRegistrationId, registrationId)
                .set(Material::getStatus, status)
                .set(Material::getReviewComment, comment)
                .update();
    }

    /** 材料实体批量转 VO：补充项目、竞赛、学生、类型名称及可修改标记 */
    private List<MaterialVO> toVoList(List<Material> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Registration> regMap = registrationMapper.selectBatchIds(
                        list.stream().map(Material::getRegistrationId).distinct().toList())
                .stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
        Map<Long, Competition> compMap = competitionMapper.selectBatchIds(
                        list.stream().map(Material::getCompetitionId).distinct().toList())
                .stream().collect(Collectors.toMap(Competition::getId, Function.identity()));
        Map<Long, User> userMap = userMapper.selectBatchIds(
                        list.stream().map(Material::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, Boolean> lockedCache = new HashMap<>();
        LoginUser loginUser = UserContext.get();
        List<MaterialVO> result = new ArrayList<>();
        for (Material m : list) {
            MaterialVO vo = new MaterialVO();
            BeanUtils.copyProperties(m, vo);
            Registration reg = regMap.get(m.getRegistrationId());
            Competition comp = compMap.get(m.getCompetitionId());
            User user = userMap.get(m.getUserId());
            vo.setRegistrationCode(reg == null ? "" : reg.getCode());
            vo.setProjectName(reg == null ? "" : reg.getProjectName());
            vo.setCompetitionName(comp == null ? "" : comp.getName());
            vo.setStudentName(user == null ? "" : user.getRealName());
            vo.setMaterialTypeName(BusinessConstants.MATERIAL_TYPE_NAMES.getOrDefault(m.getMaterialType(), m.getMaterialType()));
            vo.setSubmitDeadlineText(comp == null || comp.getSubmitDeadline() == null ? "" : TIME_FMT.format(comp.getSubmitDeadline()));
            boolean locked = lockedCache.computeIfAbsent(m.getRegistrationId(), this::isLocked);
            boolean owner = loginUser != null && (loginUser.isAdmin() || m.getUserId().equals(loginUser.getUserId()));
            vo.setCanModify(owner && !locked);
            result.add(vo);
        }
        return result;
    }

    /** 去掉 ZIP 条目名中的非法字符，避免解压异常与路径穿越 */
    private String safeName(String name) {
        if (name == null || name.isBlank()) {
            return "未命名";
        }
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private boolean notBlank(String text) {
        return text != null && !text.isBlank();
    }
}
