package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetCompany;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDeviceSite;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetModel;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetRegion;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetStation;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceVO;
import com.hcc.qingfengpu.assetservice.mapper.AssetCompanyMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetDeviceMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetDeviceSiteMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetModelMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetRegionMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetStationMapper;
import com.hcc.qingfengpu.assetservice.service.AssetDeviceService;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.auditclient.utils.AuditEventBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditObjectBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditUtil;
import com.hcc.qingfengpu.common.constant.CodePrefix;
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
import com.hcc.qingfengpu.common.utils.ToolsUtil;
import com.hcc.qingfengpu.common.utils.PageConvertor;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.hcc.qingfengpu.common.constant.CodePrefix.DEVICE_PREFIX;
import static com.hcc.qingfengpu.common.constant.audit.AuditDomain.ASSET_SERVICE;
import static com.hcc.qingfengpu.common.constant.audit.AuditObjectType.OBJECT_DEVICE;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetDeviceServiceImpl extends ServiceImpl<AssetDeviceMapper, AssetDevice>
        implements AssetDeviceService {

    private final AssetCompanyMapper assetCompanyMapper;
    private final AssetModelMapper assetModelMapper;
    private final AssetDeviceSiteMapper assetDeviceSiteMapper;
    private final AssetStationMapper assetStationMapper;
    private final AssetRegionMapper assetRegionMapper;
    private final AssetDeviceMapper assetDeviceMapper;
    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;

    @Override
    public List<DeviceVO.DeviceHistoryVO> getDeviceHistory(Long deviceId) {
        AssetDevice device = assetDeviceMapper.selectById(deviceId);
        if (device == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
        List<AssetDeviceSite> placements = assetDeviceSiteMapper.selectList(new LambdaQueryWrapper<AssetDeviceSite>()
                .eq(AssetDeviceSite::getDeviceId, deviceId)
                .orderByDesc(AssetDeviceSite::getValidFrom, AssetDeviceSite::getPlacementId));
        if (placements.isEmpty()) return List.of();
        List<Long> stationIds = placements.stream().map(AssetDeviceSite::getStationId).distinct().toList();
        Map<Long, AssetStation> stations = assetStationMapper.selectList(new LambdaQueryWrapper<AssetStation>()
                        .in(AssetStation::getStationId, stationIds))
                .stream().collect(Collectors.toMap(AssetStation::getStationId, Function.identity()));
        return placements.stream().map(placement -> {
            DeviceVO.DeviceHistoryVO vo = BeanConvertor.convert(placement, DeviceVO.DeviceHistoryVO::new);
            AssetStation station = stations.get(placement.getStationId());
            if (station != null) {
                vo.setStationCode(station.getStationCode());
                vo.setStationName(station.getName());
            }
            return vo;
        }).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void transferDevice(Long deviceId, DeviceDTO.DeviceTransferDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DEVICE_TRANSFER)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_DEVICE, deviceId.toString()));
        try {
            AssetDevice device = assetDeviceMapper.selectByIdForUpdate(deviceId);
            if (device == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
            if (StatusConstants.DISABLED.equals(device.getStatus())
                    || StatusConstants.RETIRED.equals(device.getStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "已停用或退役的设备不能转移");
            }
            if (params.getTargetStationId() == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请选择目标电站");
            }
            LocalDateTime effectiveAt = params.getEffectiveAt() == null
                    ? LocalDateTime.now() : params.getEffectiveAt();
            AssetStation target = assetStationMapper.selectById(params.getTargetStationId());
            if (target == null || !StatusConstants.ACTIVE.equals(target.getStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在或已停用");
            }
            AssetDeviceSite current = assetDeviceSiteMapper.selectCurrentPlacement(deviceId, effectiveAt);
            if (current != null && current.getStationId().equals(target.getStationId())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备已经归属该电站");
            }
            AssetDeviceSite futurePlacement = assetDeviceSiteMapper.selectFuturePlacement(deviceId, effectiveAt);
            if (futurePlacement != null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "该时间之后已有设备归属记录，无法插入转移记录");
            }
            if (current != null) {
                if (assetDeviceSiteMapper.update(null, new LambdaUpdateWrapper<AssetDeviceSite>()
                        .eq(AssetDeviceSite::getPlacementId, current.getPlacementId())
                        .set(AssetDeviceSite::getValidTo, effectiveAt)) != 1) {
                    throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
            }
            AssetDeviceSite next = new AssetDeviceSite();
            next.setDeviceId(deviceId);
            next.setStationId(target.getStationId());
            next.setValidFrom(effectiveAt);
            if (assetDeviceSiteMapper.insert(next) != 1) {
                throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            }
            auditBuilder.before(Map.of("stationId", current == null ? "" : current.getStationId()))
                    .after(Map.of("stationId", target.getStationId(), "effectiveAt", effectiveAt));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void retireDevice(Long deviceId, DeviceDTO.DeviceRetireDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DEVICE_RETIRE)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_DEVICE, deviceId.toString()));
        try {
            AssetDevice device = assetDeviceMapper.selectByIdForUpdate(deviceId);
            if (device == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
            if (StatusConstants.RETIRED.equals(device.getStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备已经退役");
            }
            LocalDateTime retiredAt = params.getRetiredAt() == null
                    ? LocalDateTime.now() : params.getRetiredAt();
            if (device.getCommissionedAt() != null && retiredAt.isBefore(device.getCommissionedAt())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "退役时间不能早于投运时间");
            }
            AssetDeviceSite placement = assetDeviceSiteMapper.selectCurrentPlacement(deviceId, retiredAt);
            if (placement != null) {
                int closed = assetDeviceSiteMapper.update(null, new LambdaUpdateWrapper<AssetDeviceSite>()
                        .eq(AssetDeviceSite::getPlacementId, placement.getPlacementId())
                        .set(AssetDeviceSite::getValidTo, retiredAt));
                if (closed != 1) throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            }
            int updated = baseMapper.update(null, new LambdaUpdateWrapper<AssetDevice>()
                    .eq(AssetDevice::getDeviceId, deviceId)
                    .set(AssetDevice::getStatus, StatusConstants.RETIRED)
                    .set(AssetDevice::getRetiredAt, retiredAt));
            if (updated != 1) throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            auditBuilder.before(deviceSummary(device)).after(Map.of(AuditSummaryField.STATUS, StatusConstants.RETIRED,
                    "retiredAt", retiredAt));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void disableDevice(Long deviceId) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DEVICE_DISABLE)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_DEVICE, deviceId.toString()));
        try {
            AssetDevice device = assetDeviceMapper.selectByIdForUpdate(deviceId);
            if (device == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
            if (StatusConstants.RETIRED.equals(device.getStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "已退役设备不能修改状态");
            }
            if (!StatusConstants.DISABLED.equals(device.getStatus())) {
                baseMapper.update(null, new LambdaUpdateWrapper<AssetDevice>()
                        .eq(AssetDevice::getDeviceId, deviceId)
                        .set(AssetDevice::getStatus, StatusConstants.DISABLED));
            }
            auditBuilder.before(Map.of(AuditSummaryField.STATUS, device.getStatus()))
                    .after(Map.of(AuditSummaryField.STATUS, StatusConstants.DISABLED));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateDevice(Long deviceId, DeviceDTO.DeviceUpdateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DEVICE_UPDATE)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_DEVICE, deviceId.toString()));
        try {
            AssetDevice device = assetDeviceMapper.selectByIdForUpdate(deviceId);
            if (device == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
            if (StatusConstants.RETIRED.equals(device.getStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "已退役设备不能修改");
            }
            AssetDevice changes = new AssetDevice();
            boolean hasChange = false;
            boolean fieldsChanged = false;
            if (params.getName() != null) {
                String name = params.getName().strip();
                if (name.isEmpty() || name.codePointCount(0, name.length()) > 128) {
                    throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备名称应为1至128个字符");
                }
                if (!Objects.equals(device.getName(), name)) {
                    changes.setName(name);
                    fieldsChanged = true;
                }
                hasChange = true;
            }
            if (params.getDeviceModelId() != null) {
                AssetModel model = assetModelMapper.selectById(params.getDeviceModelId());
                if (model == null || !StatusConstants.ACTIVE.equals(model.getStatus())) {
                    throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在或已停用");
                }
                if (!Objects.equals(device.getDeviceModelId(), model.getDeviceModelId())) {
                    changes.setDeviceModelId(model.getDeviceModelId());
                    fieldsChanged = true;
                }
                hasChange = true;
            }
            if (params.getParameters() != null) {
                Map<String, Object> parameters = new LinkedHashMap<>(params.getParameters());
                Map<String, Object> oldParameters = new LinkedHashMap<>();
                if (device.getParameters() instanceof Map<?, ?> values) {
                    values.forEach((key, value) -> oldParameters.put(String.valueOf(key), value));
                }
                if (!Objects.equals(oldParameters, parameters)) {
                    changes.setParameters(parameters);
                    fieldsChanged = true;
                }
                hasChange = true;
            }
            if (params.getStatus() != null) {
                String status = getString(params);
                if (!status.equals(device.getStatus())) {
                    int updated = baseMapper.update(null, new LambdaUpdateWrapper<AssetDevice>()
                            .eq(AssetDevice::getDeviceId, deviceId)
                            .set(AssetDevice::getStatus, status));
                    if (updated != 1) throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
                hasChange = true;
            }
            if (!hasChange) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供要修改的设备信息");
            changes.setDeviceId(deviceId);
            if (fieldsChanged && !updateById(changes)) {
                throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            }
            auditBuilder.before(deviceSummary(device));
            AssetDevice updated = assetDeviceMapper.selectById(deviceId);
            if (updated == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
            auditBuilder.after(deviceSummary(updated));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    private static @NonNull String getString(DeviceDTO.DeviceUpdateDTO params) {
        String status = params.getStatus();
        if (!StatusConstants.PENDING.equals(status) && !StatusConstants.ACTIVE.equals(status)
                && !StatusConstants.DISABLED.equals(status) && !StatusConstants.RETIRED.equals(status)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备状态无效");
        }
        if (StatusConstants.RETIRED.equals(status)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请使用设备退役接口");
        }
        return status;
    }

    @Override
    public DeviceVO.DeviceDetailVO getDeviceById(Long deviceId) {
        AssetDevice device = assetDeviceMapper.selectById(deviceId);
        if (device == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
        DeviceVO.DeviceDetailVO detail = BeanConvertor.convert(device, DeviceVO.DeviceDetailVO::new);
        Map<String, Object> parameters = new LinkedHashMap<>();
        if (device.getParameters() instanceof Map<?, ?> values) {
            values.forEach((key, value) -> parameters.put(String.valueOf(key), value));
        }
        detail.setParameters(parameters);
        AssetModel model = assetModelMapper.selectById(detail.getDeviceModelId());
        if (model != null) {
            detail.setDeviceType(model.getDeviceType());
            detail.setManufacturer(model.getManufacturer());
            detail.setModelCode(model.getModelCode());
        }
        LocalDateTime now = LocalDateTime.now();
        AssetDeviceSite placement = assetDeviceSiteMapper.selectCurrentPlacement(deviceId, now);
        if (placement != null) {
            AssetStation station = assetStationMapper.selectById(placement.getStationId());
            if (station != null) {
                detail.setStationId(station.getStationId());
                detail.setStationName(station.getName());
                detail.setRegionId(station.getRegionId());
                AssetRegion region = assetRegionMapper.selectById(station.getRegionId());
                if (region != null) {
                    detail.setRegionName(region.getName());
                    detail.setCompanyId(region.getCompanyId());
                    AssetCompany company = assetCompanyMapper.selectById(region.getCompanyId());
                    if (company != null) detail.setCompanyName(company.getName());
                }
            }
        }
        return detail;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void createDevice(DeviceDTO.DeviceCreateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DEVICE_CREATE);
            AssetModel model = assetModelMapper.selectById(params.getDeviceModelId());
            if (model == null || !StatusConstants.ACTIVE.equals(model.getStatus())) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在或已停用"));
            }
            String name = params.getName() == null ? null : params.getName().strip();
            if (name == null || name.isEmpty() || name.codePointCount(0, name.length()) > 128) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "设备名称应为1至128个字符"));
            }
            if (params.getParameters() == null) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供设备参数"));
            }
            AssetStation station = null;
            if (params.getStationId() != null) {
                station = assetStationMapper.selectById(params.getStationId());
                if (station == null || !StatusConstants.ACTIVE.equals(station.getStatus())) {
                    throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在或已停用"));
                }
            }
            AssetDevice device = new AssetDevice();
            device.setDeviceCode(ToolsUtil.generateCode(DEVICE_PREFIX));
            device.setDeviceModelId(model.getDeviceModelId());
            device.setName(name);
            device.setParameters(new LinkedHashMap<>(params.getParameters()));
            device.setStatus(StatusConstants.ACTIVE);
            device.setCommissionedAt(LocalDateTime.now());
                if (baseMapper.insert(device) != 1) {
                    throw auditUtil.auditFailure(auditBuilder,new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
                }
            if (station != null) {
                AssetDeviceSite placement = new AssetDeviceSite();
                placement.setDeviceId(device.getDeviceId());
                placement.setStationId(station.getStationId());
                placement.setValidFrom(LocalDateTime.now());
                if (assetDeviceSiteMapper.insert(placement) != 1) {
                    throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
                }
            }
            auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_DEVICE,
                    device.getDeviceId().toString())).after(deviceSummary(device));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

    @Override
    public PageResult<DeviceVO> getDevices(PageDTO pageDTO, DeviceDTO.DeviceQueryDTO params) {
        LocalDateTime now = LocalDateTime.now();
        Page<AssetDevice> devices = assetDeviceMapper.selectPageByQuery(
                ToolsUtil.buildPage(pageDTO), params, now);
        PageResult<DeviceVO> result = PageConvertor.convert(devices, DeviceVO::new);
        List<DeviceVO> devicesList = result.getList();
        if (!devicesList.isEmpty()) {
            List<Long> modelIds = devicesList.stream().map(DeviceVO::getDeviceModelId)
                    .filter(Objects::nonNull).distinct().toList();
            if (!modelIds.isEmpty()) {
                Map<Long, AssetModel> models = assetModelMapper.selectList(new LambdaQueryWrapper<AssetModel>()
                                .in(AssetModel::getDeviceModelId, modelIds))
                        .stream().collect(Collectors.toMap(AssetModel::getDeviceModelId, Function.identity()));
                for (DeviceVO vo : devicesList) {
                    AssetModel model = models.get(vo.getDeviceModelId());
                    if (model != null) {
                        vo.setDeviceType(model.getDeviceType());
                        vo.setManufacturer(model.getManufacturer());
                        vo.setModelCode(model.getModelCode());
                    }
                }
            }
            List<Long> deviceIds = devicesList.stream().map(DeviceVO::getDeviceId).distinct().toList();
            List<AssetDeviceSite> placements = assetDeviceSiteMapper.selectList(new LambdaQueryWrapper<AssetDeviceSite>()
                    .in(AssetDeviceSite::getDeviceId, deviceIds)
                    .le(AssetDeviceSite::getValidFrom, now)
                    .and(w -> w.isNull(AssetDeviceSite::getValidTo).or().gt(AssetDeviceSite::getValidTo, now))
                    .orderByDesc(AssetDeviceSite::getValidFrom));
            Map<Long, AssetDeviceSite> current = new HashMap<>();
            placements.forEach(placement -> current.putIfAbsent(placement.getDeviceId(), placement));
            List<Long> stationIds = current.values().stream().map(AssetDeviceSite::getStationId).distinct().toList();
            Map<Long, AssetStation> stations = stationIds.isEmpty() ? Map.of()
                    : assetStationMapper.selectList(new LambdaQueryWrapper<AssetStation>()
                    .in(AssetStation::getStationId, stationIds)).stream()
                    .collect(Collectors.toMap(AssetStation::getStationId, Function.identity()));
            for (DeviceVO vo : devicesList) {
                AssetDeviceSite placement = current.get(vo.getDeviceId());
                if (placement == null) continue;
                AssetStation station = stations.get(placement.getStationId());
                if (station != null) {
                    vo.setStationId(station.getStationId());
                    vo.setStationName(station.getName());
                }
            }
        }
        return result;
    }

    private Map<String, Object> deviceSummary(AssetDevice device) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("deviceCode", device.getDeviceCode());
        values.put("deviceModelId", device.getDeviceModelId());
        values.put("name", device.getName());
        values.put(AuditSummaryField.STATUS, device.getStatus());
        values.put("commissionedAt", device.getCommissionedAt());
        values.put("retiredAt", device.getRetiredAt());
        return values;
    }

}
