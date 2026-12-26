package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.api.client.UserClient;
import com.hcc.qingfengpu.api.dto.UserInfoDTO;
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
import com.hcc.qingfengpu.common.constant.AssetConstants;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.constant.StatusConstants;
import com.hcc.qingfengpu.common.constant.audit.AuditAction;
import com.hcc.qingfengpu.common.constant.audit.AuditObjectType;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.hcc.qingfengpu.common.constant.audit.AuditSummaryField;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.Result;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.common.utils.PageConvertor;
import com.hcc.qingfengpu.common.utils.ToolsUtil;
import com.hcc.qingfengpu.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.hcc.qingfengpu.common.constant.AssetConstants.*;
import static com.hcc.qingfengpu.common.constant.audit.AuditDomain.ASSET_SERVICE;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetDutyServiceImpl extends ServiceImpl<AssetDutyMapper, AssetDuty>
        implements AssetDutyService {

    private static final String OBJECT_DUTY = AuditObjectType.OBJECT_DUTY;

    private final AssetRegionMapper assetRegionMapper;
    private final AssetStationMapper assetStationMapper;
    private final AssetDeviceMapper assetDeviceMapper;
    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;
    private final UserClient userClient;

    @Override
    public PageResult<DutyVO> getDuties(PageDTO pageDTO, DutyDTO.DutyQueryDTO params) {
        LocalDateTime now = LocalDateTime.now();
        String targetType = null;
        if (params.getTargetType() != null) {
            String value = params.getTargetType();
            if (TARGET_TYPES.contains(value)) {
                targetType = value;
            } else {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "对象类型仅支持 REGION、STATION、DEVICE");
            }
        }
        String dutyStr = params.getDuty() == null ? null : params.getDuty();
        LambdaQueryWrapper<AssetDuty> wrapper = new LambdaQueryWrapper<AssetDuty>()
                .eq(params.getAccountId() != null, AssetDuty::getAccountId, params.getAccountId())
                .eq(StringUtils.hasText(dutyStr), AssetDuty::getDuty, dutyStr)
                .eq(TARGET_TYPE_REGION.equals(targetType), AssetDuty::getRegionId, params.getTargetId())
                .eq(TARGET_TYPE_STATION.equals(targetType), AssetDuty::getStationId, params.getTargetId())
                .eq(TARGET_TYPE_DEVICE.equals(targetType), AssetDuty::getDeviceId, params.getTargetId())
                .le(Boolean.TRUE.equals(params.getEffectiveOnly()), AssetDuty::getValidFrom, now)
                .and(Boolean.TRUE.equals(params.getEffectiveOnly()), w -> w.isNull(AssetDuty::getValidTo)
                        .or().gt(AssetDuty::getValidTo, now))
                .orderByDesc(AssetDuty::getValidFrom, AssetDuty::getAssignmentId);

        Page<AssetDuty> duties = this.page(ToolsUtil.buildPage(pageDTO), wrapper);

        List<DutyVO> records = duties.getRecords().stream().map(duty -> {
            LocalDateTime validFrom = duty.getValidFrom();
            LocalDateTime validTo = duty.getValidTo();
            boolean effective = !validFrom.isAfter(now) && (validTo == null || validTo.isAfter(now));

            DutyVO vo = BeanConvertor.convert(duty, DutyVO::new);
            vo.setTargetType(duty.getRegionId() != null ? TARGET_TYPE_REGION :
                    duty.getStationId() != null ? TARGET_TYPE_STATION : TARGET_TYPE_DEVICE);
            vo.setTargetId(duty.getRegionId() != null ? duty.getRegionId() :
                    duty.getStationId() != null ? duty.getStationId() : duty.getDeviceId());
            vo.setEffective(effective);
            UserInfoDTO userInfo = userClient.getUserInfo(duty.getAccountId()).getData();
            vo.setDisplayName(userInfo.getDisplayName());
            return vo;
        }).collect(Collectors.toList());
        List<Long> regionIds = records.stream().filter(vo -> TARGET_TYPE_REGION.equals(vo.getTargetType())).map(DutyVO::getTargetId).distinct().toList();
        List<Long> stationIds = records.stream().filter(vo -> TARGET_TYPE_STATION.equals(vo.getTargetType())).map(DutyVO::getTargetId).distinct().toList();
        List<Long> deviceIds = records.stream().filter(vo -> TARGET_TYPE_DEVICE.equals(vo.getTargetType())).map(DutyVO::getTargetId).distinct().toList();
        Map<Long, String> names = new HashMap<>();
        if (!regionIds.isEmpty()) {
            assetRegionMapper.selectList(new LambdaQueryWrapper<AssetRegion>().in(AssetRegion::getRegionId, regionIds)).forEach(region -> names.put(region.getRegionId(), region.getName()));
        }
        if (!stationIds.isEmpty()) {
            assetStationMapper.selectList(new LambdaQueryWrapper<AssetStation>().in(AssetStation::getStationId, stationIds)).forEach(station -> names.put(station.getStationId(), station.getName()));
        }
        if (!deviceIds.isEmpty()) {
            assetDeviceMapper.selectList(new LambdaQueryWrapper<AssetDevice>().in(AssetDevice::getDeviceId, deviceIds)).forEach(device -> names.put(device.getDeviceId(), device.getName()));
        }
        records.forEach(vo -> vo.setTargetName(names.get(vo.getTargetId())));

        return PageResult.build((int) duties.getCurrent(), (int) duties.getSize(),
                duties.getTotal(), (int) duties.getPages(), records);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void assignDuty(DutyDTO.DutyAssignDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DUTY_ASSIGN
        );
        UserInfoDTO userInfo = userClient.getUserInfo(params.getAccountId()).getData();
        if (userInfo == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.NOT_FOUND_ACCOUNT));
        }


        String targetType = params.getTargetType();
        if (targetType == null || !TARGET_TYPES.contains(targetType)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "对象类型仅支持 REGION、STATION、DEVICE"));
        }
        Long targetId = params.getTargetId();
        if (targetId == null || targetId <= 0) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "指派对象无效"));
        }
        String dutyCode = params.getDuty() == null ? "" : params.getDuty().strip();
        LocalDateTime validFrom = params.getValidFrom() == null ? LocalDateTime.now() : params.getValidFrom();
        AssetDuty duty = new AssetDuty();
        duty.setAccountId(params.getAccountId());
        duty.setDuty(dutyCode);
        duty.setValidFrom(validFrom);

        switch (targetType) {
            case TARGET_TYPE_REGION -> {
                AssetRegion region = assetRegionMapper.selectById(targetId);
                if (region == null || !StatusConstants.ACTIVE.equals(region.getStatus())) {
                    throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "地区不存在或已停用"));
                }
                duty.setRegionId(region.getRegionId());
            }
            case TARGET_TYPE_STATION -> {
                AssetStation station = assetStationMapper.selectById(targetId);
                if (station == null || !StatusConstants.ACTIVE.equals(station.getStatus())) {
                    throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "电站不存在或已停用"));
                }
                duty.setStationId(station.getStationId());
            }
            case TARGET_TYPE_DEVICE -> {
                AssetDevice device = assetDeviceMapper.selectById(targetId);
                if (device == null) {
                    throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "设备不存在"));
                }
                String status = device.getStatus();
                if (!StatusConstants.PENDING.equals(status) && !StatusConstants.ACTIVE.equals(status)) {
                    throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "已停用或退役设备不能指派负责人"));
                }
                duty.setDeviceId(device.getDeviceId());
            }
        }

        long overlapping = this.lambdaQuery()
                .eq(AssetDuty::getAccountId, duty.getAccountId())
                .eq(AssetDuty::getDuty, duty.getDuty())
                .eq(duty.getRegionId() != null, AssetDuty::getRegionId, duty.getRegionId())
                .eq(duty.getStationId() != null, AssetDuty::getStationId, duty.getStationId())
                .eq(duty.getDeviceId() != null, AssetDuty::getDeviceId, duty.getDeviceId())
                .and(w -> w.isNull(AssetDuty::getValidTo)
                        .or()
                        .gt(AssetDuty::getValidTo, validFrom))
                .count();

        if (overlapping > 0) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "该负责人已有重叠的职责任期"));
        }

        if (!this.save(duty)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }

        String type = duty.getRegionId() != null ? TARGET_TYPE_REGION : duty.getStationId() != null ? TARGET_TYPE_STATION : TARGET_TYPE_DEVICE;
        Long id = duty.getRegionId() != null ? duty.getRegionId() : duty.getStationId() != null ? duty.getStationId() : duty.getDeviceId();
        auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_DUTY, duty.getAssignmentId().toString()))
                    .after(Map.of(
                        "accountId", duty.getAccountId(),
                        "targetType", type,
                        "targetId", id,
                        "duty", duty.getDuty(),
                        AuditSummaryField.VALID_FROM, duty.getValidFrom()
                    ));

        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void endDuty(Long assignmentId, DutyDTO.DutyEndDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, AuditAction.DUTY_END)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_DUTY, assignmentId.toString()));
        try {
            AssetDuty duty = getById(assignmentId);
            if (duty == null) {
                throw new ServiceException(ResultEnum.VALIDATE_FAILED, "负责人指派不存在");
            }
            LocalDateTime validTo = params.getValidTo() == null
                    ? LocalDateTime.now() : params.getValidTo();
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

}
