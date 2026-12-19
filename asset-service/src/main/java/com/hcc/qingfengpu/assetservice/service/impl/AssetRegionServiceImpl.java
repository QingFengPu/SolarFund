package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.assetservice.domain.dto.RegionDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetCompany;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetRegion;
import com.hcc.qingfengpu.assetservice.domain.vo.RegionVO;
import com.hcc.qingfengpu.assetservice.mapper.AssetCompanyMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetRegionMapper;
import com.hcc.qingfengpu.assetservice.service.AssetRegionService;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.auditclient.utils.AuditEventBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditObjectBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditUtil;
import com.hcc.qingfengpu.common.constant.CodePrefix;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.constant.StatusConstants;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.hcc.qingfengpu.common.constant.audit.AuditSummaryField;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.common.utils.CodeGenerator;
import com.hcc.qingfengpu.common.utils.PageConvertor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetRegionServiceImpl extends ServiceImpl<AssetRegionMapper, AssetRegion>
        implements AssetRegionService {

    private static final String ASSET_SERVICE = "ASSET_SERVICE";

    private final AssetCompanyMapper assetCompanyMapper;
    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;

    @Override
    public PageResult<RegionVO> getRegions(RegionDTO.RegionQueryDTO params, PageDTO page) {
        int pageNum = page.getPage() == null || page.getPage() < 1 ? 1 : page.getPage();
        int pageSize = page.getSize() == null || page.getSize() < 1 ? 10 : page.getSize();
        String keyword = params.getKeyword();
        String status = params.getStatus();
        LambdaQueryWrapper<AssetRegion> wrapper = new LambdaQueryWrapper<AssetRegion>()
                .select(AssetRegion::getRegionId, AssetRegion::getName)
                .eq(params.getCompanyId() != null, AssetRegion::getCompanyId, params.getCompanyId())
                .eq(StringUtils.hasText(status), AssetRegion::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w.like(AssetRegion::getName, keyword.strip())
                        .or().like(AssetRegion::getRegionCode, keyword.strip()))
                .orderByDesc(AssetRegion::getRegionId);

        Page<AssetRegion> regions = this.page(new Page<>(pageNum, pageSize), wrapper);
        return PageConvertor.convert(regions, RegionVO::new);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public RegionVO createRegion(RegionDTO.RegionCreateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "REGION_CREATE");
        if (params.getCompanyId() == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请选择所属公司"));
        }
        String name = validateName(params.getName(), auditBuilder);
        String status = params.getStatus() == null ? StatusConstants.ACTIVE : params.getStatus();
        validateStatus(status, auditBuilder);

        AssetCompany company = assetCompanyMapper.selectById(params.getCompanyId());
        if (company == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "所属公司不存在"));
        }
        if (StatusConstants.DISABLED.equals(company.getStatus())) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "所属公司已停用"));
        }

        AssetRegion region = new AssetRegion();
        region.setCompanyId(company.getCompanyId());
        region.setRegionCode(CodeGenerator.generate(CodePrefix.REGION));
        region.setName(name);
        region.setStatus(status);
        if (!this.save(region)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }

        auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, "REGION", region.getRegionId().toString()))
                .after(Map.of("companyId", region.getCompanyId(), "regionCode", region.getRegionCode(),
                        "name", name, AuditSummaryField.STATUS, status));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        return BeanConvertor.convert(region, RegionVO::new);
    }

    @Override
    public RegionVO.RegionDetailVO getRegionById(Long regionId) {
        AssetRegion region = this.getById(regionId);
        if (region == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "地区不存在");
        }
        return BeanConvertor.convert(region, RegionVO.RegionDetailVO::new);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateRegion(Long regionId, RegionDTO.RegionUpdateDTO params) {
        updateRegion(regionId, params.getName(), params.getStatus(), "REGION_UPDATE");
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void disableRegion(Long regionId) {
        updateRegion(regionId, null, StatusConstants.DISABLED, "REGION_DISABLE");
    }

    private void updateRegion(Long regionId, String name, String status, String action) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, action)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, "REGION", regionId.toString()));
        if (name == null && status == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供地区名称或状态"));
        }
        if (name != null) {
            name = validateName(name, auditBuilder);
        }
        if (status != null) {
            validateStatus(status, auditBuilder);
        }

        AssetRegion region = this.getById(regionId);
        if (region == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "地区不存在"));
        }
        boolean updated = this.lambdaUpdate()
                .eq(AssetRegion::getRegionId, regionId)
                .set(name != null, AssetRegion::getName, name)
                .set(status != null, AssetRegion::getStatus, status)
                .update();
        if (!updated) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }

        auditBuilder.before(Map.of("name", region.getName(), AuditSummaryField.STATUS, region.getStatus()))
                .after(Map.of("name", name == null ? region.getName() : name,
                        AuditSummaryField.STATUS, status == null ? region.getStatus() : status));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

    private String validateName(String name, AuditEventBuilder auditBuilder) {
        String value = name == null ? "" : name.strip();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > 128) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "地区名称应为1至128个字符"));
        }
        return value;
    }

    private void validateStatus(String status, AuditEventBuilder auditBuilder) {
        if (!StatusConstants.ACTIVE.equals(status) && !StatusConstants.DISABLED.equals(status)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "地区状态无效"));
        }
    }
}
