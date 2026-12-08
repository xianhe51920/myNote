# Tlias 智能学习辅助系统

> 依据：第七章 Day07—Day10 四份后端实战课件。按部门管理、员工查询、新增与事务、文件上传、员工维护和统计的教学顺序组织。

本批课件实际展开的是部门管理、应用日志、多表关系与查询、员工分页和增删改查、事务、上传与配置、异常处理和员工统计。登录认证、班级与学员管理、完整操作日志管理只在系统总览中出现，本篇不把它们扩写成已完成的课程模块。事务中的独立操作日志示例与完整“日志管理”业务模块也应区分。

前置内容：[MyBatis 与 JDBC](../MyBatis/MyBatis.md)、[Web 基础知识](../web基础知识/web基础知识.md)、[MySQL](../MySql/MySQL.md)。

## 导航

| 课件 | 知识模块 |
| --- | --- |
| Day07 部门管理 | [开发规范与工程](#t01)、[部门 CRUD](#t02)、[联调与代理](#t03)、[日志技术](#t04) |
| Day08 员工管理 | [多表关系](#t05)、[多表查询与五道练习](#t06)、[员工模型与分页](#t07)、[条件查询与动态 SQL](#t08) |
| Day09 员工管理 | [新增员工与批量插入](#t09)、[事务与传播](#t10)、[文件上传、OSS 与配置](#t11) |
| Day10 员工管理 | [删除与修改员工](#t12)、[全局异常处理](#t13)、[报表统计](#t14) |
| 综合复习 | [接口、参数与方法速查](#t15) |

**代码约定：** 示例统一采用课件中的 `com.itheima` 包前缀，实体放 `pojo`、Mapper 放 `mapper`。与本地练习工程的包名不同时，需同步修改 Java 包、XML 的 `namespace`、结果类型和扫描位置。代码以标明所属文件的局部片段为主，同一方法的不同阶段是替换关系，不是全部一起粘贴。

**版本约定：** 课件明确出现 PageHelper starter `1.4.7`、独立 Logback 示例 `1.4.11` 等历史版本，但没有提供完整项目版本锁定文件。现有练习工程采用 Boot `4.0.8`、Java `21`，不能把课件中的旧 starter 直接视为兼容组合。版本匹配方法见 [MyBatis 工程准备](../MyBatis/MyBatis.md#m04)。以下代码未连接用户数据库或 OSS 实际运行。

<a id="t01"></a>

## 一、开发规范与工程准备

### 1.1 前后端分离

前后端分离是指前端项目和后端项目分别开发、构建与部署，通过接口交换数据。

开发过程：理解原型与需求，明确接口文档，前后端依据同一约定并行开发，各自测试后联调。

| 角色或材料 | 主要职责 |
| --- | --- |
| 页面原型、需求说明 | 定义用户操作、展示内容和业务规则 |
| 接口文档 | 定义路径、方法、参数、响应和异常约定 |
| 前端 | 页面展示、用户交互、调用接口 |
| 后端 | 业务处理、数据访问、响应接口数据 |

混合开发并非不能实现功能，但展示和业务代码混杂时分工、维护更困难。分离开发也不意味着双方可以各自随意改变接口。

### 1.2 REST 风格

REST 是一种架构风格，课程用“URL 标识资源、HTTP 方法表达操作”帮助理解。

| 请求 | 含义 |
| --- | --- |
| `GET /users/1` | 查询一个用户 |
| `GET /users` | 查询用户集合 |
| `POST /users` | 新增用户 |
| `PUT /users` | 课程约定的用户修改入口 |
| `DELETE /users/1` | 删除用户 |

资源名通常使用名词复数，避免通过 `getUser`、`saveUser` 等路径词反复表达操作。课程仍存在 `DELETE /depts?id=8`、`PUT /depts` 等具体约定，应优先遵守实际接口文档，不能为了形式自行改变前端调用路径。

**补充说明：** REST 不等于“只允许这四种方法”。本课程用它们说明 CRUD；HTTP 方法、状态码和资源语义还需与实际接口设计相配合。

### 1.3 Apifox 的作用

课件介绍 Apifox 用于接口文档管理、请求调试、Mock 和测试。前端尚未接上真实后端时可按约定使用 Mock；后端可以独立发送不同方法的请求检查接口。

接口调试至少确认：方法、URL、查询参数或请求体、请求头、响应体以及实际数据库变化。浏览器地址栏通常发出 GET，POST、PUT、DELETE 可以通过接口工具或程序请求，并非浏览器本身无法发出这些方法。

### 1.4 工程与三层架构

课件要求准备 Web、MyBatis、MySQL 驱动和 Lombok 依赖，建立 `dept` 表，配置数据源，并创建分层代码。

```text
com.itheima
├─ TliasApplication
├─ controller       DeptController、EmpController、UploadController
├─ service          DeptService、EmpService
│  └─ impl          DeptServiceImpl、EmpServiceImpl
├─ mapper           DeptMapper、EmpMapper、EmpExprMapper
├─ pojo             Dept、Emp、EmpExpr、Result 等
└─ exception        GlobalExceptionHandler（后续增加）
```

Controller 接收请求、绑定参数和封装响应；Service 组织业务步骤和事务；Mapper 定义数据库访问。不要让 Controller 直接负责拼接 SQL 或把业务事务拆散到各个接口方法。

### 1.5 统一响应 Result

课件统一约定：`code = 1` 表示业务成功，`code = 0` 表示业务失败，`msg` 是说明，`data` 是业务数据。

```json
{
  "code": 1,
  "msg": "success",
  "data": null
}
```

`pojo/Result.java` 的整理补全示例，补齐课件代码调用的静态工厂方法：

```java
package com.itheima.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result {
    private Integer code;
    private String msg;
    private Object data;

    public static Result success() {
        return new Result(1, "success", null);
    }

    public static Result success(Object data) {
        return new Result(1, "success", data);
    }

    public static Result error(String msg) {
        return new Result(0, msg, null);
    }
}
```

`code` 是响应 JSON 内的业务码，与 HTTP 状态码不是同一层。不能因为 `code = 0` 就推断网络响应一定为 HTTP 500。

### 1.6 公共配置

`application.yml` 片段：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/tlias
    driver-class-name: com.mysql.cj.jdbc.Driver
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

mybatis:
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```

`tlias` 是本篇统一使用的示例数据库名；运行时以实际数据库为准。SQL 日志适合学习排查，应用日志另见第四节。

<a id="t02"></a>

## 二、部门管理：查询、删除、新增与修改

### 2.1 部门表与实体

课件字段整理：

```sql
CREATE TABLE dept (
    id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    name VARCHAR(10) NOT NULL UNIQUE COMMENT '部门名称',
    create_time DATETIME COMMENT '创建时间',
    update_time DATETIME COMMENT '修改时间'
) COMMENT '部门表';
```

`pojo/Dept.java`：

```java
package com.itheima.pojo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Dept {
    private Integer id;
    private String name;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
```

### 2.2 接口与参数位置

| 功能 | 方法与路径 | 主要参数 | `data` 内容 |
| --- | --- | --- | --- |
| 部门列表 | `GET /depts` | 无 | 部门数组 |
| 删除部门 | `DELETE /depts?id=8` | 查询参数 `id` | `null` |
| 新增部门 | `POST /depts` | JSON：`{"name":"教研部"}` | `null` |
| 查询回显 | `GET /depts/1` | 路径参数 `id` | 一个部门对象 |
| 修改部门 | `PUT /depts` | JSON：`{"id":1,"name":"教研部"}` | `null` |

POST、PUT 的 JSON 请求体使用 `Content-Type: application/json`。

### 2.3 参数绑定的四种情况

课件在删除、新增和修改中逐步引入参数绑定。

| 参数形态 | 示例 | 接收方式 |
| --- | --- | --- |
| 查询参数 | `/depts?id=8` | `@RequestParam("id") Integer id` |
| 同名简单参数 | `/depts?id=8` | `Integer id`，依赖参数名能被解析 |
| 路径参数 | `/depts/8` | `@PathVariable("id") Integer id` |
| JSON 请求体 | `{"name":"教研部"}` | `@RequestBody Dept dept` |

原始 Servlet 方式：

```java
// Controller 方法内部片段：request 为 HttpServletRequest。
String idText = request.getParameter("id");
int id = Integer.parseInt(idText);
```

这种方式需要手工取值与转换；Spring 参数绑定能减少重复代码。Boot 3/4 的 Servlet 类型属于 `jakarta.servlet`，不要混用旧工程的 `javax.servlet` 包。

`@RequestParam` 默认 `required = true`，可选参数可使用 `required = false`，或通过 `defaultValue` 设置默认值。本篇对 ID 显式写参数名，以减少对编译参数名保留的依赖。

路径也可以有多个参数，如 `/depts/{id}/{status}`，接收时分别使用同名的 `@PathVariable`。它用于讲解路径绑定，不表示本批课件已实现一个部门状态接口。

### 2.4 Controller 整理实现

`controller/DeptController.java`，使用类级公共路径，等价于课件各方法反复写 `/depts`：

```java
package com.itheima.controller;

import com.itheima.pojo.Dept;
import com.itheima.pojo.Result;
import com.itheima.service.DeptService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/depts")
public class DeptController {
    @Autowired
    private DeptService deptService;

    @GetMapping
    public Result findAll() {
        return Result.success(deptService.findAll());
    }

    @DeleteMapping
    public Result delete(@RequestParam("id") Integer id) {
        log.info("删除部门，id={}", id);
        deptService.delete(id);
        return Result.success();
    }

    @PostMapping
    public Result add(@RequestBody Dept dept) {
        deptService.add(dept);
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result getInfo(@PathVariable("id") Integer id) {
        return Result.success(deptService.getInfo(id));
    }

    @PutMapping
    public Result update(@RequestBody Dept dept) {
        deptService.update(dept);
        return Result.success();
    }
}
```

完整路径由类级路径与方法路径组合，例如 `/depts` 加 `/{id}` 得到 `/depts/{id}`。课件路径参数示例一处形参为 `deptId`，却向 Service 传入未定义的 `id`，这里统一修正为 `id`。

### 2.5 Service 整理实现

`service/DeptService.java`：

```java
package com.itheima.service;

import com.itheima.pojo.Dept;
import java.util.List;

public interface DeptService {
    List<Dept> findAll();
    void delete(Integer id);
    void add(Dept dept);
    Dept getInfo(Integer id);
    void update(Dept dept);
}
```

`service/impl/DeptServiceImpl.java`：

```java
package com.itheima.service.impl;

import com.itheima.mapper.DeptMapper;
import com.itheima.pojo.Dept;
import com.itheima.service.DeptService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DeptServiceImpl implements DeptService {
    @Autowired
    private DeptMapper deptMapper;

    @Override
    public List<Dept> findAll() {
        return deptMapper.findAll();
    }

    @Override
    public void delete(Integer id) {
        deptMapper.delete(id);
    }

    @Override
    public void add(Dept dept) {
        LocalDateTime now = LocalDateTime.now();
        dept.setCreateTime(now);
        dept.setUpdateTime(now);
        deptMapper.add(dept);
    }

    @Override
    public Dept getInfo(Integer id) {
        return deptMapper.getById(id);
    }

    @Override
    public void update(Dept dept) {
        dept.setUpdateTime(LocalDateTime.now());
        deptMapper.update(dept);
    }
}
```

新增时初始化两个时间，修改时只更新 `updateTime`，不覆盖原创建时间。这里把新增时的两次取时合为一次，避免同一操作出现不必要的细微时间差。

### 2.6 Mapper 整理实现

`mapper/DeptMapper.java`：

```java
package com.itheima.mapper;

import com.itheima.pojo.Dept;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface DeptMapper {
    @Select("select id,name,create_time,update_time from dept "
            + "order by update_time desc")
    List<Dept> findAll();

    @Delete("delete from dept where id = #{id}")
    void delete(@Param("id") Integer id);

    @Insert("insert into dept(name,create_time,update_time) "
            + "values(#{name},#{createTime},#{updateTime})")
    void add(Dept dept);

    @Select("select id,name,create_time,update_time from dept where id=#{id}")
    Dept getById(@Param("id") Integer id);

    @Update("update dept set name=#{name},update_time=#{updateTime} "
            + "where id=#{id}")
    void update(Dept dept);
}
```

这组代码对应课件基础 CRUD；例如“部门不存在”“部门还有员工能否删除”“名称长度与唯一性如何校验”等，需要额外业务规则，不能只看到删除 SQL 就认为全部边界已处理。

### 2.7 字段名不一致时的三种映射方式

`create_time` 与 `createTime` 不同，常见处理方式如下。

**方式一：SQL 起别名。**

```sql
SELECT id, name, create_time AS createTime, update_time AS updateTime
FROM dept
ORDER BY update_time DESC;
```

**方式二：显式注解映射。** 以下注解放在对应查询方法上：

```java
@Results({
    @Result(column = "create_time", property = "createTime"),
    @Result(column = "update_time", property = "updateTime")
})
```

**方式三：开启下划线转驼峰。**

```yaml
mybatis:
  configuration:
    map-underscore-to-camel-case: true
```

第三种适合 `xxx_abc` 与 `xxxAbc` 的对应关系，不会把任意两个语义相似的名字自动关联。嵌套工作经历集合还需要后文的 `resultMap`。

<a id="t03"></a>

## 三、前后端联调与 Nginx 反向代理

### 3.1 请求如何到达后端

课件前端静态工程由 Nginx 在 `90` 端口提供服务，后端 Tomcat 在 `8080` 端口处理接口。

<img src="assets/Tlias-01-接口代理与分层.svg" alt="浏览器经Nginx去掉api前缀后访问后端三层架构" style="width:100%;max-width:1000px;display:block;margin:0 auto;"/>

```text
浏览器请求：http://localhost:90/api/depts
代理转发到：http://localhost:8080/depts
```

同一浏览器请求先到代理服务器，由代理转给后端。负载均衡是反向代理可以提供的能力；下面只配置一个后端，不会因此自动形成多节点负载均衡。

### 3.2 课程代理配置

`nginx.conf` 内 `server` 上下文的局部配置：

```nginx
server {
    listen 90;

    location ^~ /api/ {
        rewrite ^/api/(.*)$ /$1 break;
        proxy_pass http://localhost:8080;
    }
}
```

| 配置 | 含义 |
| --- | --- |
| `listen 90` | 监听前端入口端口 |
| `location ^~ /api/` | 按 `/api/` 前缀匹配；该前缀是最长匹配项时跳过正则 location 检查 |
| `rewrite ^/api/(.*)$ /$1 break` | 移除 `/api/` 前缀，并继续使用当前 location 的后续处理 |
| `proxy_pass` | 转发给后端地址 |

**订正：** 课件称 `^~` 为“精确匹配”，应为前缀匹配修饰。精确匹配使用 `=`。参见 [Nginx location 官方说明](https://nginx.org/en/docs/http/ngx_http_core_module.html#location)。

### 3.3 联调检查顺序

1. 先直接请求 `http://localhost:8080/depts`，确认后端与数据库链路。
2. 再请求 `http://localhost:90/api/depts`，确认代理重写和转发。
3. 最后检查页面使用的响应字段、请求方法及请求体是否与接口文档一致。

课件要求把前端包解压到无中文、无空格的路径，是课程启动环境的操作建议。若返回 404，先看最终请求路径；若代理返回 502，先检查后端是否在预期端口运行。

<a id="t04"></a>

## 四、日志技术

### 4.1 日志门面与实现

日志记录程序运行状态、关键事件与异常，便于追踪数据、分析性能、排查问题和监控系统。

| 名称 | 角色 |
| --- | --- |
| JUL | Java 自带的日志体系 |
| Log4j、Logback | 日志实现或框架 |
| SLF4J | 日志门面，提供应用调用的统一接口 |

应用面向 SLF4J 写日志，再由配置的实现输出。课件采用 Logback；不需要为了输出一条日志同时引入多种互相冲突的实现。

### 4.2 定义 Logger 与 Lombok 简写

```java
// 类内部片段，Logger 来自 org.slf4j。
private static final org.slf4j.Logger log =
        org.slf4j.LoggerFactory.getLogger(DeptController.class);

// 方法内部片段。
log.info("删除部门，id={}", id);
```

使用 Lombok 的 `@Slf4j` 可以生成 `log` 字段。`{}` 是日志参数占位符，不同于 SQL 占位符。出现异常时把异常对象作为最后一个参数传给 Logger，以保留堆栈。

课件独立日志演示使用 `logback-classic:1.4.11`；Spring Boot 默认日志依赖通常已由 starter 传递并管理版本，不应为了跟随演示再随意覆盖。

课件求和循环一处使用 `i <= nums.length`，会访问越界；若用于正常求和，应改为 `i < nums.length`。若刻意演示错误日志，应说明这是故障注入。

### 4.3 输出位置与配置

课件介绍 `ConsoleAppender`、`RollingFileAppender` 和根日志开关。以下是补齐编码器和滚动策略的学习示例，放在 `resources/logback.xml`；文件路径以项目工作目录为基准。

```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss} %-5level [%thread] %logger - %msg%n</pattern>
        </encoder>
    </appender>
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/tlias.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>logs/tlias.%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>7</maxHistory>
        </rollingPolicy>
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss} %-5level %logger - %msg%n</pattern>
        </encoder>
    </appender>
    <root level="INFO">
        <appender-ref ref="STDOUT"/>
        <appender-ref ref="FILE"/>
    </root>
</configuration>
```

### 4.4 日志级别

由低到高：`TRACE`、`DEBUG`、`INFO`、`WARN`、`ERROR`。日志记录器的有效级别控制哪些日志事件可以输出，具体 appender 还可以有额外过滤。

| 级别 | 典型用途 |
| --- | --- |
| TRACE | 更细粒度的执行轨迹 |
| DEBUG | 调试信息 |
| INFO | 正常运行的关键事件 |
| WARN | 值得关注但尚可处理的问题 |
| ERROR | 错误、失败及异常 |

根级别为 `INFO` 时，未被单独设置级别的记录器通常不会输出 DEBUG、TRACE；`ALL` 与 `OFF` 分别可用于完全放开和关闭。业务日志只记录必要字段，避免像演示代码那样不加区分地输出整个含密码的员工对象。

<a id="t05"></a>

## 五、多表关系与数据完整性

### 5.1 一对多：部门与员工

一个部门可以有多名员工，一个员工在本例中关联一个部门。在“多”的一方保存关联列：`emp.dept_id` 指向 `dept.id`。

部门名称放在部门表中，员工表保存部门 ID。否则部门改名时需要修改大量重复名称，容易出现不一致。

### 5.2 物理外键与逻辑关联

只有 `dept_id` 列并不等于数据库已经强制检查关系。物理外键通过 `FOREIGN KEY` 约束关联值。

```sql
-- 仅演示添加约束：现有数据、字段类型与索引需满足外键要求。
ALTER TABLE emp
ADD CONSTRAINT fk_emp_dept
FOREIGN KEY (dept_id) REFERENCES dept(id);
```

建表时也可以写入对应的 `CONSTRAINT ... FOREIGN KEY ... REFERENCES ...` 子句。

| 方式 | 谁负责检查关系 | 注意事项 |
| --- | --- | --- |
| 物理外键 | 数据库约束 | 需要考虑删除策略、索引、事务和部署架构 |
| 逻辑关联 | 业务代码与配套机制 | 不会自动检查合法性，需要应用实现并发与一致性控制 |

课件选择逻辑关联作为项目方案。它是课程的设计选择，不能扩展成“所有项目都不应使用外键”。外键也不是必然导致死锁或只能存在于所有架构的单节点环境；是否支持跨分片关系等取决于数据库产品和部署方式。

例如删除仍有员工的部门，应明确拒绝删除、重新分配或其他处理策略。仅把物理外键删掉不会自动解决悬空部门 ID。

### 5.3 一对一：用户与身份资料

课程示例将用户基本信息和身份资料拆到两张表，在其中一方保存关联 ID，并加唯一约束。

```sql
-- 补充示例：仅展示关联字段与约束。
CREATE TABLE tb_user_card (
    id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    user_id INT UNSIGNED NOT NULL UNIQUE,
    id_number VARCHAR(30),
    CONSTRAINT fk_card_user FOREIGN KEY (user_id) REFERENCES tb_user(id)
);
```

前提是 `tb_user(id)` 已存在且类型匹配。`UNIQUE` 限制一个用户至多对应一条资料；若没有唯一约束，仅增加关联列通常仍是一对多。课件一对一小结省略了这点，复习时应补全。

这并不自动保证每个用户都必须拥有资料记录；“至多一条”和“每个都有一条”是不同约束。

### 5.4 多对多：学生与课程

一个学生可选多门课，一门课可被多个学生选择，需要中间表记录关联。

```sql
-- 补充示例：逻辑关联形式，student_id、course_id 对应两方主键。
CREATE TABLE tb_student_course (
    id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    student_id INT UNSIGNED NOT NULL,
    course_id INT UNSIGNED NOT NULL,
    UNIQUE KEY uk_student_course (student_id, course_id)
);
```

组合唯一约束用来避免同一学生重复选同一门课，是对课件关联示意的补充。中间表也可以增加成绩、选课时间等真实业务需要的属性。

### 5.5 员工模块的设计过程

先从页面原型和需求找出对象，再确定对象关系，最后整理字段及约束。本课程涉及：部门 `dept`、员工 `emp`、工作经历 `emp_expr`。员工与工作经历是一对多关系；工作经历中的 `emp_id` 关联员工 ID。

<img src="assets/Tlias-02-部门员工与工作经历.svg" alt="部门到员工、员工到工作经历均为一对多，子表通过关联ID指向父表" style="width:100%;max-width:1000px;display:block;margin:0 auto;"/>

<a id="t06"></a>

## 六、多表查询与五道 SQL 练习

### 6.1 笛卡尔积与连接条件

两张表分别有 `m`、`n` 行，直接列举所有组合可得到 `m × n` 行。业务查询需要通过连接条件筛出有效关系，例如 `e.dept_id = d.id`。

```sql
-- 隐式内连接
SELECT e.id, e.name, d.name AS deptName
FROM emp e, dept d
WHERE e.dept_id = d.id;

-- 显式内连接
SELECT e.id, e.name, d.name AS deptName
FROM emp e
INNER JOIN dept d ON e.dept_id = d.id;
```

表一旦定义别名，后续引用该表字段就应使用别名。多个表存在同名列时，明确写 `e.id`、`d.id`，避免歧义。

### 6.2 内连接与外连接

| 类型 | 保留的数据 |
| --- | --- |
| 内连接 | 满足连接条件的行组合 |
| 左外连接 | 左表所有行，右表不匹配时补 `NULL` |
| 右外连接 | 右表所有行，左表不匹配时补 `NULL` |

```sql
-- 即使没有匹配部门，也保留员工。
SELECT e.id, e.name, d.name AS deptName
FROM emp e
LEFT JOIN dept d ON e.dept_id = d.id;

-- 与交换表顺序后的左连接对应。
SELECT e.id, e.name, d.name AS deptName
FROM dept d
RIGHT JOIN emp e ON e.dept_id = d.id;
```

课件以集合交集图辅助理解内连接；SQL 实际处理的是行组合，匹配关系为一对多时可产生多行，不应机械当作数学集合求交。

**补充说明：** 左连接后若在 `WHERE` 中要求右表字段满足某条件，可能排除补出的 `NULL` 行；条件放在 `ON` 还是 `WHERE` 会影响结果。

### 6.3 子查询

子查询是在一条 SQL 中嵌套另一条 `SELECT`，要先拆分业务需求，确定内层返回的形状。

| 分类 | 结果形状 | 常见用法 |
| --- | --- | --- |
| 标量 | 单行单列 | 与平均值、某个部门 ID 比较 |
| 列 | 一列多行 | `IN` 等集合条件 |
| 行 | 一行多列 | 行值比较 |
| 表 | 多行多列 | 放入 `FROM` 后作为派生表 |

以下为补充语法示例，依赖员工表已有相应数据：

```sql
-- 标量：低于公司平均薪资。
SELECT * FROM emp WHERE salary < (SELECT AVG(salary) FROM emp);

-- 列：属于指定名称范围内部门的员工。
SELECT * FROM emp
WHERE dept_id IN (SELECT id FROM dept WHERE name IN ('教研部', '学工部'));

-- 行：匹配指定员工的部门和职位，id 是唯一条件。
SELECT * FROM emp
WHERE (dept_id, job) = (SELECT dept_id, job FROM emp WHERE id = 1);

-- 表：先汇总各部门人数，再与部门名称关联。
SELECT d.name, s.total
FROM dept d
JOIN (SELECT dept_id, COUNT(*) AS total FROM emp GROUP BY dept_id) s
  ON s.dept_id = d.id;
```

与标量或行进行等号比较的子查询不能返回多行；可能返回多项时需要根据需求改用 `IN`、连接等方式。

### 6.4 课件练习一：教研部男性员工

**题目：** 查询“教研部”的男性员工，且在 `2011-05-01` 之后入职。

```sql
SELECT e.*
FROM emp e
JOIN dept d ON e.dept_id = d.id
WHERE d.name = '教研部'
  AND e.gender = 1
  AND e.entry_date > '2011-05-01';
```

“之后”按严格大于处理；若实际业务包含当天，应明确改为 `>=`。

### 6.5 课件练习二：低于公司平均薪资的男性员工

```sql
SELECT e.*
FROM emp e
WHERE e.gender = 1
  AND e.salary < (SELECT AVG(salary) FROM emp);
```

子查询先得到全公司平均薪资，不能误加男性过滤而变成“男性平均薪资”。`AVG` 不计入 `NULL` 薪资。

### 6.6 课件练习三：人数超过 10 的部门名称

```sql
SELECT d.id, d.name
FROM dept d
JOIN emp e ON e.dept_id = d.id
GROUP BY d.id, d.name
HAVING COUNT(*) > 10;
```

先按部门分组，再用 `HAVING` 过滤分组人数；人数条件不是对单行员工使用 `WHERE`。

### 6.7 课件练习四：教研部入职与薪资条件

**题目：** 查询 `2010-05-01` 后入职、薪资高于 `10000` 的教研部员工，按薪资倒序排列。

```sql
SELECT e.*
FROM emp e
JOIN dept d ON e.dept_id = d.id
WHERE d.name = '教研部'
  AND e.entry_date > '2010-05-01'
  AND e.salary > 10000
ORDER BY e.salary DESC;
```

### 6.8 课件练习五：低于本部门平均薪资

```sql
SELECT e.*
FROM emp e
WHERE e.salary < (
    SELECT AVG(e2.salary)
    FROM emp e2
    WHERE e2.dept_id = e.dept_id
);
```

这是相关子查询，内层使用当前外层员工的部门 ID。无部门的员工不会按普通等号自动组成一个“空部门”；是否要统计这类员工需另行定义。

五道题的解答根据课件题意补齐，原课件该页仅给出需求，没有附完整 SQL 答案。

<a id="t07"></a>

## 七、员工模型与分页查询

### 7.1 emp、emp_expr 与实体

员工页面需要姓名、性别、头像、部门名称、职位、入职日期等信息；编辑时还需加载工作经历。部门名称来自 `dept`，不在 `emp` 中重复存一份。

下面是根据课件分散字段整理的学习用完整建表补充，未包含原课程全部初始化数据。`dept` 使用前文定义，表间采用课程的逻辑关联方式。

```sql
CREATE TABLE emp (
    id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(20) NOT NULL UNIQUE,
    password VARCHAR(32) NOT NULL DEFAULT '123456',
    name VARCHAR(10) NOT NULL,
    gender TINYINT UNSIGNED NOT NULL COMMENT '1男，2女',
    phone CHAR(11) NOT NULL UNIQUE,
    job TINYINT UNSIGNED COMMENT '1班主任，2讲师，3学工主管，4教研主管，5咨询师',
    salary INT UNSIGNED,
    image VARCHAR(255),
    entry_date DATE,
    dept_id INT UNSIGNED,
    create_time DATETIME,
    update_time DATETIME
) COMMENT '员工表';

CREATE TABLE emp_expr (
    id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    emp_id INT UNSIGNED NOT NULL,
    `begin` DATE,
    `end` DATE,
    company VARCHAR(100),
    job VARCHAR(100)
) COMMENT '工作经历表';
```

课件早期 DDL 中密码非空且未展示默认值，后续新增 SQL 却省略密码。如果表没有默认值，插入会失败。这里补充了演示默认值；后续保存方法还会显式补齐演示密码，避免只复制一端造成不一致。固定演示密码用于复现课程，不是生产认证方案。

`pojo/Emp.java`：

```java
package com.itheima.pojo;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Emp {
    private Integer id;
    private String username;
    private String password;
    private String name;
    private Integer gender;
    private String phone;
    private Integer job;
    private Integer salary;
    private String image;
    private LocalDate entryDate;
    private Integer deptId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String deptName;
    private List<EmpExpr> exprList;
}
```

`pojo/EmpExpr.java`：

```java
package com.itheima.pojo;

import lombok.Data;
import java.time.LocalDate;

@Data
public class EmpExpr {
    private Integer id;
    private Integer empId;
    private LocalDate begin;
    private LocalDate end;
    private String company;
    private String job;
}
```

`Emp.job` 是职位编码，`EmpExpr.job` 是工作经历中的职位文字，类型与含义不同。`deptName`、`exprList` 是查询或业务组合属性，不对应 `emp` 的普通列；SQL 不能直接把它们当作列插入。

### 7.2 分页参数与响应

请求示例：

```http
GET /emps?page=1&pageSize=10
```

- `page`：页码，课程从 `1` 开始。
- `pageSize`：每页记录数。
- 偏移量：`(page - 1) * pageSize`。
- 响应中的 `total`：符合条件的总记录数；`rows`：本页数据。

`501` 条记录、每页 `10` 条时有 `51` 页，最后一页只有 `1` 条。`rows.size()` 不能代替 `total`。

`pojo/PageResult.java`，课件分页结果类型的泛型整理版：

```java
package com.itheima.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {
    private Long total;
    private List<T> rows;
}
```

响应结构示意，不固定具体数据总量：

```json
{
  "code": 1,
  "msg": "success",
  "data": {
    "total": 0,
    "rows": []
  }
}
```

### 7.3 原始方式：count 加 limit

这是第一阶段实现，后面的 PageHelper 会替换其 Service 查询方式。

`EmpController` 方法片段，类级路径为 `@RequestMapping("/emps")`：

```java
@GetMapping
public Result page(
        @RequestParam(name = "page", defaultValue = "1") Integer page,
        @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
    return Result.success(empService.page(page, pageSize));
}
```

`EmpService` 声明 `PageResult<Emp> page(Integer page, Integer pageSize)`；`EmpServiceImpl` 内的方法片段：

```java
public PageResult<Emp> page(Integer page, Integer pageSize) {
    if (page == null || pageSize == null || page < 1 || pageSize < 1) {
        throw new IllegalArgumentException("分页参数必须为正整数");
    }
    Long total = empMapper.count();
    int start = Math.multiplyExact(page - 1, pageSize);
    List<Emp> rows = empMapper.listPage(start, pageSize);
    return new PageResult<>(total, rows);
}
```

`EmpMapper` 方法片段：

```java
@Select("select count(*) from emp")
Long count();

@Select("select e.*, d.name as deptName from emp e "
        + "left join dept d on e.dept_id=d.id "
        + "order by e.update_time desc, e.id desc limit #{start},#{pageSize}")
List<Emp> listPage(@Param("start") Integer start,
                   @Param("pageSize") Integer pageSize);
```

这里按员工计数。由于 `dept.id` 唯一且使用左连接，每名员工至多匹配一个部门，计数无需重复连部门表。若后续加上部门条件，count 与列表过滤条件要一致。

补充 ID 作为第二排序项，用于更新时间相同时保持较稳定的分页顺序。不能依赖数据库没有 `ORDER BY` 时的偶然返回顺序。

### 7.4 PageHelper 分页

PageHelper 是 MyBatis 分页插件。课程依赖片段：

```xml
<dependency>
    <groupId>com.github.pagehelper</groupId>
    <artifactId>pagehelper-spring-boot-starter</artifactId>
    <version>1.4.7</version>
</dependency>
```

这是课件版本，非当前 Boot 4 工程的兼容性承诺。实际接入应查阅 [PageHelper starter 官方项目](https://github.com/pagehelper-org/pagehelper-spring-boot)，选择适配 Boot 主版本的发布系列，并检查是否引入重复 MyBatis 依赖。

实现步骤：设置分页参数，立即执行目标 Mapper 查询，从分页结果中取得总数和数据。Mapper SQL 本身不再手写 `LIMIT`。

```java
// EmpMapper：第二阶段查询方法，和前面的 listPage 区分。
@Select("select e.*,d.name as deptName from emp e "
        + "left join dept d on e.dept_id=d.id "
        + "order by e.update_time desc,e.id desc")
List<Emp> list();
```

Service 第二阶段方法片段，需要 `com.github.pagehelper.PageHelper` 和 `com.github.pagehelper.Page`：

```java
public PageResult<Emp> page(Integer page, Integer pageSize) {
    if (page == null || pageSize == null || page < 1 || pageSize < 1) {
        throw new IllegalArgumentException("分页参数必须为正整数");
    }
    try {
        PageHelper.startPage(page, pageSize);
        List<Emp> rows = empMapper.list();
        Page<Emp> pageData = (Page<Emp>) rows;
        return new PageResult<>(pageData.getTotal(), pageData.getResult());
    } finally {
        PageHelper.clearPage();
    }
}
```

此转换成立的前提是查询已经被 PageHelper 拦截，返回的实际对象是 `Page<Emp>`。如果随意替换成普通 `ArrayList`，就不能强转。

插件通常生成总数查询及带分页限制的目标查询，具体 SQL 依插件版本和配置决定，不应固定理解成永远只有同一条 `count(0)`。

注意：

- `startPage` 后紧跟目标 MyBatis 查询，不能先调用另一条查询而让它消耗分页设置。
- Mapper 中不再重复写分页 `LIMIT`；课程建议 SQL 末尾不加分号，避免拼接和解析问题。
- 分页设置基于调用上下文，不能设置后不执行查询就遗留给后续操作。这里在 `finally` 中清理，是对课件示例的补充。
- 详细机制见 [PageHelper 使用说明](https://pagehelper.github.io/docs/howtouse/)。

<a id="t08"></a>

## 八、条件分页查询与动态 SQL

### 8.1 请求条件

```http
GET /emps?name=张&gender=1&begin=2007-09-01&end=2022-09-01&page=1&pageSize=10
```

按姓名模糊匹配、性别、入职日期区间过滤，再按更新时间排序并分页。日期参数使用 `yyyy-MM-dd`，不是任意日期文字都能自动转换。

课件最初分别声明六个参数，并用 `@DateTimeFormat(pattern = "yyyy-MM-dd")` 标注日期。参数较多后封装到查询对象，减少 Controller 方法签名长度。

### 8.2 查询对象与绑定

`pojo/EmpQueryParam.java`：

```java
package com.itheima.pojo;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@Data
public class EmpQueryParam {
    private Integer page = 1;
    private Integer pageSize = 10;
    private String name;
    private Integer gender;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate begin;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate end;
}
```

查询字符串中的参数按属性名绑定，无需 `@RequestBody`。该注解是 JSON 请求体等消息读取场景的用法，不要把所有对象参数都标成请求体。

`EmpController` 最终分页方法片段，替换前面的分页方法：

```java
@GetMapping
public Result page(EmpQueryParam query) {
    return Result.success(empService.page(query));
}
```

`EmpService` 相应改为 `PageResult<Emp> page(EmpQueryParam query)`。Service 最终分页片段：

```java
public PageResult<Emp> page(EmpQueryParam query) {
    if (query.getPage() == null || query.getPageSize() == null
            || query.getPage() < 1 || query.getPageSize() < 1) {
        throw new IllegalArgumentException("分页参数必须为正整数");
    }
    if (query.getBegin() != null && query.getEnd() != null
            && query.getBegin().isAfter(query.getEnd())) {
        throw new IllegalArgumentException("开始日期不能晚于结束日期");
    }
    try {
        PageHelper.startPage(query.getPage(), query.getPageSize());
        List<Emp> rows = empMapper.list(query);
        Page<Emp> pageData = (Page<Emp>) rows;
        return new PageResult<>(pageData.getTotal(), pageData.getResult());
    } finally {
        PageHelper.clearPage();
    }
}
```

参数边界检查是整理补充。异常响应如何统一处理，见第十三节。

### 8.3 if 与 where

动态 SQL 是随输入条件变化而构造的 SQL。若把每个条件都固定写在 `WHERE` 中，未输入的参数可能导致条件不符合预期。

- `<if test="...">`：条件成立才拼接内容。
- `<where>`：仅当内部产生有效内容时添加 `WHERE`，并处理开头多余的 `AND`、`OR`。

`EmpMapper.java` 的最终列表方法，替换前面的无参 `list()`：

```java
List<Emp> list(@Param("q") EmpQueryParam query);
```

`EmpMapper.xml` 的 `<mapper namespace="com.itheima.mapper.EmpMapper">` 内：

```xml
<select id="list" resultType="com.itheima.pojo.Emp">
    SELECT e.*, d.name AS deptName
    FROM emp e
    LEFT JOIN dept d ON e.dept_id = d.id
    <where>
        <if test="q.name != null and q.name != ''">
            AND e.name LIKE concat('%', #{q.name}, '%')
        </if>
        <if test="q.gender != null">
            AND e.gender = #{q.gender}
        </if>
        <if test="q.begin != null and q.end != null">
            AND e.entry_date BETWEEN #{q.begin} AND #{q.end}
        </if>
    </where>
    ORDER BY e.update_time DESC, e.id DESC
</select>
```

因为显式使用了 `@Param("q")`，XML 中相应添加 `q.` 前缀；课件直接传查询对象时使用不带前缀的属性，两种方式不要混在一起。

课程日期条件要求开始与结束同时非空才生效；仅传一端时该条件不加入。若业务需要支持单侧区间，可补充两个独立条件，但属于规则调整，不能悄悄更改。

无条件输入时，不会产生空的 `WHERE`。`LIKE concat('%', #{q.name}, '%')` 仍使用参数绑定；不是把 `%` 放到 `${}` 中拼接。

<a id="t09"></a>

## 九、新增员工与批量保存工作经历

### 9.1 业务步骤与请求结构

一次新增包含员工基本信息与零条或多条工作经历：先保存 `emp`，取得员工主键，再把该 ID 填入每条经历，最后批量写入 `emp_expr`。

```http
POST /emps
Content-Type: application/json
```

以下是按课件字段组织的补充请求示例：

```json
{
  "username": "zhouyu",
  "name": "周瑜",
  "gender": 1,
  "phone": "13000000001",
  "job": 2,
  "salary": 8000,
  "image": "https://example.com/avatar.jpg",
  "entryDate": "2023-11-01",
  "deptId": 1,
  "exprList": [
    {
      "begin": "2020-01-01",
      "end": "2022-01-01",
      "company": "某公司",
      "job": "开发工程师"
    }
  ]
}
```

客户端无需提供新员工的 `id`、经历的 `empId` 或服务器维护的创建时间。

### 9.2 Controller 与 Mapper

`EmpController` 内的方法片段：

```java
@PostMapping
public Result save(@RequestBody Emp emp) {
    empService.save(emp);
    return Result.success();
}
```

`EmpService` 声明 `void save(Emp emp)`。

`EmpMapper.java`：

```java
@Options(useGeneratedKeys = true, keyProperty = "id")
@Insert("insert into emp(username,password,name,gender,phone,job,salary,"
        + "image,entry_date,dept_id,create_time,update_time) "
        + "values(#{username},#{password},#{name},#{gender},#{phone},#{job},"
        + "#{salary},#{image},#{entryDate},#{deptId},#{createTime},#{updateTime})")
void insert(Emp emp);
```

`@Options` 的主键回填把数据库生成的 ID 放回传入对象的 `id` 属性。`insert` 方法返回的影响行数与生成 ID 是两件事，不能把它们混作同一个值。

为使密码非空约束与保存逻辑一致，此处补充密码列及取值；其他字段保持课程新增流程。

### 9.3 foreach 批量插入

`EmpExprMapper.java`：

```java
@Mapper
public interface EmpExprMapper {
    void insertBatch(@Param("exprList") List<EmpExpr> exprList);
}
```

`resources/com/itheima/mapper/EmpExprMapper.xml` 内部片段：

```xml
<insert id="insertBatch">
    INSERT INTO emp_expr (emp_id, `begin`, `end`, company, job)
    VALUES
    <foreach collection="exprList" item="expr" separator=",">
        (#{expr.empId}, #{expr.begin}, #{expr.end}, #{expr.company}, #{expr.job})
    </foreach>
</insert>
```

每次迭代拼一组值，各组之间用逗号隔开。这是构建一条多值 `INSERT`，不应直接等同于所有 JDBC 批执行模式。

| foreach 属性 | 含义 |
| --- | --- |
| `collection` | 被遍历的集合参数名称 |
| `item` | 当前元素的引用名称 |
| `separator` | 相邻元素片段的分隔符 |
| `open` | 遍历结果前添加的内容 |
| `close` | 遍历结果后添加的内容 |

空集合不能产生合法的多值插入 SQL，因此 Service 必须先判断。

### 9.4 Service 整理实现

`EmpServiceImpl` 中已注入 `EmpMapper`、`EmpExprMapper`，以下为方法片段：

```java
@Transactional(rollbackFor = Exception.class)
public void save(Emp emp) {
    LocalDateTime now = LocalDateTime.now();
    emp.setCreateTime(now);
    emp.setUpdateTime(now);
    if (emp.getPassword() == null || emp.getPassword().isBlank()) {
        emp.setPassword("123456"); // 课程演示用初始值。
    }
    empMapper.insert(emp);

    List<EmpExpr> exprList = emp.getExprList();
    if (exprList != null && !exprList.isEmpty()) {
        exprList.forEach(expr -> expr.setEmpId(emp.getId()));
        empExprMapper.insertBatch(exprList);
    }
}
```

方法需要 `java.time.LocalDateTime`、`java.util.List` 以及 `org.springframework.transaction.annotation.Transactional` 等 import。

事务保证两部分数据库写入同属一个业务单元；原因与注解边界见下一节。课件先展示不加事务时的部分成功现象，再演进到此实现。

<a id="t10"></a>

## 十、事务管理、回滚规则与传播行为

### 10.1 为什么新增员工需要事务

如果员工插入成功，而经历插入失败，数据库会留下不完整的业务结果。事务将相关操作组合成一个提交或回滚的工作单元。

课件用保存员工后执行 `int i = 1 / 0` 模拟后续失败。它是故障演示代码，不属于正常新增逻辑，不应保留到最终方法中。

```sql
-- 事务边界的语法示意，业务 SQL 在同一连接与事务中执行。
START TRANSACTION;
-- 执行员工和经历的相关 DML。
-- 全部成功时执行 COMMIT；发生需要回滚的失败时改为 ROLLBACK。
COMMIT;
```

也可用 `BEGIN` 开启事务。自动提交开启时，事务外的单条 DML 通常单独提交；显式事务中的多条语句则按所定义的边界提交或回滚。课程讨论以支持事务的表引擎为前提。

### 10.2 ACID

| 特性 | 含义 |
| --- | --- |
| 原子性 Atomicity | 一个事务中的操作作为整体提交或撤销 |
| 一致性 Consistency | 事务前后满足所要求的数据约束与业务不变量 |
| 隔离性 Isolation | 并发事务按隔离机制控制相互可见与干扰程度 |
| 持久性 Durability | 事务成功提交的修改应持久保存 |

**订正：** 课件将持久性写成“提交或回滚后改变永久保存”，容易误解。持久性主要强调成功提交的修改；回滚的目的正是撤销未提交的业务变更。隔离性也不意味着所有隔离级别都完全杜绝并发影响。

### 10.3 Spring 声明式事务

```java
@Transactional(rollbackFor = Exception.class)
public void save(Emp emp) {
    // 在事务中调用前文保存员工与经历的实现。
}
```

此代码块只展示注解位置，不是另一份替代前文实现的空方法。

- 注解可声明在方法、类、接口等位置，课程推荐业务实现方法；类级声明可给相关方法提供默认事务设置。
- 在常见代理模式下，需要经过 Spring 管理的代理调用。自己 `new` 出对象，或同类内部直接调用另一个注解方法，不能据此保证注解产生新的事务边界。
- Mapper 必须参与同一事务管理器和相应数据源；仅把多个不相关资源放进同一方法，不等于自动有跨资源原子性。

默认回滚规则是未被额外规则覆盖时对 `RuntimeException` 和 `Error` 回滚，受检异常通常不自动回滚。课件只提到 `RuntimeException`，这里补全 `Error`；`rollbackFor = Exception.class` 可扩展到受检异常。参见 [Spring 事务注解说明](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html)。

若在事务方法内捕获异常后直接正常返回，代理可能不知道业务已失败；需要正确继续抛出异常或明确处理回滚，不能把“有 try/catch”当成已保证事务一致性。

课件用于观察事务日志的 YAML：

```yaml
logging:
  level:
    org.springframework.jdbc.support.JdbcTransactionManager: debug
```

日志类别需要与实际事务管理器对应；没有看见该类别输出不代表一定没有事务。

### 10.4 传播行为

传播行为描述：已有事务的调用方再调用另一个事务方法时，被调用方如何参与事务。

| 传播行为 | 已有事务时 | 没有事务时 |
| --- | --- | --- |
| `REQUIRED`，默认 | 加入当前事务 | 新建事务 |
| `REQUIRES_NEW` | 挂起外层事务，使用新事务 | 新建事务 |
| `SUPPORTS` | 加入当前事务 | 非事务执行 |
| `NOT_SUPPORTED` | 挂起当前事务，非事务执行 | 非事务执行 |
| `MANDATORY` | 加入当前事务 | 抛出异常 |
| `NEVER` | 抛出异常 | 非事务执行 |

课件重点是 `REQUIRED` 与 `REQUIRES_NEW`。它们控制事务参与方式，不是决定代码要不要被调用，也不等于新开 Java 线程。

<img src="assets/Tlias-03-事务与独立日志.svg" alt="员工与经历共用业务事务，独立日志在新的事务中提交，外层失败时业务回滚" style="width:100%;max-width:1000px;display:block;margin:0 auto;"/>

### 10.5 无论新增成败都记录操作日志

课件需求：新增员工成功或失败，都保留一次日志。把日志写在与业务相同的事务中，业务回滚时日志也可能一并回滚。

将日志保存放到**另一个 Spring Bean** 的 `REQUIRES_NEW` 方法中，是课程用来演示独立事务的方案。以下是补齐课件省略部分的演示结构，不是完整操作审计模块。

```sql
-- 补充示例：与下方 EmpLog 属性对应。
CREATE TABLE emp_log (
    id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    operate_time DATETIME,
    info VARCHAR(255)
);
```

`EmpLog` 为包含 `id`、`LocalDateTime operateTime`、`String info` 的普通实体，提供构造方法或 setter。Mapper 方法片段：

```java
@Insert("insert into emp_log(operate_time,info) values(#{operateTime},#{info})")
void insert(EmpLog empLog);
```

`EmpLogService` 声明 `void record(String info)`；独立实现类：

```java
@Service
public class EmpLogServiceImpl implements EmpLogService {
    @Autowired
    private EmpLogMapper empLogMapper;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String info) {
        EmpLog row = new EmpLog();
        row.setOperateTime(LocalDateTime.now());
        row.setInfo(info);
        empLogMapper.insert(row);
    }
}
```

需导入 `org.springframework.transaction.annotation.Propagation`。业务保存方法在前文实现外包一层 `try/finally`，以记录结果：

```java
// EmpServiceImpl 的演进片段：需注入独立的 empLogService。
@Transactional(rollbackFor = Exception.class)
public void saveWithLog(Emp emp) {
    boolean completed = false;
    try {
        save(emp); // 调用本类第九节已有的保存实现；事务由外层方法提供。
        completed = true;
    } finally {
        try {
            empLogService.record("新增员工，username=" + emp.getUsername()
                    + "，业务步骤完成=" + completed);
        } catch (RuntimeException logError) {
            log.error("独立日志保存失败", logError);
        }
    }
}
```

该演进方法需要加入 `EmpService` 接口，并让 Controller 改为调用 `saveWithLog`，才能实际走到日志流程。同类调用 `save` 不会单独触发其事务代理，但此例的外层方法已开启业务事务；日志方法则必须经独立 Bean 的代理调用。

**边界说明：** 独立事务仍可能因数据库故障等原因失败，不能承诺绝对“必有日志”。`finally` 发生在外层代理真正提交前，因此“业务步骤完成”也不等于“外层数据库已经提交”。如果要求精确记录最终提交状态，需要另行设计提交后处理或可靠日志机制。这里保留课程的传播行为教学目的。

<a id="t11"></a>

## 十一、文件上传、OSS 与参数配置化

### 11.1 文件上传的前后端约定

浏览器把本地文件发送到服务端，服务端保存文件并返回后续访问所需信息。员工新增页面先上传头像取得地址，再把地址随员工 JSON 一起提交。

前端表单三要素：`method="post"`、`enctype="multipart/form-data"`、文件控件使用 `type="file"`。

```html
<form action="/upload" method="post" enctype="multipart/form-data">
  姓名：<input type="text" name="name">
  年龄：<input type="text" name="age">
  图像：<input type="file" name="file">
  <input type="submit" value="上传文件">
</form>
```

最初的接收方法片段：

```java
@PostMapping("/upload")
public Result receive(String name, Integer age,
        @RequestParam("file") MultipartFile file) {
    log.info("接收文件，大小={}", file.getSize());
    return Result.success();
}
```

需要导入 `org.springframework.web.multipart.MultipartFile`。此方法只接收，不表示已经保存。形参名不同于表单字段时显式指定名称，不要对整个 multipart 请求直接套用 JSON `@RequestBody`。

### 11.2 本地存储

| 方法 | 作用 |
| --- | --- |
| `getOriginalFilename()` | 获取客户端提供的原始文件名，可能为空或不可信 |
| `getSize()` | 获取文件大小 |
| `getBytes()` | 将内容读入字节数组 |
| `transferTo(...)` | 转存到指定目标 |

以下是本地存储阶段的替代方法，需在类中引入 `java.nio.file.Path`、`Files`、`UUID`、`IOException` 等类型。它与后面 OSS 版本占用同一路由，应二选一。

```java
@PostMapping("/upload")
public Result uploadLocal(@RequestParam("file") MultipartFile file)
        throws java.io.IOException {
    if (file.isEmpty()) {
        throw new IllegalArgumentException("文件不能为空");
    }
    java.nio.file.Path dir = java.nio.file.Path.of("D:/images");
    java.nio.file.Files.createDirectories(dir);
    String name = file.getOriginalFilename();
    String suffix = "";
    if (name != null && name.lastIndexOf('.') >= 0) {
        String candidate = name.substring(name.lastIndexOf('.'));
        if (candidate.matches("\\.[A-Za-z0-9]{1,10}")) {
            suffix = candidate;
        }
    }
    String objectName = java.util.UUID.randomUUID().toString() + suffix;
    file.transferTo(dir.resolve(objectName));
    return Result.success(objectName);
}
```

课件用 UUID 加扩展名减少重名；此处补充空文件、无扩展名和目录创建处理，并修正 `file` 形参却调用未定义 `image.transferTo(...)` 的笔误。

返回本地文件名不等于已经提供图片访问接口。本地路径不是浏览器 URL；需要另行配置静态资源映射或下载接口。课件也用磁盘容量、故障及访问问题引出分布式存储和云存储。

### 11.3 上传大小配置

课件说明其教学环境默认单文件上限为 `1MB`，可以显式调整：

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 100MB
```

前者限制单个文件，后者限制整个 multipart 请求。若请求经过 Nginx 等代理，也需要检查代理侧上限，不能只改后端配置。实际上传头像还应验证内容类型与业务允许格式，不能仅根据扩展名判断文件内容。

### 11.4 OSS 的概念与接入步骤

OSS：Object Storage Service，对象存储服务。`Bucket` 是存储空间，`Object` 是文件及相关元数据，object key 是对象在 Bucket 中的标识，不等于本地磁盘路径。

课程的接入流程：准备账号与服务，创建 Bucket，配置访问凭据，参考官方 SDK 示例，再集成上传接口。SDK 是 Software Development Kit，软件开发工具包，通常包括依赖与调用接口。

笔记整理只说明接入方法，不代表执行注册、充值、开通服务或上传操作。Endpoint、region、Bucket 必须属于实际使用的同一存储环境。

```mermaid
graph LR
    A[选择头像] --> B[上传接口]
    B --> C[OSS 保存对象]
    C --> D[返回文件地址]
    D --> E[提交员工 JSON]
    E --> F[emp 保存 image 地址]
```

### 11.5 从硬编码到 Value 注入

把 Endpoint、Bucket、region 等写死在 Java 中，不利于环境切换与复用。课件先引入 `@Value`：

```yaml
aliyun:
  oss:
    endpoint: ${OSS_ENDPOINT}
    bucket-name: ${OSS_BUCKET_NAME}
    region: ${OSS_REGION}
```

组件字段片段：

```java
@Value("${aliyun.oss.endpoint}")
private String endpoint;
@Value("${aliyun.oss.bucket-name}")
private String bucketName;
@Value("${aliyun.oss.region}")
private String region;
```

需要导入 `org.springframework.beans.factory.annotation.Value`。这是外部配置的注入，不是把访问密钥写进仓库；凭据由环境等外部机制提供。

### 11.6 ConfigurationProperties 批量绑定

多个相关属性可以按共同前缀绑定到对象，避免每个消费者重复声明字段。

`utils/AliyunOSSProperties.java`，位置可依工程结构调整：

```java
package com.itheima.utils;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "aliyun.oss")
public class AliyunOSSProperties {
    private String endpoint;
    private String bucketName;
    private String region;
}
```

消费者通过 `@Autowired` 注入该配置对象，然后使用 `getEndpoint()`、`getBucketName()`、`getRegion()`。

| 方式 | 适用情况 |
| --- | --- |
| `@Value` | 少量分散属性，按键逐一注入 |
| `@ConfigurationProperties` | 同一前缀的一组配置，需要统一管理或复用 |

绑定对象需要被注册为 Spring Bean。本例用 `@Component`；不要只有注解前缀而没有注册或扫描机制。

### 11.7 OSS 上传的补充实现

课件直接引用改造后的 `AliyunOSSOperator`，没有在这些页面完整给出 SDK 依赖与工具类。以下补充一个与课件 `upload(byte[], originalFilename)` 签名对应的实现，保持 V1 Java SDK 调用体系，使用 V4 签名；不是对未提供工具源码的逐字转写。

依赖示例使用官方示例支持的 SDK 版本，实际工程应按其依赖树核对；Java 9 以上环境还需留意官方列出的 JAXB 依赖。

```xml
<dependency>
    <groupId>com.aliyun.oss</groupId>
    <artifactId>aliyun-sdk-oss</artifactId>
    <version>3.17.4</version>
</dependency>
<!-- Java 9+：按 OSS V1 SDK 官方说明补充，不能只凭 Boot 已使用 Jakarta 就省略。 -->
<dependency>
    <groupId>javax.xml.bind</groupId>
    <artifactId>jaxb-api</artifactId>
    <version>2.3.1</version>
</dependency>
<dependency>
    <groupId>javax.activation</groupId>
    <artifactId>activation</artifactId>
    <version>1.1.1</version>
</dependency>
<dependency>
    <groupId>org.glassfish.jaxb</groupId>
    <artifactId>jaxb-runtime</artifactId>
    <version>2.3.3</version>
</dependency>
```

`utils/AliyunOSSOperator.java`：

```java
package com.itheima.utils;

import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.CredentialsProviderFactory;
import com.aliyun.oss.common.comm.SignVersion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.io.ByteArrayInputStream;
import java.util.UUID;

@Component
public class AliyunOSSOperator {
    @Autowired
    private AliyunOSSProperties properties;

    public String upload(byte[] content, String originalFilename) throws Exception {
        String suffix = "";
        if (originalFilename != null && originalFilename.lastIndexOf('.') >= 0) {
            String candidate = originalFilename.substring(originalFilename.lastIndexOf('.'));
            if (candidate.matches("\\.[A-Za-z0-9]{1,10}")) {
                suffix = candidate;
            }
        }
        String key = UUID.randomUUID().toString().replace("-", "") + suffix;
        ClientBuilderConfiguration config = new ClientBuilderConfiguration();
        config.setSignatureVersion(SignVersion.V4);
        OSS client = OSSClientBuilder.create()
                .endpoint(properties.getEndpoint())
                .region(properties.getRegion())
                .credentialsProvider(
                    CredentialsProviderFactory.newEnvironmentVariableCredentialsProvider())
                .clientConfiguration(config)
                .build();
        try (ByteArrayInputStream input = new ByteArrayInputStream(content)) {
            client.putObject(properties.getBucketName(), key, input);
            String host = properties.getEndpoint()
                    .replaceFirst("^https?://", "").replaceFirst("/$", "");
            return "https://" + properties.getBucketName() + "." + host + "/" + key;
        } finally {
            client.shutdown();
        }
    }
}
```

调用前配置 `OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET` 及 YAML 对应的三个环境变量。Endpoint 使用对应区域的 OSS 服务域名；上述 URL 组装不覆盖自定义域名或特殊网络地址的情况。

返回地址不会自动赋予匿名访问权限；私有对象应采用相应授权访问方式，不能因为上传成功就认为浏览器一定能直接读取。这里不要求将 Bucket 设为公开。

SDK、签名和 Java 环境条件参见 [OSS Java SDK V1 官方说明](https://help.aliyun.com/en/oss/developer-reference/oss-java-sdk/)。

### 11.8 接入 UploadController

以下为 OSS 阶段替换本地存储的 Controller 片段，类需使用 `@RestController`，不要同时保留前面相同路由的两个方法：

```java
@Autowired
private AliyunOSSOperator aliyunOSSOperator;

@PostMapping("/upload")
public Result upload(@RequestParam("file") MultipartFile file) throws Exception {
    if (file.isEmpty()) {
        throw new IllegalArgumentException("文件不能为空");
    }
    String url = aliyunOSSOperator.upload(
            file.getBytes(), file.getOriginalFilename());
    return Result.success(url);
}
```

课件通过 `getBytes()` 集成，适合受限大小的学习示例；大文件会占用额外内存，可以考虑流式上传。数据库保存员工失败时，已上传对象不会由普通数据库事务自动删除，这属于两种资源的边界。

<a id="t12"></a>

## 十二、删除与修改员工

### 12.1 批量删除的参数

单条删除可视为仅含一个 ID 的批量删除，课程统一接口：

```http
DELETE /emps?ids=1,2,3
```

两种接收方式：数组 `Integer[] ids`，或 `@RequestParam("ids") List<Integer> ids`。集合接收时显式声明参数名便于绑定。

`EmpController` 的最终删除方法片段：

```java
@DeleteMapping
public Result delete(@RequestParam("ids") List<Integer> ids) {
    empService.deleteByIds(ids);
    return Result.success();
}
```

### 12.2 批量删除的 Service 与 SQL

`EmpService` 声明 `void deleteByIds(List<Integer> ids)`。Service 实现片段：

```java
@Transactional(rollbackFor = Exception.class)
public void deleteByIds(List<Integer> ids) {
    if (ids == null || ids.isEmpty()) {
        throw new IllegalArgumentException("至少选择一名员工");
    }
    empExprMapper.deleteByEmpIds(ids);
    empMapper.deleteByIds(ids);
}
```

课件采用逻辑关联，先删员工再删经历；这里整理成先删经历再删员工，便于符合常见父子依赖顺序，两步仍必须在同一事务中。

Mapper 声明分别放入对应接口：

```java
// EmpMapper
void deleteByIds(@Param("ids") List<Integer> ids);

// EmpExprMapper
void deleteByEmpIds(@Param("empIds") List<Integer> empIds);
```

对应 XML 内部片段：

```xml
<!-- EmpMapper.xml -->
<delete id="deleteByIds">
    DELETE FROM emp WHERE id IN
    <foreach collection="ids" item="id" open="(" close=")" separator=",">
        #{id}
    </foreach>
</delete>
```

```xml
<!-- EmpExprMapper.xml -->
<delete id="deleteByEmpIds">
    DELETE FROM emp_expr WHERE emp_id IN
    <foreach collection="empIds" item="empId" open="(" close=")" separator=",">
        #{empId}
    </foreach>
</delete>
```

课件示意分析一处省略了 `FROM`，这里补全合法 SQL。空集合在进入 Mapper 前拦截，避免生成 `IN ()` 或不完整语句。

### 12.3 查询回显与一对多结果映射

编辑前使用 `GET /emps/{id}`，同时读取员工基本信息和工作经历。

Controller 方法片段：

```java
@GetMapping("/{id}")
public Result getInfo(@PathVariable("id") Integer id) {
    return Result.success(empService.getInfo(id));
}
```

`EmpService` 声明 `Emp getInfo(Integer id)`；Service 调用 `return empMapper.getById(id)`。Mapper 声明：

```java
Emp getById(@Param("id") Integer id);
```

一名员工关联多条经历时，SQL 返回多行员工信息，不能只按普通 `resultType` 将每一行当作完全独立的员工。`resultMap` 的主键映射和 `<collection>` 用于组成一个员工与经历集合。

<img src="assets/Tlias-04-一对多结果映射.svg" alt="SQL中两行相同员工配不同经历，通过id合并为一个Emp及exprList集合" style="width:100%;max-width:1000px;display:block;margin:0 auto;"/>

`EmpMapper.xml` 内的映射与查询，补全课件未逐项列出的手机、职位、薪资属性：

```xml
<resultMap id="empResultMap" type="com.itheima.pojo.Emp">
    <id column="id" property="id"/>
    <result column="username" property="username"/>
    <result column="password" property="password"/>
    <result column="name" property="name"/>
    <result column="gender" property="gender"/>
    <result column="phone" property="phone"/>
    <result column="job" property="job"/>
    <result column="salary" property="salary"/>
    <result column="image" property="image"/>
    <result column="entry_date" property="entryDate"/>
    <result column="dept_id" property="deptId"/>
    <result column="create_time" property="createTime"/>
    <result column="update_time" property="updateTime"/>
    <collection property="exprList" ofType="com.itheima.pojo.EmpExpr"
                notNullColumn="ee_id">
        <id column="ee_id" property="id"/>
        <result column="ee_empid" property="empId"/>
        <result column="ee_begin" property="begin"/>
        <result column="ee_end" property="end"/>
        <result column="ee_company" property="company"/>
        <result column="ee_job" property="job"/>
    </collection>
</resultMap>

<select id="getById" resultMap="empResultMap">
    SELECT e.*,
           ee.id AS ee_id,
           ee.emp_id AS ee_empid,
           ee.`begin` AS ee_begin,
           ee.`end` AS ee_end,
           ee.company AS ee_company,
           ee.job AS ee_job
    FROM emp e
    LEFT JOIN emp_expr ee ON e.id = ee.emp_id
    WHERE e.id = #{id}
</select>
```

别名解决员工与经历的同名列冲突，不能让两个 `id` 不加区分。`notNullColumn="ee_id"` 是补充约束，避免左连接未匹配经历时构造无实际 ID 的空经历对象。

| 属性或标签 | 含义 |
| --- | --- |
| 外层 `type` | 员工对象类型 |
| `property="exprList"` | 员工内接收经历集合的属性 |
| `ofType` | 集合元素类型 |
| `<id>` | 标识对象的主键映射，帮助识别并合并结果 |
| `resultMap` | 复杂或自定义结果关系 |
| `resultType` | 适合能直接对应的普通单行映射 |

同一个查询使用 `resultType` 或 `resultMap` 之一，不重复指定。示例沿用课程实体承载方式；实际响应不应直接暴露密码字段，可使用专门响应对象或序列化控制。

### 12.4 修改员工与经历的替换策略

```http
PUT /emps
Content-Type: application/json
```

JSON 包含员工 `id`、需要修改的基本字段，以及完整的 `exprList`。课件对经历使用“先删旧的，再插新的”，避免逐条判断新增、删除和修改。

Controller 方法片段：

```java
@PutMapping
public Result update(@RequestBody Emp emp) {
    empService.update(emp);
    return Result.success();
}
```

`EmpService` 声明 `void update(Emp emp)`。Service 片段：

```java
@Transactional(rollbackFor = Exception.class)
public void update(Emp emp) {
    if (emp.getId() == null) {
        throw new IllegalArgumentException("员工ID不能为空");
    }
    emp.setUpdateTime(LocalDateTime.now());
    int changed = empMapper.updateById(emp);
    if (changed == 0) {
        throw new IllegalArgumentException("员工不存在或未能更新");
    }
    empExprMapper.deleteByEmpIds(java.util.Collections.singletonList(emp.getId()));
    List<EmpExpr> exprList = emp.getExprList();
    if (exprList != null && !exprList.isEmpty()) {
        exprList.forEach(expr -> expr.setEmpId(emp.getId()));
        empExprMapper.insertBatch(exprList);
    }
}
```

`EmpMapper` 声明 `int updateById(Emp emp)`。返回影响行数与 ID 检查是整理补充，用于避免目标不存在时还继续插入孤立经历。

本方案把 `exprList` 当作完整替换集合，空集合或当前示例中的 `null` 都会清空已有经历。若“未提供该字段”应表示“不改经历”，必须改变判断与接口约定；不能把这种差异留给偶然的前端行为。

### 12.5 固定更新与动态 set

课件先用固定 `SET` 更新全部字段，随后通过 `<if>` 跳过未传字段，用 `<set>` 自动生成 `SET` 并去掉尾部逗号。

最终 XML 片段：

```xml
<update id="updateById">
    UPDATE emp
    <set>
        <if test="username != null and username != ''">
            username = #{username},
        </if>
        <if test="password != null and password != ''">
            password = #{password},
        </if>
        <if test="name != null and name != ''">name = #{name},</if>
        <if test="gender != null">gender = #{gender},</if>
        <if test="phone != null and phone != ''">phone = #{phone},</if>
        <if test="job != null">job = #{job},</if>
        <if test="salary != null">salary = #{salary},</if>
        <if test="image != null and image != ''">image = #{image},</if>
        <if test="entryDate != null">entry_date = #{entryDate},</if>
        <if test="deptId != null">dept_id = #{deptId},</if>
        <if test="updateTime != null">update_time = #{updateTime},</if>
    </set>
    WHERE id = #{id}
</update>
```

课件密码更新片段缺少 `=`，这里订正。Service 设置 `updateTime`，正常调用会产生至少一个更新项；若单独直接调用 Mapper，仍需保证不会生成空 `SET`。

动态跳过空值不等于支持所有更新语义：按此 SQL 传 `null` 不能把字段清空，空字符串也不会更新到某些列。需要“清空头像、取消部门”等功能时，应设计显式规则，不能声称当前代码已覆盖。

<a id="t13"></a>

## 十三、全局异常处理

### 13.1 异常的上抛路径

Mapper 的数据库异常可向上经过 Service、Controller，最终交给 Spring MVC 的异常解析机制。每个接口都重复写通用 `try/catch` 会使正常业务流程变得臃肿。

`@RestControllerAdvice` 提供控制器增强，并默认把返回对象作为响应体；`@ExceptionHandler` 指定处理的异常类型。

### 13.2 通用处理器

`exception/GlobalExceptionHandler.java`，在应用扫描包范围内：

```java
package com.itheima.exception;

import com.itheima.pojo.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(Exception.class)
    public Result handleException(Exception e) {
        log.error("请求处理失败", e);
        return Result.error("服务器异常，请稍后重试");
    }

    // 补充：给前文业务参数检查提供明确响应。
    @ExceptionHandler(IllegalArgumentException.class)
    public Result handleArgument(IllegalArgumentException e) {
        return Result.error(e.getMessage());
    }
}
```

第二个方法是对本篇补充参数检查的配套处理；通用异常仍保留后台堆栈，前端收到统一、可理解的说明，不直接返回 SQL、连接凭据或内部堆栈。

**补充说明：** 此示例统一的是 JSON 结构，没有单独设置 HTTP 状态码。控制器增强也不表示所有 Filter、后台线程和应用启动异常都会被它自动捕获。事务回滚应先在业务事务边界正确完成，不能靠“最后返回一个失败 JSON”替代。

<a id="t14"></a>

## 十四、员工职位与性别统计

### 14.1 从 SQL 结果到图表数据

后端负责按约定返回统计数据，前端负责柱形图、饼图等展示。职位列表与数量列表应保持同一顺序，不要分别排序。

本节把统计 Mapper 统一放在 `EmpMapper`；课件部分标签写 `ReportMapper`，而 Service 示例调用 `empMapper`，整理时统一命名以免代码对应不上。

### 14.2 职位统计 SQL

`EmpMapper.java` 声明：

```java
List<java.util.Map<String, Object>> countEmpJobData();
```

`EmpMapper.xml` 内：

```xml
<select id="countEmpJobData" resultType="java.util.Map">
    SELECT
        CASE
            WHEN job = 1 THEN '班主任'
            WHEN job = 2 THEN '讲师'
            WHEN job = 3 THEN '学工主管'
            WHEN job = 4 THEN '教研主管'
            WHEN job = 5 THEN '咨询师'
            ELSE '其他'
        END AS pos,
        COUNT(*) AS num
    FROM emp
    GROUP BY job
    ORDER BY num
</select>
```

课程按职位编码分组，再把编码显示为文字。若存在多个不同的未知编码，它们都显示“其他”，却仍是多个分组；需要合并“其他”时，应改按同一 `CASE` 结果分组。没有员工的职位不会自动出现人数 `0`，需要补齐时另行处理。

### 14.3 JobOption 与 Service

`pojo/JobOption.java`，把课件原始 `List` 补充为明确的泛型：

```java
package com.itheima.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JobOption {
    private List<String> jobList;
    private List<Long> dataList;
}
```

`ReportService` 声明 `JobOption getEmpJobData()`；`ReportServiceImpl` 方法片段：

```java
public JobOption getEmpJobData() {
    List<Map<String, Object>> rows = empMapper.countEmpJobData();
    List<String> jobList = rows.stream()
            .map(row -> (String) row.get("pos")).toList();
    List<Long> dataList = rows.stream()
            .map(row -> ((Number) row.get("num")).longValue()).toList();
    return new JobOption(jobList, dataList);
}
```

`Number.longValue()` 避免把驱动返回的数字类型一概强转成某种具体类型。`Stream.toList()` 要求 Java 16 及以上；较旧课程环境可用 `collect(Collectors.toList())`。

课件响应样例：

```json
{
  "code": 1,
  "msg": "success",
  "data": {
    "jobList": ["教研主管", "学工主管", "其他", "班主任", "咨询师", "讲师"],
    "dataList": [1, 1, 2, 6, 8, 13]
  }
}
```

这是课件示意数据，不代表用户当前数据库人数。相同人数的分组若没有第二排序条件，其顺序不能保证永远与截图一致。

### 14.4 性别统计

Mapper 声明：

```java
List<java.util.Map<String, Object>> countEmpGenderData();
```

XML 片段：

```xml
<select id="countEmpGenderData" resultType="java.util.Map">
    SELECT IF(gender = 1, '男', '女') AS name, COUNT(*) AS value
    FROM emp
    GROUP BY gender
</select>
```

此写法以课程数据只有 `1`、`2` 为前提；不应让未知性别编码被无条件解释成女。若业务允许其他编码，需要扩展 `CASE` 或校验。

`ReportService` 声明 `List<Map<String,Object>> getEmpGenderData()`，Service 方法：

```java
public List<Map<String, Object>> getEmpGenderData() {
    return empMapper.countEmpGenderData();
}
```

课程响应示意：

```json
{
  "code": 1,
  "msg": "success",
  "data": [
    {"name": "男性员工", "value": 5},
    {"name": "女性员工", "value": 6}
  ]
}
```

课件 SQL 使用“男、女”，示意 JSON 使用“男性员工、女性员工”。两者标签不一致，实际联调需统一；若要求与该 JSON 完全一致，把 SQL 标签同步改为对应文字。

### 14.5 报表 Controller

课件显示两个方法级路径 `/empJobData`、`/empGenderData`。以下补充统一的类级前缀 `/report`，实际前端联调以接口文档为准：

```java
@RestController
@RequestMapping("/report")
public class ReportController {
    @Autowired
    private ReportService reportService;

    @GetMapping("/empJobData")
    public Result getEmpJobData() {
        return Result.success(reportService.getEmpJobData());
    }

    @GetMapping("/empGenderData")
    public Result getEmpGenderData() {
        return Result.success(reportService.getEmpGenderData());
    }
}
```

### 14.6 CASE、IF 与 IFNULL

```sql
-- 条件形式。
CASE WHEN 条件1 THEN 结果1 WHEN 条件2 THEN 结果2 ELSE 其他结果 END

-- 等值匹配形式。
CASE 表达式 WHEN 值1 THEN 结果1 WHEN 值2 THEN 结果2 ELSE 其他结果 END

-- MySQL 函数。
IF(条件, 成立结果, 不成立结果)
IFNULL(表达式, 表达式为NULL时的替代值)
```

本块展示语法模板，不是可单独执行的 SQL。`IFNULL` 判断的是 `NULL`，不是所有空字符串、零值或“假值”。

<a id="t15"></a>

## 十五、接口、参数与方法速查

### 15.1 最终员工业务接口

前文按教学阶段替换代码后，`EmpService` 的主要签名可统一为下面这一组。对应实现类使用 `@Service` 并注入 `EmpMapper`、`EmpExprMapper`；Controller 使用 `@RestController`、`@RequestMapping("/emps")`，并注入 `EmpService`。

```java
package com.itheima.service;

import com.itheima.pojo.Emp;
import com.itheima.pojo.EmpQueryParam;
import com.itheima.pojo.PageResult;
import java.util.List;

public interface EmpService {
    PageResult<Emp> page(EmpQueryParam query);
    void save(Emp emp);
    void deleteByIds(List<Integer> ids);
    Emp getInfo(Integer id);
    void update(Emp emp);
}
```

独立日志属于可选演进；采用第十节方案时再增加 `saveWithLog(Emp emp)` 并切换调用入口，不需要为原始业务强制多建一个接口方法。最终条件分页方法替换无条件分页版本，不能把多个相同 `@GetMapping` 同时注册。

### 15.2 员工模块接口

| 功能 | 本篇请求约定 | 参数或结果要点 |
| --- | --- | --- |
| 条件分页 | `GET /emps` | 查询参数绑定 `EmpQueryParam`，返回 `total`、`rows` |
| 新增 | `POST /emps` | JSON 基本信息及 `exprList`，服务器回填员工 ID |
| 批量删除 | `DELETE /emps?ids=1,2,3` | 集合绑定，先检查非空，两张表事务删除 |
| 查询回显 | `GET /emps/{id}` | `resultMap` 组合员工与经历 |
| 修改 | `PUT /emps` | `id` 必须提供；经历按完整集合替换 |
| 文件上传 | `POST /upload` | multipart 字段 `file`，返回文件地址或本地阶段结果 |
| 职位统计 | `GET /report/empJobData` | `/report` 为本篇补充的公共前缀 |
| 性别统计 | `GET /report/empGenderData` | 统一标签与图表所需结构 |

### 15.3 注解与动态 SQL

| 名称 | 本课用途 |
| --- | --- |
| `@RequestMapping` | 公共或方法级请求路径 |
| `@GetMapping` 等 | 按 HTTP 方法映射请求 |
| `@RequestParam` | 查询参数、表单参数的名称、默认值与必填约定 |
| `@PathVariable` | 路径变量 |
| `@RequestBody` | JSON 等请求体转换 |
| `@DateTimeFormat` | 查询或表单中的日期参数格式 |
| `@Param` | Mapper 参数的显式名称 |
| `@Options(useGeneratedKeys=...)` | 新增后的生成主键回填 |
| `@Transactional` | 业务事务边界、回滚和传播 |
| `@RestControllerAdvice`、`@ExceptionHandler` | 控制器统一异常响应 |
| `@Value`、`@ConfigurationProperties` | 外部配置注入与分组绑定 |
| `<if>`、`<where>` | 可选查询条件及 WHERE 处理 |
| `<foreach>` | 多值插入、IN 集合等片段遍历 |
| `<set>` | 动态更新及尾部逗号处理 |
| `<resultMap>`、`<collection>` | 自定义字段与一对多结果组合 |

### 15.4 业务复习检查

- 能从请求说明参数在 URL、查询串、JSON 还是 multipart 中，而非仅记住注解名称。
- 能说明 Controller、Service、Mapper 分别负责什么，并沿一次请求追踪到 SQL 和响应。
- 能独立写出原始分页的偏移量与 count，再解释 PageHelper 为什么能省去这些代码。
- 能对照参数名称检查 `@Param` 与 XML，按输入组合推导动态 SQL。
- 能解释主键回填、空集合检查和多表事务分别解决什么问题。
- 能区分“SQL 返回多行”和“Java 一个对象包含多个子对象”，并检查列别名和主键映射。
- 能指出动态跳过空值、经历整表替换、独立日志和对象存储的实际边界。
- 能核对业务码与 HTTP 状态、统计标签与数据列表顺序，而非仅判断响应有没有返回。
