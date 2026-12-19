package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.assetservice.domain.dto.DeviceDTO;
import com.hcc.qingfengpu.assetservice.domain.dto.DutyDTO;
import com.hcc.qingfengpu.assetservice.domain.dto.StationDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetCompany;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDuty;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetModel;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetRegion;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetStation;
import com.hcc.qingfengpu.assetservice.domain.vo.DeviceVO;
import com.hcc.qingfengpu.assetservice.domain.vo.DutyVO;
import com.hcc.qingfengpu.assetservice.domain.vo.StationVO;
import com.hcc.qingfengpu.assetservice.mapper.AssetCompanyMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetDeviceMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetDutyMapper;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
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
public class AssetStationServiceImpl extends ServiceImpl<AssetStationMapper, AssetStation>
        implements AssetStationService {

    private static final String ASSET_SERVICE = "ASSET_SERVICE";

    private final AssetRegionMapper assetRegionMapper;
    private final AssetCompanyMapper assetCompanyMapper;
    private final AssetDeviceMapper assetDeviceMapper;
    private final AssetModelMapper assetModelMapper;
    private final AssetDutyMapper assetDutyMapper;
    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;
    private final JdbcTemplate jdbcTemplate;
    private final Supplier<String> deviceStatusColumn = SingletonSupplier.of(this::resolveDeviceStatusColumn);

    @Override
    public PageResult<StationVO> getStations(PageDTO pageDTO, StationDTO.StationQueryDTO params) {
        String keyword = params.getKeyword() == null ? null : params.getKeyword().strip();
        String status = params.getStatus();
        LambdaQueryWrapper<AssetStation> wrapper = new LambdaQueryWrapper<AssetStation>()
                .select(AssetStation::getStationId, AssetStation::getRegionId, AssetStation::getStationCode,
                        AssetStation::getName, AssetStation::getStatus)
                .eq(params.getRegionId() != null, AssetStation::getRegionId, params.getRegionId())
                .eq(StringUtils.hasText(status), AssetStation::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w.like(AssetStation::getName, keyword)
                        .or().like(AssetStation::getStationCode, keyword))
                .orderByDesc(AssetStation::getStationId);

        Page<AssetStation> stations = this.page(buildPage(pageDTO), wrapper);
        PageResult<StationVO> result = PageConvertor.convert(stations, StationVO::new);
        fillStationNames(result.getList());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public StationVO createStation(StationDTO.StationCreateDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "STATION_CREATE");
        try {
            AssetStation station = BeanConvertor.convert(params, AssetStation::new);
            station.setStationCode(stationCode(params.getStationCode()));
            station.setStatus(StatusConstants.ACTIVE);
            validateStation(station, true);
            if (station.getRegionId() == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请选择所属地区");
            }
            AssetRegion region = assetRegionMapper.selectById(station.getRegionId());
            if (region == null || !StatusConstants.ACTIVE.equals(region.getStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "所属地区不存在或已停用");
            }
            AssetCompany company = assetCompanyMapper.selectById(region.getCompanyId());
            if (company == null || !StatusConstants.ACTIVE.equals(company.getStatus())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "所属公司不存在或已停用");
            }
            try {
                if (!this.save(station)) {
                    throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
            } catch (DuplicateKeyException e) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站编码已存在");
            }

            auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, AuditObjectType.OBJECT_STATION,
                    station.getStationId().toString())).after(summary(station));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
            StationVO vo = BeanConvertor.convert(station, StationVO::new);
            vo.setRegionName(region.getName());
            vo.setCompanyName(company.getName());
            return vo;
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    @Override
    public StationVO.StationDetailVO getStationById(Long stationId) {
        StationVO.StationDetailVO detail = BeanConvertor.convert(requireStation(stationId, false),
                StationVO.StationDetailVO::new);
        fillStationNames(List.of(detail));
        return detail;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateStation(Long stationId, StationDTO.StationUpdateDTO params) {
        changeStation(stationId, "STATION_UPDATE", BeanConvertor.convert(params, AssetStation::new));
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void disableStation(Long stationId) {
        AssetStation changes = new AssetStation();
        changes.setStatus(StatusConstants.DISABLED);
        changeStation(stationId, "STATION_DISABLE", changes);
    }

    @Override
    public PageResult<DeviceVO> getStationDevices(Long stationId, PageDTO pageDTO, DeviceDTO.StationDeviceQueryDTO params) {
        requireStation(stationId, false);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String statusColumn = deviceStatusColumn.get();
        String status = params.getLifecycleStatus();
        String type = params.getDeviceType();
        // 在分页前按有效归属和型号筛选，同一设备的多段归属不会重复计数。
        QueryWrapper<AssetDevice> wrapper = new QueryWrapper<AssetDevice>()
                .select("device_id", "device_code", "device_model_id", "name", "parameters",
                        statusColumn + " AS lifecycle_status", "commissioned_at", "retired_at")
                .apply("device_id IN (SELECT device_id FROM asset_device_site WHERE station_id = {0} "
                        + "AND valid_from <= {1} AND (valid_to IS NULL OR valid_to > {1}))", stationId, now)
                .eq(StringUtils.hasText(status), statusColumn, status)
                .apply(StringUtils.hasText(type),
                        "device_model_id IN (SELECT device_model_id FROM asset_model WHERE device_type = {0})", type)
                .orderByDesc("device_id");
        Page<AssetDevice> devices = assetDeviceMapper.selectPage(buildPage(pageDTO), wrapper);
        PageResult<DeviceVO> result = PageConvertor.convert(devices, DeviceVO::new);
        if (devices.getRecords().isEmpty()) {
            return result;
        }

        List<Long> modelIds = devices.getRecords().stream().map(AssetDevice::getDeviceModelId).distinct().toList();
        Map<Long, AssetModel> models = assetModelMapper.selectList(new LambdaQueryWrapper<AssetModel>()
                        .select(AssetModel::getDeviceModelId, AssetModel::getDeviceType,
                                AssetModel::getManufacturer, AssetModel::getModelCode)
                        .in(AssetModel::getDeviceModelId, modelIds))
                .stream().collect(Collectors.toMap(AssetModel::getDeviceModelId, Function.identity()));
        for (int i = 0; i < result.getList().size(); i++) {
            DeviceVO vo = result.getList().get(i);
            AssetModel model = models.get(vo.getDeviceModelId());
            if (model != null) {
                vo.setDeviceType(model.getDeviceType());
                vo.setManufacturer(model.getManufacturer());
                vo.setModelCode(model.getModelCode());
            }

        }
        return result;
    }

    @Override
    public List<DutyVO.ResponsibleVO> getStationResponsibles(Long stationId, DutyDTO.ResponsibleQueryDTO params) {
        requireStation(stationId, false);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        boolean effectiveOnly = Boolean.TRUE.equals(params.getEffectiveOnly());
        LambdaQueryWrapper<AssetDuty> wrapper = new LambdaQueryWrapper<AssetDuty>()
                .eq(AssetDuty::getStationId, stationId)
                .eq(StringUtils.hasText(params.getDuty()), AssetDuty::getDuty, params.getDuty())
                .le(effectiveOnly, AssetDuty::getValidFrom, now)
                .and(effectiveOnly, w -> w.isNull(AssetDuty::getValidTo).or().gt(AssetDuty::getValidTo, now))
                .orderByDesc(AssetDuty::getValidFrom, AssetDuty::getAssignmentId);
        return assetDutyMapper.selectList(wrapper).stream().map(duty -> {
            DutyVO.ResponsibleVO vo = BeanConvertor.convert(duty, DutyVO.ResponsibleVO::new);
            vo.setEffective(!duty.getValidFrom().isAfter(now)
                    && (duty.getValidTo() == null || duty.getValidTo().isAfter(now)));
            if (duty.getAccountId().equals(UserContext.getAccountId())) {
                vo.setDisplayName(UserContext.getDisplayName());
            }
            return vo;
        }).toList();
    }

    private <T> Page<T> buildPage(PageDTO page) {
        int pageNum = page.getPage() == null || page.getPage() < 1 ? 1 : page.getPage();
        int pageSize = page.getSize() == null || page.getSize() < 1 ? 10 : page.getSize();
        return new Page<>(pageNum, pageSize);
    }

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

    private AssetStation requireStation(Long stationId, boolean forUpdate) {
        AssetStation station = this.lambdaQuery()
                .select(AssetStation::getStationId, AssetStation::getRegionId, AssetStation::getStationCode,
                        AssetStation::getName, AssetStation::getLocation, AssetStation::getLatitude,
                        AssetStation::getLongitude, AssetStation::getInstalledCapacityKw,
                        AssetStation::getCommissionedAt, AssetStation::getStatus)
                .eq(AssetStation::getStationId, stationId)
                .last(forUpdate, "FOR UPDATE")
                .one();
        if (station == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在");
        }
        return station;
    }

    private void changeStation(Long stationId, String action, AssetStation changes) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, action)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, AuditObjectType.OBJECT_STATION, stationId.toString()));
        try {
            validateStation(changes, false);
            Map<String, Object> after = summary(changes);
            after.values().removeIf(Objects::isNull);
            if (after.isEmpty()) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供要修改的电站信息");
            }
            // 锁定原记录，审计只记录本次提交的字段。
            Map<String, Object> before = summary(requireStation(stationId, true));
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

    private String stationCode(String code) {
        if (!StringUtils.hasText(code)) {
            return CodeGenerator.generate(CodePrefix.STATION);
        }
        String value = code.strip();
        if (!value.matches("[ -~]{1,40}")) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站编码应为1至40个可打印的 ASCII 字符");
        }
        return value;
    }

    private void validateStation(AssetStation station, boolean creating) {
        if (creating || station.getName() != null) {
            station.setName(requiredText(station.getName(), 128, "电站名称"));
        }
        if (creating || station.getLocation() != null) {
            station.setLocation(requiredText(station.getLocation(), 255, "电站位置"));
        }
        BigDecimal capacity = station.getInstalledCapacityKw();
        if (creating && capacity == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "请填写装机容量");
        }
        if (capacity != null && (capacity.signum() < 0 || capacity.compareTo(BigDecimal.TEN.pow(10)) >= 0
                || capacity.stripTrailingZeros().scale() > 6)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "装机容量应为非负数，最多10位整数、6位小数");
        }
        validateCoordinate(station.getLatitude(), 90, "纬度");
        validateCoordinate(station.getLongitude(), 180, "经度");
    }

    private String requiredText(String text, int limit, String field) {
        String value = text == null ? "" : text.strip();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > limit) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, field + "应为1至" + limit + "个字符");
        }
        return value;
    }

    private void validateCoordinate(BigDecimal value, int limit, String field) {
        if (value != null && (value.abs().compareTo(BigDecimal.valueOf(limit)) > 0
                || value.stripTrailingZeros().scale() > 7)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, field + "应在-" + limit + "至" + limit + "之间，最多7位小数");
        }
    }

    // 建表脚本使用 status，设备实体使用 lifecycle_status。首次查询时确认实际列名。
    private String resolveDeviceStatusColumn() {
        return jdbcTemplate.query("SELECT * FROM asset_device WHERE 1 = 0", rs -> {
            var metadata = rs.getMetaData();
            for (int i = 1; i <= metadata.getColumnCount(); i++) {
                if ("lifecycle_status".equalsIgnoreCase(metadata.getColumnName(i))) {
                    return "lifecycle_status";
                }
            }
            return "status";
        });
    }
}
