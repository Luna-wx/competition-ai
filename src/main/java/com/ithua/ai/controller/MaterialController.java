package com.ithua.ai.controller;

import com.ithua.ai.annotation.RequireRole;
import com.ithua.ai.entity.po.Material;
import com.ithua.ai.entity.query.MaterialQuery;
import com.ithua.ai.entity.vo.MaterialVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.service.IMaterialService;
import com.ithua.ai.service.IOperationLogService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 参赛材料提交、下载与资料提取接口
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/materials")
@RequiredArgsConstructor
public class MaterialController {

    private final IMaterialService materialService;
    private final IOperationLogService operationLogService;

    /** 文件存储根目录（与 application.yaml 中 app.upload-dir 一致） */
    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    /** 上传/更新参赛材料：商业计划书（Word）、参赛 PPT（PDF）、佐证材料 */
    @PostMapping("/upload")
    public Result<MaterialVO> upload(@RequestParam Long registrationId,
                                     @RequestParam String materialType,
                                     @RequestParam("file") MultipartFile file) {
        MaterialVO vo = materialService.upload(registrationId, materialType, file);
        operationLogService.record("提交材料", "项目「" + vo.getProjectName() + "」上传" + vo.getMaterialTypeName()
                + "：" + vo.getOriginalName() + "（v" + vo.getVersion() + "）");
        return Result.success(vo.getMaterialTypeName() + "上传成功（v" + vo.getVersion() + "）", vo);
    }

    /** 查询某报名项目的材料列表 */
    @GetMapping("/registration/{registrationId}")
    public Result<List<MaterialVO>> listByRegistration(@PathVariable Long registrationId) {
        return Result.success(materialService.listByRegistration(registrationId));
    }

    /** 分页查询材料（管理员查看全部，学生仅查看本人） */
    @GetMapping
    public Result<PageResult<MaterialVO>> page(MaterialQuery query) {
        return Result.success(materialService.pageMaterials(query, false));
    }

    /** 查询某项目材料是否已锁定（截止时间锁） */
    @GetMapping("/lock/{registrationId}")
    public Result<Map<String, Object>> lock(@PathVariable Long registrationId) {
        boolean locked = materialService.isLocked(registrationId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("registrationId", registrationId);
        data.put("locked", locked);
        data.put("tip", locked ? "已超过材料提交截止时间或竞赛已进入评审阶段，禁止上传、修改或删除材料"
                : "材料提交开放中，截止时间前可覆盖上传，版本号自动 +1");
        return Result.success(data);
    }

    /** 下载材料文件（管理员或材料上传者本人） */
    @GetMapping("/{id}/download")
    public void download(@PathVariable Long id, HttpServletResponse response) throws IOException {
        Material material = materialService.requireDownloadable(id);
        Path path = Paths.get(uploadDir).toAbsolutePath().normalize()
                .resolve(material.getFilePath() == null ? "" : material.getFilePath()).normalize();
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new BusinessException("材料文件不存在或已被清理");
        }
        String fileName = material.getOriginalName() == null || material.getOriginalName().isBlank()
                ? material.getFileName() : material.getOriginalName();
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/octet-stream");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        response.setContentLengthLong(Files.size(path));
        Files.copy(path, response.getOutputStream());
        response.getOutputStream().flush();
    }

    /** 删除材料（截止时间前，本人或管理员） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        materialService.deleteMaterial(id);
        operationLogService.record("删除材料", "删除材料 ID=" + id);
        return Result.success("材料已删除", null);
    }

    /** 资料提取：管理员按竞赛/项目/类型批量打包导出参赛材料（ZIP） */
    @GetMapping("/export")
    @RequireRole
    public void export(MaterialQuery query, HttpServletResponse response) throws IOException {
        byte[] zip = materialService.exportZip(query);
        String time = DateTimeFormatter.ofPattern("yyyyMMddHHmm").format(LocalDateTime.now());
        String fileName = "竞赛材料提取_" + time + ".zip";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        response.setContentLength(zip.length);
        response.getOutputStream().write(zip);
        response.getOutputStream().flush();
        operationLogService.record("资料提取", "批量导出参赛材料，" + zip.length + " 字节，筛选：竞赛=" + query.getCompetitionId()
                + "，项目=" + query.getRegistrationId() + "，类型=" + query.getMaterialType());
    }
}
