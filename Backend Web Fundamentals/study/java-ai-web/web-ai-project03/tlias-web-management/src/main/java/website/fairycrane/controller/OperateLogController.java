package website.fairycrane.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import website.fairycrane.pojo.OprateLog;
import website.fairycrane.pojo.PageResult;
import website.fairycrane.pojo.Result;
import website.fairycrane.service.OperateLogService;

@Slf4j
@RestController
@RequestMapping("/log")
public class OperateLogController {

    private final OperateLogService operateLogService;

    public OperateLogController(OperateLogService operateLogService) {
        this.operateLogService = operateLogService;
    }

    @GetMapping("/page")
    public Result page(Integer page, Integer pageSize) {
        PageResult<OprateLog> logPageResult = operateLogService.page(page, pageSize);
        return Result.success(logPageResult);
    }
}
