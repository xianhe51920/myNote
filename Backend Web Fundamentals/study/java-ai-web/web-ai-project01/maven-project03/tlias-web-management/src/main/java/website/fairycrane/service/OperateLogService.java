package website.fairycrane.service;

import website.fairycrane.pojo.OprateLog;
import website.fairycrane.pojo.PageResult;

public interface OperateLogService {
    // 保存操作日志
    void saveOperateLog(OprateLog operateLog);

    // 分页查询操作日志
    PageResult<OprateLog> page(Integer page, Integer pageSize);
}
