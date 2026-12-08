package website.fairycrane.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Slf4j
@Aspect
@Order(1)
@Component
public class TestAspect {
    // 公共切入点
    @Pointcut("execution(* website.fairycrane.service.impl.*.*(..))")
    //@Pointcut("@annotation(website.fairycrane.anno.LogOperation)") // 基于注解的切入点表达式
    private void pt(){}

    @Before("pt()")
    public void before(){
        log.info("before......");
    }

    @Around("pt()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        log.info("around...before...");
        Object result = pjp.proceed();
        log.info("around...after...");
        return result;
    }

    @After("pt()")
    public void after(JoinPoint joinPoint){
        // 获取目标对象
        Object target = joinPoint.getTarget();
        log.info("获取目标对象，{}",target);
        // 获取目标类
        Class<?> aClass = joinPoint.getTarget().getClass();
        log.info("获取目标类，{}",aClass);
        // 获取目标方法
        String name = joinPoint.getSignature().getName();
        log.info("获取目标方法，{}",name);
        // 获取目标参数
        Object[] args = joinPoint.getArgs();
        log.info("获取目标参数，{}", Arrays.toString(args));
        log.info("after...");
    }

    @AfterReturning("pt()")
    public void afterReturning(){
        log.info("afterReturning...");
    }

    @AfterThrowing("pt()")
    public void afterThrowing(){
        log.info("afterThrowing...");
    }
}
