package website.fairycrane.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
//import website.fairycrane.intercepter.DemoIntercepter;
import website.fairycrane.intercepter.TokenIntercepter;

//@Configuration
public class WebConfig implements WebMvcConfigurer {
    //@Autowired
    //private DemoIntercepter demoIntercepter;

    //@Autowired
    private TokenIntercepter tokenIntercepter;
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册拦截器
        registry.addInterceptor(tokenIntercepter)
                .addPathPatterns("/**") // 拦截全部请求路径
                .excludePathPatterns("/login"); // 不拦截登录请求
    }
}
