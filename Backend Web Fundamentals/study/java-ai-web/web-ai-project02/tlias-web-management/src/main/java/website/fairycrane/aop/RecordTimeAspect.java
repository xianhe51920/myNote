package website.fairycrane.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
//@Aspect
@Order(2) /*用aOrder（数字）加在切面类上来控制顺序
目标方法前的通知方法：数字小的先执行
目标方法后的通知方法：数字小的后执行*/
//@Component
public class RecordTimeAspect {
    @Around("execution(* website.fairycrane.service.impl.*.*(..))")
    public Object recordTime(ProceedingJoinPoint pjp) throws Throwable {
        // 记录方法运行前的时间戳
        long pre = System.currentTimeMillis();
        // 调用业务方法
        Object result = pjp.proceed();
        // 记录方法运行后的时间戳
        long aft = System.currentTimeMillis();
        log.info("{}方法运行耗时为{}ms",pjp.getSignature(),aft-pre);
        return result;
    }
}
