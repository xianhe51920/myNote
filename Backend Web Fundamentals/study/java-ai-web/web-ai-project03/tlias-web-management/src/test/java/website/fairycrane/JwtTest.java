package website.fairycrane;


import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import website.fairycrane.utils.JwtUtils;

import java.util.HashMap;
import java.util.Map;

public class JwtTest {

    // 密钥和有效期直接作为构造参数传入，无需启动 Spring
    private final JwtUtils jwtUtils =
            new JwtUtils("itheima-tlias-secret-key-0123456789abcd", 43_200_000L);

    @Test
    public void testGenerateJwt() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("name", "fairycrane");
        claims.put("age", 18);

        String token = jwtUtils.generateToken(claims);
        System.out.println(token);
    }

    @Test
    public void testParseJwt() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("name", "fairycrane");
        claims.put("age", 18);
        String token = jwtUtils.generateToken(claims);

        Claims parsed = jwtUtils.parseToken(token);
        System.out.println(parsed);              // 完整载荷，含 exp 过期时间
        System.out.println(parsed.get("name"));  // 取出自定义字段
    }
}
