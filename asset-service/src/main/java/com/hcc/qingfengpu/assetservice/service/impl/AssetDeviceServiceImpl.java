package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDeviceSite;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDuty;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetModel;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetRegion;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetStation;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceVO;
import com.hcc.qingfengpu.assetservice.domain.vo.DutyVO;
import com.hcc.qingfengpu.assetservice.mapper.AssetCompanyMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetDeviceMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetDeviceSiteMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetDutyMapper;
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
import com.hcc.qingfengpu.common.constant.audit.AuditObjectType;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.hcc.qingfengpu.common.constant.audit.AuditSummaryField;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.common.utils.CodeGenerator;
import com.hcc.qingfengpu.common.utils.PageConvertor;
import com.hcc.qingfengpu.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.util.function.SingletonSupplier;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetDeviceServiceImpl extends ServiceImpl<AssetDeviceMapper, AssetDevice>
        implements AssetDeviceService {

    private static final String ASSET_SERVICE = "ASSET_SERVICE";
    private final AssetCompanyMapper assetCompanyMapper;
    private final AssetModelMapper assetModelMapper;
    private final AssetDeviceSiteMapper assetDeviceSiteMapper;
    private final AssetStationMapper assetStationMapper;
    private final AssetRegionMapper assetRegionMapper;
    private final AssetDutyMapper assetDutyMapper;
    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;
    private final JdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;
    private final Supplier<String> statusColumn = SingletonSupplier.of(this::resolveStatusColumn);

    @Override
    public DeviceVO.DeviceRelationsVO getDeviceRelations(Long deviceId) {
        AssetDevice device = requireDevice(deviceId, false);
        DeviceVO.DeviceRelationsVO relations = new DeviceVO.DeviceRelationsVO();
        relations.setDeviceModelId(device.getDeviceModelId());
        AssetModel model = assetModelMapper.selectById(device.getDeviceModelId());
        if (model != null) {
            relations.setDeviceType(model.getDeviceType());
            relations.setManufacturer(model.getManufacturer());
            relations.setModelCode(model.getModelCode());
        }
        AssetDeviceSite current = currentPlacement(deviceId, LocalDateTime.now(ZoneOffset.UTC));
        if (current != null) {
            AssetStation station = assetStationMapper.selectById(current.getStationId());
            if (station != null) {
                relations.setStationId(station.getStationId());
                relations.setStationCode(station.getStationCode());
                relations.setStationName(station.getName());
                relations.setRegionId(station.getRegionId());
                AssetRegion region = assetRegionMapper.selectById(station.getRegionId());
                if (region != null) relations.setRegionName(region.getName());
            }
        }
        relations.setResponsibles(getDeviceResponsibles(deviceId));
        return relations;
    }

    @Override
    public List<DeviceVO.DeviceHistoryVO> getDeviceHistory(Long deviceId) {
        requireDevice(deviceId, false);
        List<AssetDeviceSite> placements = assetDeviceSiteMapper.selectList(new LambdaQueryWrapper<AssetDeviceSite>()
                .eq(AssetDeviceSite::getDeviceId, deviceId)
                .orderByDesc(AssetDeviceSite::getValidFrom, AssetDeviceSite::getPlacementId));
        if (placements.isEmpty()) return List.of();
        Map<Long, AssetStation> stations = assetStationMapper.selectBatchIds(
                        placements.stream().map(AssetDeviceSite::getStationId).distinct().toList())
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
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DEVICE_TRANSFER")
                .object(deviceObject(deviceId));
        try {
            AssetDevice device = requireDevice(deviceId, true);
            if (StatusConstants.DISABLED.equals(device.getLifecycleStatus())
                    || StatusConstants.RETIRED.equals(device.getLifecycleStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "已停用或退役的设备不能转移");
            }
            if (params.getTargetStationId() == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请选择目标电站");
            }
            LocalDateTime effectiveAt = params.getEffectiveAt() == null
                    ? LocalDateTime.now(ZoneOffset.UTC) : params.getEffectiveAt();
            AssetStation target = requireActiveStation(params.getTargetStationId());
            AssetDeviceSite current = currentPlacement(deviceId, effectiveAt);
            if (current != null && current.getStationId().equals(target.getStationId())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备已经归属该电站");
            }
            AssetDeviceSite futurePlacement = assetDeviceSiteMapper.selectOne(new LambdaQueryWrapper<AssetDeviceSite>()
                    .eq(AssetDeviceSite::getDeviceId, deviceId)
                    .gt(AssetDeviceSite::getValidFrom, effectiveAt)
                    .last("LIMIT 1"));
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
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DEVICE_RETIRE")
                .object(deviceObject(deviceId));
        try {
            AssetDevice device = requireDevice(deviceId, true);
            if (StatusConstants.RETIRED.equals(device.getLifecycleStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备已经退役");
            }
            LocalDateTime retiredAt = params.getRetiredAt() == null
                    ? LocalDateTime.now(ZoneOffset.UTC) : params.getRetiredAt();
            if (device.getCommissionedAt() != null && retiredAt.isBefore(device.getCommissionedAt())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "退役时间不能早于投运时间");
            }
            AssetDeviceSite placement = currentPlacement(deviceId, retiredAt);
            if (placement != null) {
                int closed = assetDeviceSiteMapper.update(null, new LambdaUpdateWrapper<AssetDeviceSite>()
                        .eq(AssetDeviceSite::getPlacementId, placement.getPlacementId())
                        .set(AssetDeviceSite::getValidTo, retiredAt));
                if (closed != 1) throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            }
            updateDeviceStatus(deviceId, StatusConstants.RETIRED, retiredAt);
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
        updateDeviceStatusWithAudit(deviceId, StatusConstants.DISABLED, "DEVICE_DISABLE");
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateDevice(Long deviceId, DeviceDTO.DeviceUpdateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DEVICE_UPDATE")
                .object(deviceObject(deviceId));
        try {
            AssetDevice device = requireDevice(deviceId, true);
            if (StatusConstants.RETIRED.equals(device.getLifecycleStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "已退役设备不能修改");
            }
            AssetDevice changes = new AssetDevice();
            boolean hasChange = false;
            boolean fieldsChanged = false;
            if (params.getName() != null) {
                String name = requiredText(params.getName(), 128, "设备名称");
                if (!Objects.equals(device.getName(), name)) {
                    changes.setName(name);
                    fieldsChanged = true;
                }
                hasChange = true;
            }
            if (params.getDeviceModelId() != null) {
                AssetModel model = requireActiveModel(params.getDeviceModelId());
                if (!Objects.equals(device.getDeviceModelId(), model.getDeviceModelId())) {
                    changes.setDeviceModelId(model.getDeviceModelId());
                    fieldsChanged = true;
                }
                hasChange = true;
            }
            if (params.getParameters() != null) {
                Map<String, Object> parameters = new LinkedHashMap<>(params.getParameters());
                if (!Objects.equals(asMap(device.getParameters()), parameters)) {
                    changes.setParameters(parameters);
                    fieldsChanged = true;
                }
                hasChange = true;
            }
            if (params.getLifecycleStatus() != null) {
                validateDeviceStatus(params.getLifecycleStatus());
                if (StatusConstants.RETIRED.equals(params.getLifecycleStatus())) {
                    throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请使用设备退役接口");
                }
                if (!params.getLifecycleStatus().equals(device.getLifecycleStatus())) {
                    int updated = jdbcTemplate.update("UPDATE asset_device SET " + statusColumn.get() + " = ? WHERE device_id = ?",
                            params.getLifecycleStatus(), deviceId);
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
            AssetDevice updated = requireDevice(deviceId, false);
            auditBuilder.after(deviceSummary(updated));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    @Override
    public DeviceVO.DeviceDetailVO getDeviceById(Long deviceId) {
        AssetDevice device = requireDevice(deviceId, false);
        DeviceVO.DeviceDetailVO detail = BeanConvertor.convert(device, DeviceVO.DeviceDetailVO::new);
        detail.setParameters(asMap(device.getParameters()));
        fillDeviceModels(List.of(detail));
        fillStationRelations(List.of(detail), LocalDateTime.now(ZoneOffset.UTC));
        return detail;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public DeviceVO createDevice(DeviceDTO.DeviceCreateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DEVICE_CREATE");
        try {
            AssetModel model = requireActiveModel(params.getDeviceModelId());
            String name = requiredText(params.getName(), 128, "设备名称");
            if (params.getParameters() == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供设备参数");
            }
            AssetStation station = params.getStationId() == null ? null : requireActiveStation(params.getStationId());
            String code = normalizeDeviceCode(params.getDeviceCode());
            AssetDevice device = new AssetDevice();
            device.setDeviceCode(code);
            device.setDeviceModelId(model.getDeviceModelId());
            device.setName(name);
            device.setParameters(new LinkedHashMap<>(params.getParameters()));
            device.setLifecycleStatus(StatusConstants.PENDING);
            try {
                insertDevice(device);
            } catch (DuplicateKeyException e) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备编码已存在");
            }
            if (station != null) {
                AssetDeviceSite placement = new AssetDeviceSite();
                placement.setDeviceId(device.getDeviceId());
                placement.setStationId(station.getStationId());
                placement.setValidFrom(LocalDateTime.now(ZoneOffset.UTC));
                if (assetDeviceSiteMapper.insert(placement) != 1) {
                    throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
            }
            auditBuilder.object(deviceObject(device.getDeviceId())).after(deviceSummary(device));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
            DeviceVO vo = BeanConvertor.convert(device, DeviceVO::new);
            vo.setStationId(station == null ? null : station.getStationId());
            vo.setStationName(station == null ? null : station.getName());
            copyModel(model, vo);
            return vo;
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        } catch (JacksonException e) {
            throw auditUtil.auditFailure(auditBuilder,
                    new ServiceException(ResultEnum.VALIDATE_FAILED, "设备参数无法序列化"));
        }
    }

    @Override
    public PageResult<DeviceVO> getDevices(PageDTO pageDTO, DeviceDTO.DeviceQueryDTO params) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String status = statusColumn.get();
        String keyword = params.getKeyword() == null ? null : params.getKeyword().strip();
        QueryWrapper<AssetDevice> wrapper = new QueryWrapper<AssetDevice>()
                .select("device_id", "device_code", "device_model_id", "name", "parameters",
                        status + " AS lifecycle_status", "commissioned_at", "retired_at")
                .eq(StringUtils.hasText(params.getLifecycleStatus()), status, params.getLifecycleStatus())
                .and(StringUtils.hasText(keyword), w -> w.like("name", keyword).or().like("device_code", keyword))
                .apply(params.getStationId() != null,
                        "device_id IN (SELECT device_id FROM asset_device_site WHERE station_id = {0} "
                                + "AND valid_from <= {1} AND (valid_to IS NULL OR valid_to > {1}))",
                        params.getStationId(), now)
                .apply(params.getRegionId() != null,
                        "device_id IN (SELECT ds.device_id FROM asset_device_site ds "
                                + "JOIN asset_station s ON s.station_id = ds.station_id WHERE s.region_id = {0} "
                                + "AND ds.valid_from <= {1} AND (ds.valid_to IS NULL OR ds.valid_to > {1}))",
                        params.getRegionId(), now)
                .apply(StringUtils.hasText(params.getDeviceType()),
                        "device_model_id IN (SELECT device_model_id FROM asset_model WHERE device_type = {0})",
                        params.getDeviceType())
                .orderByDesc("device_id");
        Page<AssetDevice> devices = baseMapper.selectPage(buildPage(pageDTO), wrapper);
        PageResult<DeviceVO> result = PageConvertor.convert(devices, DeviceVO::new);
        fillDeviceModels(result.getList());
        fillStationRelations(result.getList(), now);
        return result;
    }

    private void updateDeviceStatusWithAudit(Long deviceId, String nextStatus, String action) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, action)
                .object(deviceObject(deviceId));
        try {
            AssetDevice device = requireDevice(deviceId, true);
            if (StatusConstants.RETIRED.equals(device.getLifecycleStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "已退役设备不能修改状态");
            }
            if (!nextStatus.equals(device.getLifecycleStatus())) {
                jdbcTemplate.update("UPDATE asset_device SET " + statusColumn.get() + " = ? WHERE device_id = ?",
                        nextStatus, deviceId);
            }
            auditBuilder.before(Map.of(AuditSummaryField.STATUS, device.getLifecycleStatus()))
                    .after(Map.of(AuditSummaryField.STATUS, nextStatus));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    private void updateDeviceStatus(Long deviceId, String nextStatus, LocalDateTime retiredAt) {
        int updated = jdbcTemplate.update("UPDATE asset_device SET " + statusColumn.get()
                        + " = ?, retired_at = ? WHERE device_id = ?",
                nextStatus, retiredAt, deviceId);
        if (updated != 1) throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
    }

    private void insertDevice(AssetDevice device) {
        String parameters;
        try {
            parameters = jsonMapper.writeValueAsString(device.getParameters());
        } catch (JacksonException e) {
            throw e;
        }
        var holder = new org.springframework.jdbc.support.GeneratedKeyHolder();
        int inserted = jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("INSERT INTO asset_device "
                    + "(device_code, device_model_id, name, parameters, " + statusColumn.get()
                    + ", commissioned_at, retired_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, device.getDeviceCode());
            statement.setLong(2, device.getDeviceModelId());
            statement.setString(3, device.getName());
            statement.setString(4, parameters);
            statement.setString(5, device.getLifecycleStatus());
            statement.setObject(6, device.getCommissionedAt());
            statement.setObject(7, device.getRetiredAt());
            return statement;
        }, holder);
        if (inserted != 1 || holder.getKey() == null) {
            throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
        }
        device.setDeviceId(holder.getKey().longValue());
    }

    private AssetDevice requireDevice(Long deviceId, boolean lock) {
        String column = statusColumn.get();
        QueryWrapper<AssetDevice> query = new QueryWrapper<AssetDevice>()
                .select("device_id", "device_code", "device_model_id", "name", "parameters",
                        column + " AS lifecycle_status", "commissioned_at", "retired_at")
                .eq("device_id", deviceId)
                .last(lock, "FOR UPDATE");
        AssetDevice device = baseMapper.selectOne(query);
        if (device == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
        return device;
    }

    private AssetModel requireActiveModel(Long modelId) {
        if (modelId == null) throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请选择设备型号");
        AssetModel model = assetModelMapper.selectById(modelId);
        if (model == null || !StatusConstants.ACTIVE.equals(model.getStatus())) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备型号不存在或已停用");
        }
        return model;
    }

    private AssetStation requireActiveStation(Long stationId) {
        AssetStation station = assetStationMapper.selectById(stationId);
        if (station == null || !StatusConstants.ACTIVE.equals(station.getStatus())) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在或已停用");
        }
        return station;
    }

    private AssetDeviceSite currentPlacement(Long deviceId, LocalDateTime at) {
        return assetDeviceSiteMapper.selectOne(new LambdaQueryWrapper<AssetDeviceSite>()
                .eq(AssetDeviceSite::getDeviceId, deviceId)
                .le(AssetDeviceSite::getValidFrom, at)
                .and(w -> w.isNull(AssetDeviceSite::getValidTo).or().gt(AssetDeviceSite::getValidTo, at))
                .orderByDesc(AssetDeviceSite::getValidFrom)
                .last("LIMIT 1"));
    }

    private void fillDeviceModels(List<? extends DeviceVO> devices) {
        if (devices.isEmpty()) return;
        List<Long> modelIds = devices.stream().map(DeviceVO::getDeviceModelId).filter(Objects::nonNull).distinct().toList();
        if (modelIds.isEmpty()) return;
        Map<Long, AssetModel> models = assetModelMapper.selectList(new LambdaQueryWrapper<AssetModel>()
                        .select(AssetModel::getDeviceModelId, AssetModel::getDeviceType,
                                AssetModel::getManufacturer, AssetModel::getModelCode)
                        .in(AssetModel::getDeviceModelId, modelIds))
                .stream().collect(Collectors.toMap(AssetModel::getDeviceModelId, Function.identity()));
        for (DeviceVO vo : devices) {
            AssetModel model = models.get(vo.getDeviceModelId());
            if (model != null) copyModel(model, vo);
        }
    }

    private void fillStationRelations(List<? extends DeviceVO> devices, LocalDateTime at) {
        if (devices.isEmpty()) return;
        List<Long> deviceIds = devices.stream().map(DeviceVO::getDeviceId).distinct().toList();
        List<AssetDeviceSite> placements = assetDeviceSiteMapper.selectList(new LambdaQueryWrapper<AssetDeviceSite>()
                .in(AssetDeviceSite::getDeviceId, deviceIds)
                .le(AssetDeviceSite::getValidFrom, at)
                .and(w -> w.isNull(AssetDeviceSite::getValidTo).or().gt(AssetDeviceSite::getValidTo, at))
                .orderByDesc(AssetDeviceSite::getValidFrom));
        Map<Long, AssetDeviceSite> current = new HashMap<>();
        placements.forEach(p -> current.putIfAbsent(p.getDeviceId(), p));
        List<Long> stationIds = current.values().stream().map(AssetDeviceSite::getStationId).distinct().toList();
        Map<Long, AssetStation> stations = stationIds.isEmpty() ? Map.of()
                : assetStationMapper.selectBatchIds(stationIds).stream()
                .collect(Collectors.toMap(AssetStation::getStationId, Function.identity()));
        List<Long> regionIds = stations.values().stream().map(AssetStation::getRegionId).distinct().toList();
        Map<Long, AssetRegion> regions = regionIds.isEmpty() ? Map.of()
                : assetRegionMapper.selectBatchIds(regionIds).stream()
                .collect(Collectors.toMap(AssetRegion::getRegionId, Function.identity()));
        List<Long> companyIds = regions.values().stream().map(AssetRegion::getCompanyId).distinct().toList();
        Map<Long, String> companies = companyIds.isEmpty() ? Map.of()
                : assetCompanyMapper.selectBatchIds(companyIds).stream()
                .collect(Collectors.toMap(com.hcc.qingfengpu.assetservice.domain.entity.AssetCompany::getCompanyId,
                        com.hcc.qingfengpu.assetservice.domain.entity.AssetCompany::getName));
        for (DeviceVO vo : devices) {
            AssetDeviceSite placement = current.get(vo.getDeviceId());
            if (placement == null) continue;
            AssetStation station = stations.get(placement.getStationId());
            if (station == null) continue;
            vo.setStationId(station.getStationId());
            vo.setStationName(station.getName());
            if (vo instanceof DeviceVO.DeviceDetailVO detail) {
                detail.setRegionId(station.getRegionId());
                AssetRegion region = regions.get(station.getRegionId());
                if (region != null) {
                    detail.setRegionName(region.getName());
                    detail.setCompanyId(region.getCompanyId());
                    detail.setCompanyName(companies.get(region.getCompanyId()));
                }
            }
        }
    }

    private List<DutyVO.ResponsibleVO> getDeviceResponsibles(Long deviceId) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        return assetDutyMapper.selectList(new LambdaQueryWrapper<AssetDuty>()
                        .eq(AssetDuty::getDeviceId, deviceId)
                        .orderByDesc(AssetDuty::getValidFrom, AssetDuty::getAssignmentId))
                .stream().map(duty -> {
                    DutyVO.ResponsibleVO vo = BeanConvertor.convert(duty, DutyVO.ResponsibleVO::new);
                    vo.setTargetType("DEVICE");
                    vo.setTargetId(deviceId);
                    vo.setTargetName(null);
                    vo.setEffective(!duty.getValidFrom().isAfter(now)
                            && (duty.getValidTo() == null || duty.getValidTo().isAfter(now)));
                    if (duty.getAccountId().equals(UserContext.getAccountId())) {
                        vo.setDisplayName(UserContext.getDisplayName());
                    }
                    return vo;
                }).toList();
    }

    private void copyModel(AssetModel model, DeviceVO vo) {
        vo.setDeviceType(model.getDeviceType());
        vo.setManufacturer(model.getManufacturer());
        vo.setModelCode(model.getModelCode());
    }

    private Map<String, Object> asMap(Object value) {
        if (!(value instanceof Map<?, ?> values)) return Map.of();
        Map<String, Object> map = new LinkedHashMap<>();
        values.forEach((key, item) -> map.put(String.valueOf(key), item));
        return map;
    }

    private String normalizeDeviceCode(String code) {
        String value = StringUtils.hasText(code) ? code.strip() : CodeGenerator.generate(CodePrefix.DEVICE);
        if (value.length() > 64 || !value.matches("[ -~]+")) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备编码应为1至64个可打印的 ASCII 字符");
        }
        return value;
    }

    private String requiredText(String text, int limit, String field) {
        String value = text == null ? "" : text.strip();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > limit) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, field + "应为1至" + limit + "个字符");
        }
        return value;
    }

    private void validateDeviceStatus(String status) {
        if (!StatusConstants.PENDING.equals(status) && !StatusConstants.ACTIVE.equals(status)
                && !StatusConstants.DISABLED.equals(status) && !StatusConstants.RETIRED.equals(status)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备状态无效");
        }
    }

    private Map<String, Object> deviceSummary(AssetDevice device) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("deviceCode", device.getDeviceCode());
        values.put("deviceModelId", device.getDeviceModelId());
        values.put("name", device.getName());
        values.put(AuditSummaryField.STATUS, device.getLifecycleStatus());
        values.put("commissionedAt", device.getCommissionedAt());
        values.put("retiredAt", device.getRetiredAt());
        return values;
    }

    private com.hcc.qingfengpu.auditclient.dto.AuditObjectMessage deviceObject(Long deviceId) {
        return AuditObjectBuilder.create(ASSET_SERVICE, "DEVICE", deviceId.toString());
    }

    private String resolveStatusColumn() {
        return jdbcTemplate.query("SELECT * FROM asset_device WHERE 1 = 0", rs -> {
            var metadata = rs.getMetaData();
            for (int i = 1; i <= metadata.getColumnCount(); i++) {
                if ("lifecycle_status".equalsIgnoreCase(metadata.getColumnName(i))) return "lifecycle_status";
            }
            return "status";
        });
    }

    private <T> Page<T> buildPage(PageDTO pageDTO) {
        int page = pageDTO.getPage() == null || pageDTO.getPage() < 1 ? 1 : pageDTO.getPage();
        int size = pageDTO.getSize() == null || pageDTO.getSize() < 1 ? 10 : pageDTO.getSize();
        return new Page<>(page, size);
    }
}
