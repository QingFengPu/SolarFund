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
import com.hcc.qingfengpu.common.constant.audit.AuditAction;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.hcc.qingfengpu.common.constant.audit.AuditSummaryField;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.common.utils.PageConvertor;
import com.hcc.qingfengpu.common.utils.ToolsUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.hcc.qingfengpu.common.constant.AssetConstants.DEVICE_TYPES;
import static com.hcc.qingfengpu.common.constant.CodePrefix.DEVICE_MODEL_PREFIX;
import static com.hcc.qingfengpu.common.constant.CodePrefix.DEVICE_PREFIX;
import static com.hcc.qingfengpu.common.constant.audit.AuditDomain.ASSET_SERVICE;
import static com.hcc.qingfengpu.common.constant.audit.AuditObjectType.OBJECT_DEVICE_MODEL;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetModelServiceImpl extends ServiceImpl<AssetModelMapper, AssetModel>
        implements AssetModelService {

    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;

    @Override
    public PageResult<DeviceModelVO> getDeviceModels(PageDTO pageDTO, DeviceModelDTO.DeviceModelQueryDTO params) {
        String keyword = params.getKeyword() == null ? null : params.getKeyword().strip();
        LambdaQueryWrapper<AssetModel> wrapper = new LambdaQueryWrapper<AssetModel>()
                .eq(StringUtils.hasText(params.getDeviceType()), AssetModel::getDeviceType, params.getDeviceType())
                .eq(StringUtils.hasText(params.getStatus()), AssetModel::getStatus, params.getStatus())
                .and(StringUtils.hasText(keyword), w -> w.like(AssetModel::getModelCode, keyword)
                        .or().like(AssetModel::getManufacturer, keyword))
                .orderByDesc(AssetModel::getDeviceModelId);
        Page<AssetModel> models = this.page(ToolsUtil.buildPage(pageDTO), wrapper);
        return PageConvertor.convert(models, DeviceModelVO::new);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void createDeviceModel(DeviceModelDTO.DeviceModelCreateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DEVICE_MODEL_CREATE);

        AssetModel model = BeanConvertor.convert(params, AssetModel::new);
        String deviceType = model.getDeviceType();
        if (!DEVICE_TYPES.contains(deviceType)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "设备类型无效"));
        }

        model.setModelCode(ToolsUtil.generateCode(DEVICE_MODEL_PREFIX));
        if (!(model.getSpecification() instanceof Map<?, ?> values)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供型号规格参数对象"));
        }

        model.setSpecification(new LinkedHashMap<>(values));
        model.setStatus(StatusConstants.ACTIVE);
        if (!this.save(model)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }
        auditBuilder.object(AuditObjectBuilder.create(
                        ASSET_SERVICE, OBJECT_DEVICE_MODEL, model.getDeviceModelId().toString()))
                .after(summary(model));

        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

    @Override
    public DeviceModelVO.DeviceModelDetailVO getDeviceModelById(Long modelId) {
        AssetModel model = getById(modelId);

        if (model == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在");
        }

        DeviceModelVO.DeviceModelDetailVO detail =
                BeanConvertor.convert(model, DeviceModelVO.DeviceModelDetailVO::new);

        if (model.getSpecification() instanceof Map<?, ?> values) {
            Map<String, Object> specification = new LinkedHashMap<>();
            values.forEach((key, item) -> specification.put(String.valueOf(key), item));
            detail.setSpecification(specification);
        } else {
            detail.setSpecification(Map.of());
        }

        return detail;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateDeviceModel(Long modelId, DeviceModelDTO.DeviceModelUpdateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DEVICE_MODEL_UPDATE)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_DEVICE_MODEL, modelId.toString()));
        AssetModel model = getById(modelId);
        if (model == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在"));
        }

        AssetModel changes = BeanConvertor.convert(params, AssetModel::new);

        if (changes.getManufacturer() != null) {
            changes.setManufacturer(changes.getManufacturer().isBlank() ? "" : changes.getManufacturer());
        }

        if (changes.getSpecification() != null) {
            if (!(changes.getSpecification() instanceof Map<?, ?> values)) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供型号规格参数对象"));
            }
            changes.setSpecification(new LinkedHashMap<>(values));
        }
        if (params.getManufacturer() == null && changes.getModelCode() == null && changes.getSpecification() == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供要修改的设备型号信息"));
        }

        changes.setDeviceModelId(modelId);
        boolean updated = this.updateById(changes);
        if (!updated) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }
        AssetModel merged = BeanConvertor.convert(model, AssetModel::new);
        if (params.getManufacturer() != null) {
            merged.setManufacturer(changes.getManufacturer());
        }
        if (changes.getModelCode() != null) {
            merged.setModelCode(changes.getModelCode());
        }
        if (changes.getSpecification() != null) {
            merged.setSpecification(changes.getSpecification());
        }
        auditBuilder.before(summary(model)).after(summary(merged));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void disableDeviceModel(Long modelId) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(
                        ASSET_SERVICE, ModuleConstants.M02, AuditAction.DEVICE_MODEL_DISABLE)
                .object(AuditObjectBuilder.create(
                        ASSET_SERVICE, OBJECT_DEVICE_MODEL, modelId.toString()));

        try {
            AssetModel model = getById(modelId);

            if (model == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在");
            }

            if (!StatusConstants.DISABLED.equals(model.getStatus())) {
                boolean updated = this.lambdaUpdate()
                        .eq(AssetModel::getDeviceModelId, modelId)
                        .set(AssetModel::getStatus, StatusConstants.DISABLED)
                        .update();

                if (!updated) {
                    throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
            }

            auditBuilder
                    .before(Map.of(AuditSummaryField.STATUS, model.getStatus()))
                    .after(Map.of(AuditSummaryField.STATUS, StatusConstants.DISABLED));

            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());

        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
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
}