# Spring Boot 原理

> 第十章。依据《14. 后端Web进阶(SpringBoot原理)》39 页整理。以课程 Spring Boot 3 的机制为主，自动配置示例使用 Boot 3 的 imports 文件；代码是组件示例，未编译运行。

[返回课程导航](../../后端Web课程导航.md) · [前一章：AOP](../AOP/AOP.md) · [下一章：Maven 高级](../Maven高级/Maven高级.md)

## 导航

- [1. 配置来源与优先级](#s01)
- [2. Bean 的作用域与延迟初始化](#s02)
- [3. 第三方 Bean 如何注册](#s03)
- [4. 起步依赖解决“需要哪些库”](#s04)
- [5. 第三方组件为何没有被扫到](#s05)
- [6. 自动配置的发现与条件](#s06)
- [7. 自定义 Starter：把 OSS 能力打包](#s07)
- [8. 课件对应与复习](#s08)

<a id="s01"></a>

## 1. 配置来源与优先级

同一配置可来自文件、环境变量、JVM 系统属性和命令行。应先确认运行进程真正读到了哪份配置，而不是看到文件内容就认定它生效。

```properties
# application.properties
server.port=8080
```

```yaml
# application.yml：演示相同配置，实际建议统一一种格式
server:
  port: 8080
```

```shell
java -Dserver.port=9000 -jar app.jar --server.port=10010
```

在常规启动、未额外改变配置机制的该示例中，命令行 `--server.port` 覆盖 JVM 的 `-Dserver.port` 和文件值，最终使用 10010。`-D` 必须放在 `-jar` 前，应用参数放 jar 后。

**课件表述校正：**不能把所有情况概括成固定的 `yaml < yml < properties`。同位置同时有 properties 与 YAML 时 properties 优先；外部/内部位置、profile、导入、环境变量与测试设置也会改变最终结果。不要同时维护多种同名配置再依赖扩展名猜优先级。参见 [Boot 外部化配置](https://docs.spring.io/spring-boot/reference/features/external-config.html)。

**补充：**`--spring.profiles.active=dev` 用来激活 profile；`application-dev.yml` 只在相应 profile 生效时参与。配置端口的优先级问题，与修改构建依赖版本不是同一回事。

<a id="s02"></a>

## 2. Bean 的作用域与延迟初始化

| scope | 实例范围 | 常见使用 |
| --- | --- | --- |
| singleton，默认 | 每个容器中的每个 bean 定义通常一个实例 | 无状态 Service、Mapper 代理 |
| prototype | 每次向容器请求该 bean 时创建 | 需要独立状态的对象 |
| request | 一个 HTTP 请求 | Web 请求级状态 |
| session | 一个 HTTP Session | 会话级状态 |
| application | 一个 ServletContext | Web 应用级状态 |

```java
@Component
@Scope("prototype")
public class TaskContext {}
```

默认非延迟 singleton 一般在容器启动阶段初始化；`@Lazy` 可延迟到需要时。prototype 一般在获取时创建，容器不负责其完整销毁生命周期。request/session/application 需要相应 Web 容器环境。

**容易混淆：**singleton 不是整个 JVM 对某个类只能有一个对象；prototype 注入 singleton 时，普通直接注入只在注入那次解析一次，不会每次调用自动获得新对象。需要每次获取时可考虑 `ObjectProvider<T>` 等方式。Service 无状态有利于并发安全，但其共享依赖仍可能有非线程安全状态。

<a id="s03"></a>

## 3. 第三方 Bean 如何注册

自己可修改的类常用 `@Component` 等注解；第三方类不能直接改源码，可在配置类中通过 `@Bean` 注册。

课程使用 OSS 工具展示第三方注册：配置类中声明 `@Bean public AliyunOSSOperator aliyunOSSOperator(AliyunOSSProperties ossProperties)`，返回 `new AliyunOSSOperator(ossProperties)`，形参由容器提供。对应工具类必须存在该构造器。

以下是**补充的 Java 标准库示例**，便于独立理解 `@Bean`；OSS 自动配置的完整组织见第 7 节。

```java
@Configuration
public class CommonConfig {
    @Bean
    public java.time.Clock clock() {
        return java.time.Clock.systemUTC();
    }
    @Bean
    public java.time.format.DateTimeFormatter dateFormatter() {
        return java.time.format.DateTimeFormatter.ISO_LOCAL_DATE;
    }
}
```

默认 bean 名是方法名，可用 `@Bean("自定义名称")` 指定。需要其他 bean 时用方法参数表达依赖，Spring 会解析注入，不必手动重复 new。`@Configuration` 本身也需进入容器。

<a id="s04"></a>

## 4. 起步依赖解决“需要哪些库”

Starter 把一组相关依赖集中起来。例如 web starter 通过传递依赖引入 MVC、嵌入式服务器及相关基础库，开发者不必逐项手写所有依赖。版本通常由 Boot 的 parent/BOM 管理。

Starter 不等于启动器类，不是“导入一个普通 jar 就无条件创建全部 Bean”。起步依赖解决依赖组合，自动配置解决满足条件时怎样注册组件，两者共同简化配置。

![Starter 与自动配置](assets/SpringBoot-01-自动配置.svg)

课件截图与资料存在 Boot 3.2.x 不同小版本，整理保留机制，不把本章示例强行改成当前最新 Boot；自己的项目应统一版本与 JDK 基线。

<a id="s05"></a>

## 5. 第三方组件为何没有被扫到

`@SpringBootApplication` 默认从启动类所在包向下组件扫描。第三方库即便有 `@Component`，若包不在范围内，也未必被发现。

| 方案 | 示例 | 含义 |
| --- | --- | --- |
| 扩展扫描 | `@ComponentScan({"com.itheima", "com.example.library"})` | 显式扫描多个包，注意仍包含自己的包 |
| 导入普通类/配置类 | `@Import(CommonConfig.class)` | 注册指定类型 |
| ImportSelector | 返回要导入类型的全限定名称数组 | 按规则集中导入 |
| 自定义 Enable 注解 | 注解上组合 `@Import` | 封装使用入口 |

```java
public class CommonImportSelector implements ImportSelector {
    @Override
    public String[] selectImports(AnnotationMetadata metadata) {
        return new String[]{"com.example.library.CommonConfig"};
    }
}
```

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import(CommonImportSelector.class)
public @interface EnableCommon {}
```

依赖注解、ImportSelector 和 AnnotationMetadata 的导入分别来自 Java annotation、Spring context.annotation 与 Spring core.type。将 `@EnableCommon` 放在工程配置类上后，这组配置才会被导入。不要写不存在的全限定类名。

<a id="s06"></a>

## 6. 自动配置的发现与条件

`@SpringBootApplication` 中的关键组合：

| 组成 | 主要作用 |
| --- | --- |
| `@SpringBootConfiguration` | 表明应用配置类，本质上基于 Configuration |
| `@ComponentScan` | 发现应用自己的组件 |
| `@EnableAutoConfiguration` | 开启候选自动配置的导入与筛选 |

Boot 3 中，自动配置库在资源文件 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中逐行列出候选类；不是扫描所有 jar 中每一个类然后全部注册。旧版本课件提到的 `spring.factories` 是历史机制，不能照抄为 Boot 3 的新自动配置清单。参见 [创建自动配置](https://docs.spring.io/spring-boot/reference/features/developing-auto-configuration.html)。

| 条件注解 | 检查 |
| --- | --- |
| `@ConditionalOnClass` | 指定类是否在 classpath 中 |
| `@ConditionalOnMissingBean` | 容器尚无指定类型/名称的 bean |
| `@ConditionalOnProperty` | 指定配置项是否满足值等条件 |

条件可放类或方法；候选配置被发现后仍需判断条件。`@ConditionalOnMissingBean` 让使用者可通过自定义 bean 接管默认实现。条件与自动配置顺序相关，不适合在任意普通配置中随意假定整个容器已经注册完毕。

<a id="s07"></a>

## 7. 自定义 Starter：把 OSS 能力打包

课程需求：引入 `aliyun-oss-spring-boot-starter`、填写 OSS 配置后，即可注入 `AliyunOSSOperator`。

```text
aliyun-oss-spring-boot-starter       依赖入口
  └─ 依赖 aliyun-oss-spring-boot-autoconfigure
        ├─ OSS SDK / 操作工具
        ├─ Properties 配置绑定
        ├─ 自动配置类
        └─ META-INF/spring/...AutoConfiguration.imports
```

以下为**补充的最小组件设计**，展示注册机制；`AliyunOSSOperator` 采用构造器接收配置的版本。若已有课件工具用字段注入，应先按此契约改造，不能只复制配置类而保留不匹配构造器。

```java
// com.example.oss.OssProperties
@ConfigurationProperties(prefix = "aliyun.oss")
public class OssProperties {
    private String endpoint;
    private String bucketName;
    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public String getBucketName() { return bucketName; }
    public void setBucketName(String bucketName) { this.bucketName = bucketName; }
}
```

```java
// com.example.oss.OssAutoConfiguration
@AutoConfiguration
@EnableConfigurationProperties(OssProperties.class)
@ConditionalOnClass(AliyunOSSOperator.class)
public class OssAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean(AliyunOSSOperator.class)
    public AliyunOSSOperator aliyunOSSOperator(OssProperties properties) {
        return new AliyunOSSOperator(properties);
    }
}
```

这里 `AutoConfiguration`、`condition.*` 来自 `org.springframework.boot.autoconfigure`，配置绑定注解来自 `org.springframework.boot.context.properties`；`Bean` 来自 Spring context.annotation。`AliyunOSSOperator` 的上传、客户端关闭等实现复用项目已有工具并匹配构造器，不在原理章伪造 SDK 调用。

imports 资源文件的内容只有完整类名，一行一个：

```text
com.example.oss.OssAutoConfiguration
```

使用端配置（仅非密钥部分）：

```yaml
aliyun:
  oss:
    endpoint: ${OSS_ENDPOINT}
    bucket-name: ${OSS_BUCKET}
```

密钥应通过 SDK 支持的凭证链/环境配置提供，不能写入公开笔记。starter 模块的 POM 依赖 autoconfigure 模块；autoconfigure 模块声明其编译所需 Boot 自动配置库、SDK 等。与普通业务包组件扫描不同，库的自动配置类通常放在使用方默认扫描范围之外，通过 imports 导入。

### 7.1 验证思路

分别验证“只引入依赖”“提供配置”“自定义同类型 bean”三个场景。检查 bean 是否出现、参数是否绑定、默认实现是否退让；可结合 Boot 条件评估报告定位未匹配原因。不要以 jar 文件存在代替验证 bean 已注册。

<a id="s08"></a>

## 8. 课件对应与复习

| 页码 | 本文位置 |
| --- | --- |
| 1—7 | 配置来源与优先级 |
| 8—15 | 作用域、Lazy、第三方 Bean |
| 16—22 | 起步依赖与自动配置问题 |
| 23—29 | ComponentScan、Import、Enable |
| 30—35 | 注解组成、候选发现、条件 |
| 36—39 | 自定义 OSS starter |

自测：starter 与 autoconfigure 各负责什么？有候选类为何仍无 bean？prototype 注入 singleton 会每次换对象吗？Boot 3 自动配置清单放在哪里？
