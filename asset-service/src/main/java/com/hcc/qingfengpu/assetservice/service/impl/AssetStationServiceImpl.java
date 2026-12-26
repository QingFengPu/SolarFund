package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.hcc.qingfengpu.assetservice.domain.dto.StationDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetCompany;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetModel;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetRegion;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetStation;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceVO;
import com.hcc.qingfengpu.assetservice.domain.vo.StationVO;
import com.hcc.qingfengpu.assetservice.mapper.AssetCompanyMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetModelMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetRegionMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetStationMapper;
import com.hcc.qingfengpu.assetservice.service.AssetStationService;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.auditclient.utils.AuditEventBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditObjectBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditUtil;
import com.hcc.qingfengpu.common.constant.CodePrefix;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.constant.StatusConstants;
import com.hcc.qingfengpu.common.constant.audit.AuditAction;
import com.hcc.qingfengpu.common.constant.audit.AuditObjectType;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.hcc.qingfengpu.common.constant.audit.AuditDomain.ASSET_SERVICE;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetStationServiceImpl extends ServiceImpl<AssetStationMapper, AssetStation>
        implements AssetStationService {

    private final AssetRegionMapper assetRegionMapper;
    private final AssetCompanyMapper assetCompanyMapper;
    private final AssetModelMapper assetModelMapper;
    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;
    private final AssetStationMapper assetStationMapper;

    @Override
    public PageResult<StationVO> getStations(PageDTO pageDTO, StationDTO.StationQueryDTO params ,Long regionId) {
        String keyword = params.getKeyword() == null ? null : params.getKeyword().strip();
        String status = params.getStatus();
        LambdaQueryWrapper<AssetStation> wrapper = new LambdaQueryWrapper<AssetStation>()
                .eq(regionId != null, AssetStation::getRegionId, regionId)
                .eq(StringUtils.hasText(status), AssetStation::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w.like(AssetStation::getName, keyword)
                        .or().like(AssetStation::getStationCode, keyword))
                .orderByDesc(AssetStation::getStationId);

        Page<AssetStation> stations = this.page(ToolsUtil.buildPage(pageDTO), wrapper);
        PageResult<StationVO> result = PageConvertor.convert(stations, StationVO::new);
        fillStationNames(result.getList());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void createStation(StationDTO.StationSetDTO params, Long regionId) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.STATION_CREATE);
        AssetRegion assetRegion = assetRegionMapper.selectById(regionId);
        if (assetRegion == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED,"未找到合法地区"));
        }
            AssetStation station = BeanConvertor.convert(params, AssetStation::new);
            station.setRegionId(regionId);
            station.setStationCode(ToolsUtil.generateCode(CodePrefix.STATION_PREFIX));
            station.setStatus(StatusConstants.ACTIVE);
            station.setCommissionedAt(LocalDateTime.now());

            String name = station.getName();
            String location = station.getLocation();
            BigDecimal capacity = station.getInstalledCapacityKw();
            BigDecimal latitude = station.getLatitude();
            BigDecimal longitude = station.getLongitude();
            if (name == null || name.isBlank()) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED,"需要命名"));
            }
            if (location == null || location.isBlank()) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED,"地理未知不能为空"));
            }
            if (capacity == null) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED,"装载量不能为空"));
            }
            if (latitude == null || longitude == null) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED,"经纬度不能为空"));
            }

            if (!this.save(station)) {
                throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
            }

            auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, AuditObjectType.OBJECT_STATION,
                            station.getStationId().toString()))
                    .after(summary(station));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

    @Override
    public StationVO.StationDetailVO getStationById(Long stationId) {
        AssetStation station = this.lambdaQuery().eq(AssetStation::getStationId, stationId).one();
        if (station == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在");
        }
        StationVO.StationDetailVO detail = BeanConvertor.convert(station, StationVO.StationDetailVO::new);
        fillStationNames(List.of(detail));
        return detail;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateStation(Long stationId, StationDTO.StationSetDTO params) {
        changeStation(stationId, AuditAction.STATION_UPDATE, BeanConvertor.convert(params, AssetStation::new));
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void disableStation(Long stationId) {
        AssetStation changes = new AssetStation();
        changes.setStatus(StatusConstants.DISABLED);
        changeStation(stationId, AuditAction.STATION_DISABLE, changes);
    }

    @Override
    public PageResult<DeviceVO> getStationDevices(Long stationId, PageDTO pageDTO, DeviceDTO.StationDeviceQueryDTO params) {
        AssetStation station = this.lambdaQuery().eq(AssetStation::getStationId, stationId).one();
        if (station == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在");
        }
        Page<AssetDevice> devices = assetStationMapper.selectStationDevices(
                ToolsUtil.buildPage(pageDTO),
                stationId,
                LocalDateTime.now(ZoneOffset.UTC),
                params.getStatus(),
                params.getDeviceType()
        );
        PageResult<DeviceVO> result = PageConvertor.convert(devices, DeviceVO::new);
        if (devices.getRecords().isEmpty()) {
            return result;
        }
        List<Long> modelIds = devices.getRecords().stream()
                .map(AssetDevice::getDeviceModelId)
                .distinct()
                .toList();
        Map<Long, AssetModel> models = assetModelMapper.selectList(
                        new LambdaQueryWrapper<AssetModel>()
                                .in(AssetModel::getDeviceModelId, modelIds))
                .stream()
                .collect(Collectors.toMap(AssetModel::getDeviceModelId, Function.identity()));
        for (DeviceVO vo : result.getList()) {
            AssetModel model = models.get(vo.getDeviceModelId());
            if (model != null) {
                vo.setDeviceType(model.getDeviceType());
                vo.setManufacturer(model.getManufacturer());
                vo.setModelCode(model.getModelCode());
            }
        }
        return result;
    }


//  更具id查询并填充StationName
    private void fillStationNames(List<? extends StationVO> stations) {
        if (stations.isEmpty()) {
            return;
        }
        List<Long> regionIds = stations.stream().map(StationVO::getRegionId).distinct().toList();
        Map<Long, AssetRegion> regions = assetRegionMapper.selectByIds(regionIds).stream()
                .collect(Collectors.toMap(AssetRegion::getRegionId, Function.identity()));
        List<Long> companyIds = regions.values().stream().map(AssetRegion::getCompanyId).distinct().toList();
        if (companyIds.isEmpty()) {
            return;
        }
        Map<Long, String> companies = assetCompanyMapper.selectByIds(companyIds).stream()
                .collect(Collectors.toMap(AssetCompany::getCompanyId, AssetCompany::getName));
        for (StationVO vo : stations) {
            AssetRegion region = regions.get(vo.getRegionId());
            if (region == null) {
                continue;
            }
            vo.setRegionName(region.getName());
            vo.setCompanyName(companies.get(region.getCompanyId()));
            if (vo instanceof StationVO.StationDetailVO detail) {
                detail.setRegionCode(region.getRegionCode());
                detail.setCompanyId(region.getCompanyId());
            }
        }
    }
//  改变操作
    private void changeStation(Long stationId, String action, AssetStation changes) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, action)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, AuditObjectType.OBJECT_STATION, stationId.toString()));
        try {
            Map<String, Object> after = summary(changes);
            after.values().removeIf(Objects::isNull);
            if (after.isEmpty()) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供要修改的电站信息");
            }
            // 锁定原记录，审计只记录本次提交的字段。
            AssetStation station = this.lambdaQuery().eq(AssetStation::getStationId, stationId).one();
            if (station == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在");
            }
            Map<String, Object> before = summary(station);
            before.keySet().retainAll(after.keySet());
            auditBuilder.before(before);
            changes.setStationId(stationId);
            if (!before.equals(after) && !this.updateById(changes)) {
                throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            }
            auditBuilder.after(after);
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }
// 涉及字段
    private Map<String, Object> summary(AssetStation station) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("regionId", station.getRegionId());
        values.put("stationCode", station.getStationCode());
        values.put("name", station.getName());
        values.put("location", station.getLocation());
        values.put("latitude", station.getLatitude());
        values.put("longitude", station.getLongitude());
        values.put("installedCapacityKw", station.getInstalledCapacityKw());
        values.put("commissionedAt", station.getCommissionedAt());
        values.put(AuditSummaryField.STATUS, station.getStatus());
        return values;
    }
}

