package com.hcc.qingfengpu.assetservice.service;

import com.hcc.qingfengpu.assetservice.domain.dto.CompanyDTO;
import com.hcc.qingfengpu.assetservice.domain.entity.AssetCompany;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hcc.qingfengpu.assetservice.domain.vo.CompanyVO;
import jakarta.validation.Valid;

import java.util.List;

/**
* @author hcc64
* @createDate 2026-12-19 17:09:35
*/
public interface AssetCompanyService extends IService<AssetCompany> {

    List<CompanyVO> getCompanies();

    CompanyVO.CompanyDetailVO getCompanyById(Long companyId);

    void updateCompany(Long companyId,CompanyDTO params);

    void CreateCompanies(CompanyDTO params);
}
