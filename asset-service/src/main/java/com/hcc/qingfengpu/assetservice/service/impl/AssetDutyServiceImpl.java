package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.assetservice.domain.dto.DutyDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDevice;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetDuty;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetRegion;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetStation;
import com.hcc.qingfengpu.assetservice.domain.vo.DutyVO;
import com.hcc.qingfengpu.assetservice.mapper.AssetDeviceMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetDutyMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetRegionMapper;
import com.hcc.qingfengpu.assetservice.mapper.AssetStationMapper;
import com.hcc.qingfengpu.assetservice.service.AssetDutyService;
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
import com.hcc.qingfengpu.common.utils.UserContext;
import lombok.Getter;
import lombok.Setter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.function.SingletonSupplier;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetDutyServiceImpl extends ServiceImpl<AssetDutyMapper, AssetDuty>
        implements AssetDutyService {

    private static final String ASSET_SERVICE = "ASSET_SERVICE";
    private static final Set<String> TARGET_TYPES = Set.of("REGION", "STATION", "DEVICE");

    private final AssetRegionMapper assetRegionMapper;
    private final AssetStationMapper assetStationMapper;
    private final AssetDeviceMapper assetDeviceMapper;
    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;
    private final JdbcTemplate jdbcTemplate;
    private final Supplier<String> deviceStatusColumn = SingletonSupplier.of(this::resolveDeviceStatusColumn);

    @Override
    public PageResult<DutyVO> getDuties(PageDTO pageDTO, DutyDTO.DutyQueryDTO params) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String targetType = normalizeTargetType(params.getTargetType());
        LambdaQueryWrapper<AssetDuty> wrapper = new LambdaQueryWrapper<AssetDuty>()
                .eq(params.getAccountId() != null, AssetDuty::getAccountId, params.getAccountId())
                .eq(StringUtils.hasText(params.getDuty()), AssetDuty::getDuty, params.getDuty().strip())
                .eq("REGION".equals(targetType), AssetDuty::getRegionId, params.getTargetId())
                .eq("STATION".equals(targetType), AssetDuty::getStationId, params.getTargetId())
                .eq("DEVICE".equals(targetType), AssetDuty::getDeviceId, params.getTargetId())
                .le(Boolean.TRUE.equals(params.getEffectiveOnly()), AssetDuty::getValidFrom, now)
                .and(Boolean.TRUE.equals(params.getEffectiveOnly()), w -> w.isNull(AssetDuty::getValidTo)
                        .or().gt(AssetDuty::getValidTo, now))
                .orderByDesc(AssetDuty::getValidFrom, AssetDuty::getAssignmentId);
        Page<AssetDuty> duties = this.page(buildPage(pageDTO), wrapper);
        List<DutyRecordVO> records = new ArrayList<>(duties.getRecords().size());
        for (AssetDuty duty : duties.getRecords()) {
            records.add(toDutyRecord(duty, now));
        }
        fillTargetNames(records);
        return PageResult.build((int) duties.getCurrent(), (int) duties.getSize(),
                duties.getTotal(), (int) duties.getPages(), new ArrayList<>(records));
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public DutyVO assignDuty(DutyDTO.DutyAssignDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DUTY_ASSIGN");
        try {
            if (params.getAccountId() == null || params.getAccountId() <= 0) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "负责人账号无效");
            }
            String targetType = normalizeTargetType(params.getTargetType());
            if (targetType == null || params.getTargetId() == null || params.getTargetId() <= 0) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "指派对象无效");
            }
            String dutyCode = requiredText(params.getDuty(), 32, "职责代码").toUpperCase();
            LocalDateTime validFrom = params.getValidFrom() == null
                    ? LocalDateTime.now(ZoneOffset.UTC) : params.getValidFrom();
            AssetDuty duty = new AssetDuty();
            duty.setAccountId(params.getAccountId());
            duty.setDuty(dutyCode);
            duty.setValidFrom(validFrom);
            switch (targetType) {
                case "REGION" -> {
                    AssetRegion region = assetRegionMapper.selectById(params.getTargetId());
                    if (region == null || !StatusConstants.ACTIVE.equals(region.getStatus())) {
                        throw new ServiceException(ResultEnum.VALIDATE_FAILED, "地区不存在或已停用");
                    }
                    duty.setRegionId(region.getRegionId());
                }
                case "STATION" -> {
                    AssetStation station = assetStationMapper.selectById(params.getTargetId());
                    if (station == null || !StatusConstants.ACTIVE.equals(station.getStatus())) {
                        throw new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在或已停用");
                    }
                    duty.setStationId(station.getStationId());
                }
                case "DEVICE" -> {
                    AssetDevice device = assetDeviceMapper.selectById(params.getTargetId());
                    if (device == null) {
                        throw new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在");
                    }
                    String status = jdbcTemplate.queryForObject("SELECT " + deviceStatusColumn.get()
                            + " FROM asset_device WHERE device_id = ?", String.class, device.getDeviceId());
                    if (!StatusConstants.PENDING.equals(status) && !StatusConstants.ACTIVE.equals(status)) {
                        throw new ServiceException(ResultEnum.VALIDATE_FAILED, "已停用或退役设备不能指派负责人");
                    }
                    duty.setDeviceId(device.getDeviceId());
                }
                default -> throw new ServiceException(ResultEnum.VALIDATE_FAILED, "负责人对象类型无效");
            }
            long overlapping = this.lambdaQuery()
                    .eq(AssetDuty::getAccountId, duty.getAccountId())
                    .eq(AssetDuty::getDuty, duty.getDuty())
                    .eq(duty.getRegionId() != null, AssetDuty::getRegionId, duty.getRegionId())
                    .eq(duty.getStationId() != null, AssetDuty::getStationId, duty.getStationId())
                    .eq(duty.getDeviceId() != null, AssetDuty::getDeviceId, duty.getDeviceId())
                    .and(w -> w.isNull(AssetDuty::getValidTo).or().gt(AssetDuty::getValidTo, validFrom))
                    .count();
            if (overlapping > 0) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "该负责人已有重叠的职责任期");
            }
            if (!this.save(duty)) {
                throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
            }
            String type = targetType(duty);
            Long id = targetId(duty);
            auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, "DUTY", duty.getAssignmentId().toString()))
                    .after(Map.of("accountId", duty.getAccountId(), "targetType", type, "targetId", id,
                            "duty", duty.getDuty(), AuditSummaryField.VALID_FROM, duty.getValidFrom()));
            auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
            DutyRecordVO vo = toDutyRecord(duty, LocalDateTime.now(ZoneOffset.UTC));
            fillTargetNames(List.of(vo));
            return vo;
        } catch (ServiceException e) {
            throw auditUtil.auditFailure(auditBuilder, e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void endDuty(Long assignmentId, DutyDTO.DutyEndDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, "DUTY_END")
                .object(AuditObjectBuilder.create(ASSET_SERVICE, "DUTY", assignmentId.toString()));
        try {
            AssetDuty duty = getById(assignmentId);
            if (duty == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "负责人指派不存在");
            }
            LocalDateTime validTo = params.getValidTo() == null
                    ? LocalDateTime.now(ZoneOffset.UTC) : params.getValidTo();
            if (!validTo.isAfter(duty.getValidFrom())) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "任期结束时间必须晚于开始时间");
            }
            LocalDateTime actualValidTo = duty.getValidTo() != null && duty.getValidTo().isBefore(validTo)
                    ? duty.getValidTo() : validTo;
            if (!java.util.Objects.equals(duty.getValidTo(), actualValidTo)) {
                boolean updated = this.lambdaUpdate().eq(AssetDuty::getAssignmentId, assignmentId)
                        .set(AssetDuty::getValidTo, actualValidTo).update();
                if (!updated) {
                    throw new ServiceException(ResultEnum.WRITE_DATABASE_ERROR);
                }
            }
            Map<String, Object> before = new java.util.LinkedHashMap<>();
            before.put(AuditSummaryField.VALID_FROM, duty.getValidFrom());
            before.put(AuditSummaryField.VALID_TO, duty.getValidTo());
            auditBuilder.before(before)
                    .after(Map.of(AuditSummaryField.VALID_FROM, duty.getValidFrom(), AuditSummaryField.VALID_TO, actualValidTo));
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

    private String normalizeTargetType(String value) {
        if (!StringUtils.hasText(value)) return null;
        String type = value.strip().toUpperCase();
        if (!TARGET_TYPES.contains(type)) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "对象类型仅支持 REGION、STATION、DEVICE");
        }
        return type;
    }

    private String targetType(AssetDuty duty) {
        if (duty.getRegionId() != null) return "REGION";
        if (duty.getStationId() != null) return "STATION";
        return "DEVICE";
    }

    private Long targetId(AssetDuty duty) {
        if (duty.getRegionId() != null) return duty.getRegionId();
        if (duty.getStationId() != null) return duty.getStationId();
        return duty.getDeviceId();
    }

    private boolean isEffective(AssetDuty duty, LocalDateTime now) {
        return !duty.getValidFrom().isAfter(now) && (duty.getValidTo() == null || duty.getValidTo().isAfter(now));
    }

    private String requiredText(String value, int maxLength, String field) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isEmpty() || normalized.codePointCount(0, normalized.length()) > maxLength) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, field + "应为1至" + maxLength + "个字符");
        }
        return normalized;
    }

    private DutyRecordVO toDutyRecord(AssetDuty duty, LocalDateTime now) {
        DutyRecordVO vo = new DutyRecordVO();
        vo.setAssignmentId(duty.getAssignmentId());
        vo.setAccountId(duty.getAccountId());
        vo.setDuty(duty.getDuty());
        vo.setValidFrom(duty.getValidFrom());
        vo.setValidTo(duty.getValidTo());
        vo.setTargetType(targetType(duty));
        vo.setTargetId(targetId(duty));
        vo.setEffective(isEffective(duty, now));
        if (duty.getAccountId().equals(UserContext.getAccountId())) {
            vo.setDisplayName(UserContext.getDisplayName());
        }
        return vo;
    }

    private String resolveDeviceStatusColumn() {
        return jdbcTemplate.query("SELECT * FROM asset_device WHERE 1 = 0", rs -> {
            var metadata = rs.getMetaData();
            for (int i = 1; i <= metadata.getColumnCount(); i++) {
                if ("lifecycle_status".equalsIgnoreCase(metadata.getColumnName(i))) return "lifecycle_status";
            }
            return "status";
        });
    }

    private void fillTargetNames(List<? extends DutyRecordVO> duties) {
        List<Long> regionIds = duties.stream().filter(vo -> "REGION".equals(vo.getTargetType()))
                .map(DutyRecordVO::getTargetId).distinct().toList();
        List<Long> stationIds = duties.stream().filter(vo -> "STATION".equals(vo.getTargetType()))
                .map(DutyRecordVO::getTargetId).distinct().toList();
        List<Long> deviceIds = duties.stream().filter(vo -> "DEVICE".equals(vo.getTargetType()))
                .map(DutyRecordVO::getTargetId).distinct().toList();
        Map<Long, String> names = new java.util.HashMap<>();
        if (!regionIds.isEmpty()) {
            assetRegionMapper.selectBatchIds(regionIds).forEach(region -> names.put(region.getRegionId(), region.getName()));
        }
        if (!stationIds.isEmpty()) {
            assetStationMapper.selectBatchIds(stationIds).forEach(station -> names.put(station.getStationId(), station.getName()));
        }
        if (!deviceIds.isEmpty()) {
            assetDeviceMapper.selectBatchIds(deviceIds).forEach(device -> names.put(device.getDeviceId(), device.getName()));
        }
        duties.forEach(vo -> vo.setTargetName(names.get(vo.getTargetId())));
    }
    @Getter
    @Setter
    private static class DutyRecordVO extends DutyVO {
        private Long assignmentId;
        private Long accountId;
        private String displayName;
        private String targetType;
        private Long targetId;
        private String targetName;
        private String duty;
        private LocalDateTime validFrom;
        private LocalDateTime validTo;
        private Boolean effective;
    }
}
