package com.hcc.qingfengpu.api.client;

import com.hcc.qingfengpu.api.config.FeignConfig;
import com.hcc.qingfengpu.api.dto.UserInfoDTO;
import com.hcc.qingfengpu.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "users-service", configuration = FeignConfig.class)
public interface UserClient {
    @GetMapping("/account/accounts/{accountId}")
    Result<UserInfoDTO> getUserInfo(@PathVariable Long accountId);
}
