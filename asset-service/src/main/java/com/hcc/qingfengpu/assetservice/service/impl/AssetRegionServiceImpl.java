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
import com.hcc.qingfengpu.common.utils.ToolsUtil;
import com.hcc.qingfengpu.common.utils.PageConvertor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;

import static com.hcc.qingfengpu.common.constant.CodePrefix.REGION_PREFIX;
import static com.hcc.qingfengpu.common.constant.audit.AuditAction.REGION_CREATE;
import static com.hcc.qingfengpu.common.constant.audit.AuditAction.REGION_DISABLE;
import static com.hcc.qingfengpu.common.constant.audit.AuditAction.REGION_UPDATE;
import static com.hcc.qingfengpu.common.constant.audit.AuditDomain.ASSET_SERVICE;
import static com.hcc.qingfengpu.common.constant.audit.AuditObjectType.OBJECT_REGION;
import static com.hcc.qingfengpu.common.constant.audit.AuditSummaryField.*;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetRegionServiceImpl extends ServiceImpl<AssetRegionMapper, AssetRegion>
        implements AssetRegionService {
    private final AssetCompanyMapper assetCompanyMapper;
    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;

    @Override
    public PageResult<RegionVO> getRegions(RegionDTO.RegionQueryDTO params, PageDTO page,Long companyId) {
        String keyword = params.getKeyword();
        String status = params.getStatus();
        LambdaQueryWrapper<AssetRegion> wrapper = new LambdaQueryWrapper<AssetRegion>()
                .eq(companyId != null, AssetRegion::getCompanyId, companyId)
                .eq(StringUtils.hasText(status), AssetRegion::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w.like(AssetRegion::getName, keyword)
                        .or()
                        .like(AssetRegion::getRegionCode, keyword))
                .orderByDesc(AssetRegion::getRegionId);

        Page<AssetRegion> regions = this.page(ToolsUtil.buildPage(page),wrapper);
        return PageConvertor.convert(regions, RegionVO::new);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public RegionVO createRegion(RegionDTO.RegionCreateDTO params , Long companyId) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, REGION_CREATE);
        if (companyId == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请选择所属公司"));
        }
        String name = params.getName();
        String value = name == null ? "" : name.strip();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > 128) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "地区名称应为1至128个字符"));
        }
        String status = params.getStatus() == null ? StatusConstants.ACTIVE : params.getStatus();
        if (!StatusConstants.ACTIVE.equals(status) && !StatusConstants.DISABLED.equals(status)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "地区状态无效"));
        }

        AssetCompany company = assetCompanyMapper.selectById(companyId);
        if (company == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "所属公司不存在"));
        }
        if (StatusConstants.DISABLED.equals(company.getStatus())) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "所属公司已停用"));
        }

        AssetRegion region = new AssetRegion();
        region.setCompanyId(company.getCompanyId());
        region.setRegionCode(ToolsUtil.generateCode(CodePrefix.REGION_PREFIX));
        region.setName(name);
        region.setStatus(status);
        if (!this.save(region)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }

        auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_REGION, region.getRegionId().toString()))
                .after(Map.of(COMPANY_ID, region.getCompanyId(), REGION_CODE, region.getRegionCode(),
                        REGION_NAME, name, AuditSummaryField.STATUS, status));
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
        updateRegion(regionId, params.getName(), params.getStatus(), REGION_UPDATE);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void disableRegion(Long regionId) {
        updateRegion(regionId, null, StatusConstants.DISABLED, REGION_DISABLE);
    }

    private void updateRegion(Long regionId, String name, String status, String action) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, action)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_REGION, regionId.toString()));
        if (name == null && status == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供地区名称或状态"));
        }
        if (name != null) {
            String value = name.strip();
            if (value.isEmpty() || value.codePointCount(0, value.length()) > 128) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "地区名称应为1至128个字符"));
            }
            name = value;
        }
        if (status != null) {
            if (!StatusConstants.ACTIVE.equals(status) && !StatusConstants.DISABLED.equals(status)) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "地区状态无效"));
            }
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
        auditBuilder.before(Map.of(REGION_NAME, region.getName(), AuditSummaryField.STATUS, region.getStatus()))
                .after(Map.of(REGION_NAME, name == null ? region.getName() : name,
                        AuditSummaryField.STATUS, status == null ? region.getStatus() : status));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

}
