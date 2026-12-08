package com.hcc.qingfengpu.gateway.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Data
@Component
@ConfigurationProperties(prefix = "jwt.token")
public class JWTUtil {

    private long tokenExpiration;

    private String tokenSignKey;

    private SecretKey secretKey;

    private List<String> whiteList = new ArrayList<>();

    public void setTokenSignKey(String tokenSignKey) {

        if (!StringUtils.hasText(tokenSignKey)) {
            throw new IllegalArgumentException("JWT签名密钥不能为空");
        }

        byte[] keyBytes;

        try {
            keyBytes = Base64.getDecoder().decode(tokenSignKey);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("JWT密钥必须是合法的Base64字符串", e);
        }

        // HS512要求密钥至少64字节
        if (keyBytes.length < 64) {
            throw new IllegalArgumentException("HS512密钥长度不能小于64字节");
        }

        this.tokenSignKey = tokenSignKey;
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }


    /**
     * 创建JWT
     * @param accountId 账号编号
     * @param displayName 显示名称
     * @param roleCodes 当前有效角色编码
     * @param moduleScopesData 当前允许访问的模块范围（格式：["M04:REGION:10", "M07:STATION:25"]）
     * @return JWT Token
     */
    public String createToken(
            Long accountId,
            String displayName,
            List<String> roleCodes,
            List<String> moduleScopesData
    ) {
        if (accountId == null) {
            throw new IllegalArgumentException("账号编号不能为空");
        }
        Date now = new Date();
        Date expiration = new Date(
                now.getTime() + tokenExpiration * 60 * 1000
        );
        return Jwts.builder()
                .subject("EnerAgent")
                .issuer("EnerAgent")
                .id(UUID.randomUUID().toString())
                .claim("accountId", accountId)
                .claim("displayName", displayName)
                .claim("roleCodes", roleCodes == null
                        ? Collections.emptyList()
                        : new ArrayList<>(roleCodes))
                .claim("moduleScopesData", moduleScopesData == null
                        ? Collections.emptyList()
                        : new ArrayList<>(moduleScopesData))
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey, Jwts.SIG.HS512)
                .compact();
    }

    /**
     * 解析JWT
     * Token无效、过期或签名错误返回null
     */
    public Claims parseJWT(String token) {
        if (!StringUtils.hasText(token) || secretKey == null) {
            return null;
        }
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .requireSubject("EnerAgent")
                    .requireIssuer("EnerAgent")
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 获取账号编号
     */
    public Long getAccountId(Claims claims) {
        if (claims == null) {
            return null;
        }
        Object accountId = claims.get("accountId");
        return accountId instanceof Number
                ? ((Number) accountId).longValue()
                : null;
    }
    /**
     * 获取显示名称
     */
    public String getDisplayName(Claims claims) {
        return claims == null ? null : claims.get("displayName", String.class);
    }

    /**
     * 获取当前有效角色
     */
    public List<String> getRoleCodes(Claims claims) {
        return getStringList(claims, "roleCodes");
    }

    /**
     * 获取当前允许访问的模块范围数据
     * 格式：["M04:REGION:10", "M07:STATION:25"]
     */
    public List<String> getModuleScopesData(Claims claims) {
        return getStringList(claims, "moduleScopesData");
    }

    /**
     * 提取JWT中的字符串列表
     */
    private List<String> getStringList(Claims claims, String key) {
        if (claims == null) {
            return Collections.emptyList();
        }
        List<?> values = claims.get(key, List.class);
        if (values == null) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (Object value : values) {
            if (value instanceof String str) {
                result.add(str);
            }
        }
        return result;
    }

    /**
     * 获取JWT唯一标识
     */
    public String getTokenId(Claims claims) {
        return claims == null ? null : claims.getId();
    }
}