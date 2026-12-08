package website.fairycrane;

import com.example.EnableHeaderConfig;
import com.example.HeaderConfig;
import com.example.MyImportSelector;
import com.example.TokenParser;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.server.servlet.context.ServletComponentScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Component;

// 用于注册过滤器
@ServletComponentScan
@SpringBootApplication
// 导入第三方bean的各种方式
/* 配置Bean的扫描范围
@ComponentScan(basePackages = {"website.fairycrane","com.example"})
@Import(TokenParser.class) 普通类
@Import(HeaderConfig.class) 配置类
@Import(MyImportSelector.class) ImportSelector的实现类
@EnableHeaderConfig 第三方依赖提供的注解，最方便*/
public class TliasWebManagementApplication {

    public static void main(String[] args) {
        SpringApplication.run(TliasWebManagementApplication.class, args);
    }

}
