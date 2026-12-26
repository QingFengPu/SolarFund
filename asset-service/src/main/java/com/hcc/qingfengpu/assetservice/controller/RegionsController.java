package com.hcc.qingfengpu.assetservice.controller;

import com.hcc.qingfengpu.assetservice.domain.dto.CompanyDTO;
import com.hcc.qingfengpu.assetservice.domain.dto.RegionDTO;
import com.hcc.qingfengpu.assetservice.domain.vo.CompanyVO;
import com.hcc.qingfengpu.assetservice.domain.vo.RegionVO;
import com.hcc.qingfengpu.assetservice.service.AssetCompanyService;
import com.hcc.qingfengpu.assetservice.service.AssetRegionService;
import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import com.hcc.qingfengpu.common.dto.PageDTO;
import com.hcc.qingfengpu.common.result.PageResult;
import com.hcc.qingfengpu.common.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/asset")
@RequiredArgsConstructor
@RequireModule(ModuleConstants.M02)
public class RegionsController {

    private final AssetCompanyService assetCompanyService;

    private final AssetRegionService assetRegionService;

    //   创建公司
    @PostMapping("/companies")
    public Result<Void> CreateCompanies( @Valid @RequestBody CompanyDTO params) {
        assetCompanyService.CreateCompanies(params);
        return Result.success();
    }
    // 查询公司列表
    @GetMapping("/companies")
    public Result<List<CompanyVO>> getCompanies() {
        List<CompanyVO> companies = assetCompanyService.getCompanies();
        return Result.ok(companies);
    }

    // 查询公司详情
    @GetMapping("/companies/{companyId}")
    public Result<CompanyVO.CompanyDetailVO> getCompanyById(@PathVariable Long companyId) {
        CompanyVO.CompanyDetailVO companyVO = assetCompanyService.getCompanyById(companyId);
        return Result.ok(companyVO);
    }

    // 修改公司名称、状态
    @PostMapping("/companies/{companyId}")
    public Result<Void> updateCompany(@PathVariable Long companyId, @Valid @RequestBody CompanyDTO params) {
        assetCompanyService.updateCompany(companyId, params);
        return Result.success();
    }




    // 分页查询地区
    @GetMapping("/companies/{companyId}/regions")
    public PageResult<RegionVO> getRegions(@Valid @ModelAttribute RegionDTO.RegionQueryDTO params , @Valid @ModelAttribute PageDTO page, @PathVariable Long companyId) {
        PageResult<RegionVO> regions = assetRegionService.getRegions(params, page, companyId);
        return regions;
    }

    // 新增地区
    @PostMapping("/companies/{companyId}/regions")
    public Result<RegionVO> createRegion(@Valid @RequestBody RegionDTO.RegionCreateDTO params, @PathVariable Long companyId) {
        RegionVO regionVO = assetRegionService.createRegion(params , companyId);
        return Result.ok(regionVO);
    }

    // 查询地区详情
    @GetMapping("/regions/{regionId}")
    public Result<RegionVO.RegionDetailVO> getRegionById(@PathVariable("regionId") Long regionId) {
        RegionVO.RegionDetailVO regionVO = assetRegionService.getRegionById(regionId);
        return Result.ok(regionVO);
    }

    // 修改地区
    @PostMapping("/regions/{regionId}")
    public Result<Void> updateRegion(@PathVariable("regionId") Long regionId, @Valid @RequestBody RegionDTO.RegionUpdateDTO params) {
        assetRegionService.updateRegion(regionId, params);
        return Result.success();
    }

    // 停用地区
    @DeleteMapping("/regions/{regionId}")
    public Result<Void> disableRegion(@PathVariable("regionId") Long regionId) {
        assetRegionService.disableRegion(regionId);
        return Result.success();
    }
}

