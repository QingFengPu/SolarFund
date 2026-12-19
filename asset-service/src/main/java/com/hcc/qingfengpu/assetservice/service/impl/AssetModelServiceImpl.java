package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.assetservice.domain.dto.DeviceModelDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetModel;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceModelVO;
import com.hcc.qingfengpu.assetservice.mapper.AssetModelMapper;
import com.hcc.qingfengpu.assetservice.service.AssetModelService;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.auditclient.utils.AuditEventBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditObjectBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditUtil;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.constant.StatusConstants;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.hcc.qingfengpu.common.constant.audit.AuditSummaryField;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.common.utils.PageConvertor;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetModelServiceImpl extends ServiceImpl<AssetModelMapper, AssetModel>
        implements AssetModelService {

    private static final String ASSET_SERVICE = "ASSET_SERVICE";
    private static final Set<String> DEVICE_TYPES = Set.of("PANEL", "CONTROLLER", "INVERTER");

    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;

    @Override
    public PageResult<DeviceModelVO> getDeviceModels(PageDTO pageDTO, DeviceModelDTO.DeviceModelQueryDTO params) {
        String keyword = params.getKeyword() == null ? null : params.getKeyword().strip();
        LambdaQueryWrapper<AssetModel> wrapper = new LambdaQueryWrapper<AssetModel>()
                .select(AssetModel::getDeviceModelId, AssetModel::getDeviceType, AssetModel::getManufacturer,
                        AssetModel::getModelCode, AssetModel::getStatus)
                .eq(StringUtils.hasText(params.getDeviceType()), AssetModel::getDeviceType, params.getDeviceType())
                .eq(StringUtils.hasText(params.getStatus()), AssetModel::getStatus, params.getStatus())
                .and(StringUtils.hasText(keyword), w -> w.like(AssetModel::getModelCode, keyword)
                        .or().like(AssetModel::getManufacturer, keyword))
                .orderByDesc(AssetModel::getDeviceModelId);
        Page<AssetModel> models = this.page(buildPage(pageDTO), wrapper);
        return PageConvertor.convert(models, DeviceModelVO::new);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public DeviceModelVO createDeviceModel(DeviceModelDTO.DeviceModelCreateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DEVICE_MODEL_CREATE");
        try {
            AssetModel model = BeanConvertor.convert(params, AssetModel::new);
            model.setDeviceType(normalizeDeviceType(model.getDeviceType()));
            model.setManufacturer(normalizeManufacturer(model.getManufacturer()));
            model.setModelCode(requiredText(model.getModelCode(), 64, "型号编码"));
            model.setSpecification(requireSpecification(model.getSpecification()));
            model.setStatus(StatusConstants.ACTIVE);
            try {
                if (!this.save(model)) {
                    throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
            } catch (DuplicateKeyException e) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "同类型、制造商和型号编码的设备型号已存在");
            }
            auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, "DEVICE_MODEL", model.getDeviceModelId().toString()))
                    .after(summary(model));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
            return BeanConvertor.convert(model, DeviceModelVO::new);
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    @Override
    public DeviceModelVO.DeviceModelDetailVO getDeviceModelById(Long modelId) {
        AssetModel model = getById(modelId);
        if (model == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在");
        }
        DeviceModelVO.DeviceModelDetailVO detail = BeanConvertor.convert(model, DeviceModelVO.DeviceModelDetailVO::new);
        detail.setSpecification(asMap(model.getSpecification()));
        return detail;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateDeviceModel(Long modelId, DeviceModelDTO.DeviceModelUpdateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DEVICE_MODEL_UPDATE")
                .object(AuditObjectBuilder.create(ASSET_SERVICE, "DEVICE_MODEL", modelId.toString()));
        try {
            AssetModel model = getById(modelId);
            if (model == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在");
            }
            AssetModel changes = BeanConvertor.convert(params, AssetModel::new);
            if (changes.getStatus() != null && !StatusConstants.ACTIVE.equals(changes.getStatus())
                    && !StatusConstants.DISABLED.equals(changes.getStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号状态无效");
            }
            if (changes.getManufacturer() != null) {
                changes.setManufacturer(normalizeManufacturer(changes.getManufacturer()));
            }
            if (changes.getModelCode() != null) {
                changes.setModelCode(requiredText(changes.getModelCode(), 64, "型号编码"));
            }
            if (changes.getSpecification() != null) {
                changes.setSpecification(requireSpecification(changes.getSpecification()));
            }
            if (changes.getModelCode() == null && params.getModelCode() != null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号字段无效");
            }
            if (params.getManufacturer() == null && changes.getModelCode() == null
                    && changes.getSpecification() == null && changes.getStatus() == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供要修改的设备型号信息");
            }
            try {
                boolean updated = this.lambdaUpdate()
                        .eq(AssetModel::getDeviceModelId, modelId)
                        .set(changes.getManufacturer() != null || params.getManufacturer() != null,
                                AssetModel::getManufacturer, changes.getManufacturer())
                        .set(changes.getModelCode() != null, AssetModel::getModelCode, changes.getModelCode())
                        .set(changes.getSpecification() != null, AssetModel::getSpecification, changes.getSpecification())
                        .set(changes.getStatus() != null, AssetModel::getStatus, changes.getStatus())
                        .update();
                if (!updated && !sameValues(model, changes, params)) {
                    throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
            } catch (DuplicateKeyException e) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "同类型、制造商和型号编码的设备型号已存在");
            }
            auditBuilder.before(summary(model)).after(summary(merge(model, changes, params)));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void disableDeviceModel(Long modelId) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DEVICE_MODEL_DISABLE")
                .object(AuditObjectBuilder.create(ASSET_SERVICE, "DEVICE_MODEL", modelId.toString()));
        try {
            AssetModel model = getById(modelId);
            if (model == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在");
            }
            if (!StatusConstants.DISABLED.equals(model.getStatus())) {
                boolean updated = this.lambdaUpdate().eq(AssetModel::getDeviceModelId, modelId)
                        .set(AssetModel::getStatus, StatusConstants.DISABLED).update();
                if (!updated) {
                    throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
            }
            auditBuilder.before(Map.of(AuditSummaryField.STATUS, model.getStatus()))
                    .after(Map.of(AuditSummaryField.STATUS, StatusConstants.DISABLED));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    private <T> Page<T> buildPage(PageDTO pageDTO) {
        int page = pageDTO.getPage() == null || pageDTO.getPage() < 1 ? 1 : pageDTO.getPage();
        int size = pageDTO.getSize() == null || pageDTO.getSize() < 1 ? 10 : pageDTO.getSize();
        return new Page<>(page, size);
    }

    private String normalizeDeviceType(String deviceType) {
        String value = deviceType == null ? "" : deviceType.strip().toUpperCase();
        if (!DEVICE_TYPES.contains(value)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备类型无效");
        }
        return value;
    }

    private String normalizeManufacturer(String manufacturer) {
        if (manufacturer == null || manufacturer.isBlank()) {
            return null;
        }
        return requiredText(manufacturer, 120, "制造商");
    }

    private String requiredText(String value, int maxLength, String field) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isEmpty() || normalized.codePointCount(0, normalized.length()) > maxLength) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, field + "应为1至" + maxLength + "个字符");
        }
        return normalized;
    }

    private Object requireSpecification(Object specification) {
        if (!(specification instanceof Map<?, ?> values)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供型号规格参数对象");
        }
        return new LinkedHashMap<>(values);
    }

    private Map<String, Object> asMap(Object value) {
        if (!(value instanceof Map<?, ?> values)) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        values.forEach((key, item) -> result.put(String.valueOf(key), item));
        return result;
    }

    private Map<String, Object> summary(AssetModel model) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("deviceType", model.getDeviceType());
        values.put("manufacturer", model.getManufacturer());
        values.put("modelCode", model.getModelCode());
        values.put("specification", model.getSpecification());
        values.put(AuditSummaryField.STATUS, model.getStatus());
        return values;
    }

    private AssetModel merge(AssetModel original, AssetModel changes, DeviceModelDTO.DeviceModelUpdateDTO params) {
        AssetModel merged = BeanConvertor.convert(original, AssetModel::new);
        if (params.getManufacturer() != null) merged.setManufacturer(changes.getManufacturer());
        if (changes.getModelCode() != null) merged.setModelCode(changes.getModelCode());
        if (changes.getSpecification() != null) merged.setSpecification(changes.getSpecification());
        if (changes.getStatus() != null) merged.setStatus(changes.getStatus());
        return merged;
    }

    private boolean sameValues(AssetModel original, AssetModel changes, DeviceModelDTO.DeviceModelUpdateDTO params) {
        return (params.getManufacturer() == null || java.util.Objects.equals(original.getManufacturer(), changes.getManufacturer()))
                && (changes.getModelCode() == null || java.util.Objects.equals(original.getModelCode(), changes.getModelCode()))
                && (changes.getSpecification() == null || java.util.Objects.equals(original.getSpecification(), changes.getSpecification()))
                && (changes.getStatus() == null || java.util.Objects.equals(original.getStatus(), changes.getStatus()));
    }
}
