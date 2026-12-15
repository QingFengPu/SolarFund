package com.hcc.qingfengpu.usersservice.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static com.hcc.qingfengpu.common.constant.RedisConstants.*;

@Component
@RequiredArgsConstructor
public class ClearUtil {

    private final RedisTemplate<String, Object> redisTemplate;

    public void clearAccountTokens(Long accountId) {
        String key = ACCOUNT_TOKEN + accountId;
        Set<Object> tokenIds = redisTemplate.opsForSet().members(key);
        if (tokenIds == null || tokenIds.isEmpty()) {
            return;
        }
        for (Object tokenId : tokenIds) {
            redisTemplate.opsForValue().set(
                    DISABLE_TOKEN_ID + tokenId,
                    "1",
                    DISABLE_TOKEN_ID_TTL,
                    TimeUnit.MINUTES
            );
        }
        redisTemplate.delete(key);
    }
}
