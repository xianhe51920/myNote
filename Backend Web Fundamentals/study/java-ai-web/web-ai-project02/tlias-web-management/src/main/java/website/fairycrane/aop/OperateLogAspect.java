package website.fairycrane.aop;

import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import website.fairycrane.pojo.OprateLog;
import website.fairycrane.service.OperateLogService;
import website.fairycrane.utils.CurrentHolder;
import website.fairycrane.utils.JwtUtils;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * 操作日志切面：拦截标注了 @OperateLog 的新增、修改、删除方法，
 * 把操作人、操作时间、类名、方法名、参数、返回值、耗时写入 operate_log 表。
 */
@Slf4j          // 生成 log 对象，用于输出切面自身的日志
@Component      // 交给 Spring 管理，Spring 才能为它创建 AOP 代理
@Aspect         // 声明这是一个切面类
@Order(1)       // 值越小优先级越高：让本切面位于事务切面外层，业务事务提交/回滚后再写日志
public class OperateLogAspect {

    // operate_log.method_params / return_value 是 varchar(2000)，超长需要截断
    private static final int MAX_LENGTH = 2000;

    private final OperateLogService operateLogService;
    private final JwtUtils jwtUtils;

    /**
     * 构造器注入：日志服务和 JWT 工具都由 Spring 传入。
     */
    public OperateLogAspect(OperateLogService operateLogService, JwtUtils jwtUtils) {
        this.operateLogService = operateLogService;
        this.jwtUtils = jwtUtils;
    }

    /**
     * 环绕通知。
     * <p>
     * 切入点 @annotation(...) 表示只拦截标注了 @OperateLog 的方法。
     * 使用环绕通知而不是 @AfterReturning，是为了同时拿到返回值、异常和耗时。
     */
    @Around("@annotation(website.fairycrane.anno.OperateLog)")
    public Object recordOperateLog(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();    // 记录开始时间，用于计算耗时
        Object result = null;                       // 目标方法的返回值
        Throwable exception = null;                 // 目标方法抛出的异常
        try {
            // 放行，执行真正的业务方法（例如 EmpServiceImpl.save）
            result = pjp.proceed();
            return result;
        } catch (Throwable t) {
            // 先保存异常信息，finally 中写日志时要用
            exception = t;
            // 原样抛出，交给全局异常处理器，切面不能吞掉业务异常
            throw t;
        } finally {
            // finally 保证成功、失败都会写日志
            long costTime = System.currentTimeMillis() - start;
            try {
                saveOperateLog(pjp, result, exception, costTime);
            } catch (Exception e) {
                // 日志写入失败只记录错误，不能让日志问题影响业务结果
                log.error("记录操作日志失败，不影响业务流程", e);
            }
        }
    }

    /**
     * 组装一条操作日志并交给 Service 落库。
     *
     * @param pjp       连接点，可以拿到目标类、方法名和方法参数
     * @param result    目标方法的返回值；抛异常时为 null
     * @param exception 目标方法抛出的异常；正常返回时为 null
     * @param costTime  目标方法耗时，单位毫秒
     */
    private void saveOperateLog(ProceedingJoinPoint pjp, Object result, Throwable exception, long costTime) {
        OprateLog operateLog = new OprateLog();
        // 操作时间
        operateLog.setOperateTime(LocalDateTime.now());
        // 目标类名：优先取被代理的真实对象，取不到再退回方法声明所在的类
        operateLog.setClassName(pjp.getTarget() != null
                ? pjp.getTarget().getClass().getName()
                : pjp.getSignature().getDeclaringTypeName());
        // 方法名，例如 save、delete、update
        operateLog.setMethodName(pjp.getSignature().getName());
        // 方法参数，转成字符串并截断，写入 method_params
        operateLog.setMethodParams(truncate(argsToString(pjp.getArgs())));
        // 正常返回时记录返回值；抛异常时记录异常信息，写入 return_value
        operateLog.setReturnValue(truncate(exception == null
                ? valueToString(result)
                : "异常：" + exception.getMessage()));
        // 执行耗时，表字段是 bigint，这里强转 int 足够记录单次操作
        operateLog.setCostTime((int) costTime);
        // 从 token 中解析当前操作人 ID，写入 operate_emp_id
        operateLog.setOperateEmpId(currentEmpId());
        // 交给 Service 保存，Service 内部使用 REQUIRES_NEW 独立事务
        operateLogService.saveOperateLog(operateLog);
    }

    /**
     * 从请求头 token 中解析当前操作人 ID。
     * 登录时 EmpServiceImpl.login 已经把 id 放进了 JWT 载荷。
     *
     * @return 操作人 ID；没有请求上下文、没有 token 或解析失败时返回 null
     */
    private Integer currentEmpId() {
        return CurrentHolder.getCurrentId();
    }

    /**
     * 把方法参数数组拼成字符串，写入 method_params 字段。
     */
    private String argsToString(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        // 只有一个参数时直接转，避免多出一层方括号
        if (args.length == 1) {
            return valueToString(args[0]);
        }
        // 多个参数时整体转成 [参数1, 参数2, ...]
        return Arrays.deepToString(args);
    }

    /**
     * 把任意对象安全地转成字符串；即使 toString 抛异常也不能影响业务。
     */
    private String valueToString(Object value) {
        if (value == null) {
            return null;
        }
        try {
            // 数组要用 deepToString，否则只会打印出 [Ljava.lang.Object;@xxx
            if (value.getClass().isArray()) {
                return Arrays.deepToString(new Object[]{value});
            }
            return String.valueOf(value);
        } catch (Exception e) {
            // 某些对象的 toString 可能抛异常，退化为记录类名
            return value.getClass().getName();
        }
    }

    /**
     * 截断超长字符串，保证不超过 method_params / return_value 的字段长度，
     * 末尾用 ... 表示省略。
     */
    private String truncate(String value) {
        if (value == null || value.length() <= MAX_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_LENGTH - 3) + "...";
    }
}
