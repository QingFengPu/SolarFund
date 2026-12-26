package com.hcc.qingfengpu.assetservice.controller;

import com.hcc.qingfengpu.common.annotation.RequireModule;
import com.hcc.qingfengpu.common.constant.ModuleConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/asset/internal")
@RequiredArgsConstructor
@RequireModule(ModuleConstants.M02)
public class AssetInternalController {

}
