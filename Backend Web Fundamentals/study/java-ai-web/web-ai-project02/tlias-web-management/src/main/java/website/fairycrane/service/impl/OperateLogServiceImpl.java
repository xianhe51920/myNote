package website.fairycrane.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import website.fairycrane.mapper.OperateLogMapper;
import website.fairycrane.pojo.OprateLog;
import website.fairycrane.pojo.PageResult;
import website.fairycrane.service.OperateLogService;

import java.time.LocalDateTime;

@Service
public class OperateLogServiceImpl implements OperateLogService {

    private final OperateLogMapper operateLogMapper;

    public OperateLogServiceImpl(OperateLogMapper operateLogMapper) {
        this.operateLogMapper = operateLogMapper;
    }

    // 保存操作日志：REQUIRES_NEW 开启独立事务，业务事务回滚不会影响日志落库
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void saveOperateLog(OprateLog operateLog) {
        // 调用方未设置操作时间时兜底
        if (operateLog.getOperateTime() == null) {
            operateLog.setOperateTime(LocalDateTime.now());
        }
        operateLogMapper.insert(operateLog);
    }

    @Override
    public PageResult<OprateLog> page(Integer page, Integer pageSize) {
        PageHelper.startPage(page, pageSize);
        Page<OprateLog> logList = operateLogMapper.page();
        return new PageResult<OprateLog>(logList.getTotal(), logList.getResult());
    }
}
