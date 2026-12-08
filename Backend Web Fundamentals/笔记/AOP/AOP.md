# AOP 面向切面编程

> 第九章。依据《13. 后端Web进阶(AOP)》35 页及配套操作日志实体、Mapper 整理。Spring Boot 3 / Spring AOP；代码为已有 Tlias 工程中的核心片段，未实际运行。

[返回课程导航](../../后端Web课程导航.md) · [前置：登录认证](../登录认证/登录认证.md) · [下一章：Spring Boot 原理](../SpringBoot原理/SpringBoot原理.md)

## 导航

- [1. 从统计耗时理解 AOP](#s01)
- [2. 六个核心术语](#s02)
- [3. 五种通知和异常路径](#s03)
- [4. 切入点表达式](#s04)
- [5. 获取连接点信息](#s05)
- [6. 操作日志案例](#s06)
- [7. 课件对应与复习](#s07)

<a id="s01"></a>

## 1. 从统计耗时理解 AOP

若每个 Service 方法都手写开始计时、结束计时和日志，同一逻辑会重复出现。AOP 把日志、事务、鉴权等横跨多个业务的公共行为抽取出来，在匹配的方法执行前后统一增强。Spring AOP 主要基于代理实现；调用代理时才有机会执行通知。

![Spring AOP 代理调用](assets/AOP-01-代理调用.svg)

`pom.xml` 加入起步依赖，版本由工程的 Boot 依赖管理统一提供：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-aop</artifactId>
</dependency>
```

`com.itheima.aspect.TimeAspect` 示例：

```java
@Aspect
@Component
public class TimeAspect {
    private static final Logger log = LoggerFactory.getLogger(TimeAspect.class);
    @Around("execution(* com.itheima.service.impl.*.*(..))")
    public Object time(ProceedingJoinPoint point) throws Throwable {
        long start = System.nanoTime();
        try {
            return point.proceed();
        } finally {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            log.info("{} 耗时 {} ms", point.getSignature().toShortString(), elapsedMs);
        }
    }
}
```

导入 `org.aspectj.lang.ProceedingJoinPoint`、`org.aspectj.lang.annotation.*`、`org.springframework.stereotype.Component`、`org.slf4j.Logger/LoggerFactory`。`nanoTime` 用于测时间间隔；`finally` 使抛异常的调用也记录耗时。必须返回 `proceed()` 的原始结果，不能把非 void 业务结果丢掉。

<a id="s02"></a>

## 2. 六个核心术语

| 术语 | 含义 | 例子 |
| --- | --- | --- |
| 连接点 JoinPoint | 可被增强的执行位置；Spring AOP 中主要是方法执行 | `DeptService.delete` 执行 |
| 通知 Advice | 增强的公共逻辑 | 计时、写日志 |
| 切入点 Pointcut | 从连接点中筛出要增强的位置 | 所有 service.impl 方法 |
| 切面 Aspect | 切入点与通知的组合 | `TimeAspect` |
| 目标 Target | 原本执行业务的对象 | `DeptServiceImpl` 实例 |
| 代理 Proxy | 对外接受调用并组织增强与目标调用的对象 | Spring 注入给调用者的代理 |

**补充边界：**同一对象内部 `this.someMethod()` 通常不会重新经过代理；手动 `new` 的对象也不因类上有注解就自动增强。JDK 代理以接口为基础；类代理不能覆盖 final 方法，private 方法也不能这样拦截。不要把 Spring AOP 的方法代理能力等同于完整 AspectJ 字节码织入。

<a id="s03"></a>

## 3. 五种通知和异常路径

| 注解 | 执行位置 | 注意 |
| --- | --- | --- |
| `@Before` | 目标前 | 本身抛错会阻止后续执行 |
| `@AfterReturning` | 正常返回后 | 可通过 returning 绑定返回值 |
| `@AfterThrowing` | 异常抛出后 | 可通过 throwing 绑定异常，不表示自动吞掉异常 |
| `@After` | 执行退出时 | 类似 finally，正常和异常均可进入 |
| `@Around` | 围绕调用 | 决定是否/何时调用 proceed，可改变参数和结果 |

`@Around` 是控制力最大的通知。常规“增强后仍执行业务”必须调用 `proceed`；也可有意短路，但须明确业务含义。其通用签名常为 `Object method(ProceedingJoinPoint p) throws Throwable`。

```java
@Pointcut("execution(* com.itheima.service.impl.*.*(..))")
public void serviceMethods() {}

@Before("serviceMethods()")
public void before(JoinPoint point) { /* 前置逻辑 */ }

@AfterReturning(pointcut = "serviceMethods()", returning = "result")
public void success(JoinPoint point, Object result) { /* 正常完成 */ }

@AfterThrowing(pointcut = "serviceMethods()", throwing = "error")
public void failure(JoinPoint point, Throwable error) { /* 记录异常 */ }

@After("serviceMethods()")
public void after() { /* 最终逻辑 */ }
```

这些方法放入一个 `@Aspect @Component` 类中。准确拼写为 `@Pointcut`，不是课件个别处的 `@PointCut`。同类引用可写方法名，跨类引用需写完整类名加方法名，并保证可访问。

### 3.1 多个切面的顺序

不同切面没有指定优先级时，**不能依靠类名字母或源码顺序保证先后**。在切面类使用 `@Order(1)`、`@Order(2)` 等指定；数值较小者优先级高，进入时先执行，退出时后执行，表现为嵌套。不要给同一切面中相同类型的多个通知依赖声明顺序。参见 [Spring Advice ordering](https://docs.spring.io/spring-framework/reference/core/aop/ataspectj/advice.html)。

例如 A(order=1)、B(order=2) 都为环绕通知：`A前 → B前 → 目标 → B后 → A后`。异常时是否出现“后”取决于后置语句是否写在 finally。

<a id="s04"></a>

## 4. 切入点表达式

课程使用方法执行表达式：

```text
execution([访问修饰符] 返回值类型 [完整类名.]方法名(参数列表) [throws异常类型])
```

| 写法 | 含义 |
| --- | --- |
| `*` | 在对应位置匹配任意名称/类型；参数处单独一个 `*` 表示恰好一个参数 |
| `..` | 参数处为任意数量参数；类型路径处可跨多层包 |
| `execution(* com.itheima.service.impl.*.*(..))` | 该包直接下所有类的所有方法 |
| `execution(* com.itheima..DeptService.*(..))` | 多层包中名为 DeptService 的类型的所有方法 |
| `execution(* com.*.service.*.update*(*))` | 指定包层次中 update 开头且恰有一个参数的方法 |
| `expr1 && expr2` | 同时满足 |
| `expr1 \|\| expr2` | 任一满足 |
| `!expr` | 排除 |

切入点过宽会把读取、日志落库本身等也纳入，产生重复记录甚至递归；尽量围绕明确业务边界定义。

### 4.1 使用注解选择业务方法

`com.itheima.anno.Log`（完整定义）：

```java
package com.itheima.anno;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Log {}
```

```java
@Around("@annotation(com.itheima.anno.Log)")
public Object record(ProceedingJoinPoint point) throws Throwable {
    return point.proceed();
}
```

给实际需要记录的增删改入口加 `@Log`；避免同一业务的 Controller、Service 都加，造成两条等价日志。注解本身不会执行日志，必须有匹配切面且调用经过代理。

<a id="s05"></a>

## 5. 获取连接点信息

`ProceedingJoinPoint` 继承 `JoinPoint`，前者增加环绕通知所需的 `proceed`。

```java
String className = point.getTarget().getClass().getName();
String methodName = point.getSignature().getName();
Object[] args = point.getArgs();
Object result = point.proceed();
```

`getTarget()` 是目标对象，`getThis()` 是代理；不要把代理生成类名误当业务类名。参数可能包含文件流、Servlet 对象或敏感信息，不能一律直接 JSON 序列化或 `toString`。

<a id="s06"></a>

## 6. 操作日志案例

配套 `OperateLog` 字段对应 `operate_log`：

| Java 字段 | 数据库字段 | 用途 |
| --- | --- | --- |
| id | id | 主键 |
| operateEmpId | operate_emp_id | 当前操作者 id |
| operateTime | operate_time | 操作时间，LocalDateTime |
| className / methodName | class_name / method_name | 操作位置 |
| methodParams / returnValue | method_params / return_value | 参数、返回值文本 |
| costTime | cost_time | 耗时，毫秒，Long |

配套 Mapper 的插入核心：

```java
@Insert("insert into operate_log " +
    "(operate_emp_id, operate_time, class_name, method_name, " +
    "method_params, return_value, cost_time) values " +
    "(#{operateEmpId}, #{operateTime}, #{className}, #{methodName}, " +
    "#{methodParams}, #{returnValue}, #{costTime})")
void insert(OperateLog log);
```

成功操作的记录流程：读取用户 → 记录起点 → proceed → 构造日志 → insert → 返回原结果。以下片段省略了字段注入和业务数据脱敏策略，`safeSummary` 必须由项目实现，不能直接复制当完整切面：

```java
long start = System.nanoTime();
Object result = point.proceed(); // 失败直接抛出；此版本只记录成功操作
OperateLog entry = new OperateLog();
entry.setOperateEmpId(CurrentUser.get());
entry.setOperateTime(LocalDateTime.now());
entry.setClassName(point.getTarget().getClass().getName());
entry.setMethodName(point.getSignature().getName());
entry.setMethodParams(safeSummary(point.getArgs()));
entry.setReturnValue(safeSummary(result));
entry.setCostTime((System.nanoTime() - start) / 1_000_000);
operateLogMapper.insert(entry);
return result;
```

若还记录失败，需增加成功状态/异常摘要等字段并设计异常路径。日志插入失败是否使业务失败、日志和业务是否同事务、回滚后是否仍保留审计记录，都需明确，不能仅把 insert 放到 finally 就认为可靠。课程实体没有异常字段，以上不伪造其已有结构。

### 6.1 用 ThreadLocal 传递操作者

认证过滤器与后续 MVC/Service 在普通同步请求中通常共用当前请求线程，可通过 ThreadLocal 传递 id，减少业务层重复解析 JWT。

```java
public final class CurrentUser {
    private static final ThreadLocal<Integer> ID = new ThreadLocal<>();
    private CurrentUser() {}
    public static void set(Integer id) { ID.set(id); }
    public static Integer get() { return ID.get(); }
    public static void remove() { ID.remove(); }
}
```

认证成功后包住请求链（过滤器片段，先在单独认证 try/catch 中得到可信 claims）：

```java
Integer id = ((Number) claims.get("id")).intValue();
try {
    CurrentUser.set(id);
    chain.doFilter(request, response);
} finally {
    CurrentUser.remove();
}
```

ThreadLocal 保存的是“每个线程各自的值”，不是创建新线程。线程池会复用线程，遗漏 remove 可能使下一位用户读到上一次请求的 id。异步任务、线程切换、响应式流程不能假设它自动传递；需要显式上下文方案。日志缺少操作者时应处理为未认证/系统操作等明确情形，不能随意填固定 id。

<a id="s07"></a>

## 7. 课件对应与复习

| 页码 | 本文位置 |
| --- | --- |
| 1—8 | 耗时需求、入门切面 |
| 9—12 | AOP 术语与代理 |
| 13—19 | 通知、Pointcut、执行顺序 |
| 20—27 | execution、注解、连接点 |
| 28—35 | 操作日志、ThreadLocal |

自测：为什么 this 调用可能不触发切面？AfterReturning 与 After 有何区别？`*` 和 `..` 在参数位置各表示什么？ThreadLocal 为什么必须清理？
