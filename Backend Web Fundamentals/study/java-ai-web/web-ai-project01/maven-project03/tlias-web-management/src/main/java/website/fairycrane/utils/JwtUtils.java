package website.fairycrane.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Component
public class JwtUtils {

    // 令牌有效期，单位毫秒，配置在 application.yml 的 jwt.expire
    private static long expire;
    private static SecretKey key;

    public JwtUtils(@Value("${jwt.secret}") String secret,
                    @Value("${jwt.expire}") long expire) {
        JwtUtils.expire = expire;
        JwtUtils.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /*
    生成JWT令牌
     */
    public String generateToken(Map<String, Object> claims) {
        return Jwts.builder()
                .claims(claims)                                                 // 添加自定义载荷
                .expiration(new Date(System.currentTimeMillis() + expire))      // 设置有效期
                .signWith(key, Jwts.SIG.HS256)                                  // 指定算法和密钥完成签名
                .compact();                                                     // 生成最终字符串
    }

    /*
    解析JWT令牌
     */
    public static Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)          // 使用同一个密钥校验签名
                .build()                  // 构造解析器（0.12 起 parser() 本身是 Builder）
                .parseSignedClaims(token) // 解析并校验，令牌非法或过期会抛 JwtException
                .getPayload();            // 取出载荷
    }
}
