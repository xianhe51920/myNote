package website.fairycrane;

import cn.hutool.core.io.FileUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.stereotype.Component;
import website.fairycrane.utils.AliyunOSSOperator;

import java.io.File;
import java.util.Arrays;

@SpringBootTest
public class OssTest {
    @Autowired
    private AliyunOSSOperator aliyunOSSOperator;
    @Test
    public void ossBeanTest(){
        File file = new File("E:\\下载\\图片归档\\美丽二次元\\1761366563796.jpeg");
        byte[] bytes = FileUtil.readBytes(file);
        String name = FileUtil.getName(file);
        try {
            aliyunOSSOperator.upload(FileUtil.readBytes(file),FileUtil.getName(file));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}