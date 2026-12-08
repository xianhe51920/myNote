package website.fairycrane.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import website.fairycrane.pojo.Emp;
import website.fairycrane.pojo.LoginInfo;
import website.fairycrane.pojo.Result;
import website.fairycrane.service.EmpService;

@Slf4j
@RestController
public class LoginController {
    @Autowired
    private EmpService empService;

    /*
    登录操作
     */
    @PostMapping("/login")
    public Result login(@RequestBody Emp emp){
        LoginInfo info = empService.login(emp);
        if (info != null){
            return Result.success(info);
        }else {
            return Result.error("用户名或密码错误");
        }
    }
}
