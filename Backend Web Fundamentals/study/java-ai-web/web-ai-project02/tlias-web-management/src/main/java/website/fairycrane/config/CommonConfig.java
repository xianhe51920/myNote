package website.fairycrane.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import website.fairycrane.utils.AliyunOSSOperator;
import website.fairycrane.utils.AliyunOSSProperties;

// 创建一个配置类，专门用于声明第三方bean
@Configuration
public class CommonConfig {
    @Bean
    public AliyunOSSOperator aliyunOSSOperator(@Autowired AliyunOSSProperties aliyunOSSProperties){
        return new AliyunOSSOperator(aliyunOSSProperties);
    }
}
