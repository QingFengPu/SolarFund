package com.hcc.qingfengpu.assetservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hcc.qingfengpu.assetservice.domain.dto.CompanyDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetCompany;
import com.hcc.qingfengpu.assetservice.domain.vo.CompanyVO;
import com.hcc.qingfengpu.assetservice.mapper.AssetCompanyMapper;
import com.hcc.qingfengpu.assetservice.service.AssetCompanyService;
import com.hcc.qingfengpu.auditclient.service.AuditOutboxService;
import com.hcc.qingfengpu.auditclient.utils.AuditEventBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditObjectBuilder;
import com.hcc.qingfengpu.auditclient.utils.AuditUtil;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.constant.StatusConstants;
import com.hcc.qingfengpu.common.constant.audit.AuditResult;
import com.hcc.qingfengpu.common.constant.audit.AuditSummaryField;
import com.hcc.qingfengpu.common.exception.ServiceException;
import com.hcc.qingfengpu.common.result.ResultEnum;
import com.hcc.qingfengpu.common.utils.BeanConvertor;
import com.hcc.qingfengpu.common.utils.ToolsUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static com.hcc.qingfengpu.common.constant.CodePrefix.COMPANY_PREFIX;
import static com.hcc.qingfengpu.common.constant.audit.AuditAction.COMPANY_CREATE;
import static com.hcc.qingfengpu.common.constant.audit.AuditAction.COMPANY_UPDATE;
import static com.hcc.qingfengpu.common.constant.audit.AuditDomain.ASSET_SERVICE;
import static com.hcc.qingfengpu.common.constant.audit.AuditObjectType.OBJECT_COMPANY;
import static com.hcc.qingfengpu.common.constant.audit.AuditSummaryField.COMPANY_NAME;

/**
 * @author hcc64
 * @createDate 2026-12-19 17:09:35
 */
@Service
@RequiredArgsConstructor
public class AssetCompanyServiceImpl extends ServiceImpl<AssetCompanyMapper, AssetCompany>
        implements AssetCompanyService {

    private final AuditOutboxService auditOutboxService;
    private final AuditUtil auditUtil;

    @Override
    public List<CompanyVO> getCompanies() {
        List<AssetCompany> companies = this.lambdaQuery().orderByAsc(AssetCompany::getCompanyId).list();
        return BeanConvertor.convertList(companies, CompanyVO::new);
    }

    @Override
    public CompanyVO.CompanyDetailVO getCompanyById(Long companyId) {
        AssetCompany company = this.getById(companyId);
        if (company == null) {
            throw new ServiceException(ResultEnum.VALIDATE_FAILED, "公司不存在");
        }
        return BeanConvertor.convert(company, CompanyVO.CompanyDetailVO::new);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateCompany(Long companyId, CompanyDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, COMPANY_UPDATE)
                .object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_COMPANY, companyId.toString()));

        String name = params.getName() == null ? null : params.getName().strip();
        String status = params.getStatus();
        if (name == null && status == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "请提供公司名称或状态"));
        }
        if (name != null && (name.isEmpty() || name.codePointCount(0, name.length()) > 128)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "公司名称应为1至128个字符"));
        }
        if (status != null && !StatusConstants.ACTIVE.equals(status) && !StatusConstants.DISABLED.equals(status)) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "公司状态无效"));
        }
        AssetCompany company = this.getById(companyId);
        if (company == null) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.VALIDATE_FAILED, "公司不存在"));
        }
        boolean updated = this.lambdaUpdate()
                .eq(AssetCompany::getCompanyId, companyId)
                .set(name != null, AssetCompany::getName, name)
                .set(status != null, AssetCompany::getStatus, status)
                .update();
        if (!updated) {
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }

        auditBuilder.before(Map.of(COMPANY_NAME, company.getName(), AuditSummaryField.STATUS, company.getStatus()))
                    .after(Map.of(COMPANY_NAME, name == null ? company.getName() : name,
                        AuditSummaryField.STATUS, status == null ? company.getStatus() : status));
        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build());
    }

    @Override
    public void CreateCompanies(CompanyDTO params) {
        AuditEventBuilder auditBuilder = auditUtil.initAudit(ASSET_SERVICE, ModuleConstants.M02, COMPANY_CREATE);
        String name = params.getName() == null ? null : params.getName().strip();
        String status = params.getStatus();
        AssetCompany  company = new AssetCompany();
        company.setName(name);
        company.setStatus(status);
        company.setCompanyCode(ToolsUtil.generateCode(COMPANY_PREFIX));
        if (!this.save(company)){
            throw auditUtil.auditFailure(auditBuilder, new ServiceException(ResultEnum.WRITE_DATABASE_ERROR));
        }
        auditBuilder.object(AuditObjectBuilder.create(ASSET_SERVICE, OBJECT_COMPANY, company.getCompanyId().toString()));
        auditBuilder.after(Map.of(COMPANY_NAME, name == null ? company.getName() : name,
                        AuditSummaryField.STATUS, status == null ? company.getStatus() : status));

        auditOutboxService.saveEvent(auditBuilder.result(AuditResult.SUCCESS).build()
        );

    }
}
