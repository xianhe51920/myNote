# JDBC 与 MyBatis

> 依据：黑马程序员第六章 `Day06. 后端Web基础(java操作数据库).pptx`。按 JDBC、MyBatis、Spring Boot 配置的顺序整理，重复讲解合并，必要订正在对应位置说明。

学习目标：理解 Java 如何访问数据库，能使用 JDBC 执行查询和更新，掌握 Spring Boot 集成 MyBatis、参数绑定、注解与 XML 映射，并理解连接池和配置文件的作用。

前置知识：[Maven 基础](../Maven基础/Maven基础.md)、[MySQL 与 SQL](../MySql/MySQL.md)、[Web 分层与依赖注入](../web基础知识/web基础知识.md)。

## 导航

- [一、Java 操作数据库的技术关系](#m01)
- [二、JDBC 入门与结果集](#m02)
- [三、预编译 SQL 与参数绑定](#m03)
- [四、Spring Boot 集成 MyBatis](#m04)
- [五、数据库连接池](#m05)
- [六、注解实现增删改查](#m06)
- [七、XML 映射](#m07)
- [八、Spring Boot 配置文件](#m08)
- [九、方法整理与易错点](#m09)

<a id="m01"></a>

## 一、Java 操作数据库的技术关系

| 技术 | 解决的问题 | 本章范围 |
| --- | --- | --- |
| JDBC | Java 访问关系型数据库的标准 API | 驱动、连接、SQL 执行、结果集与资源释放 |
| MyBatis | 简化持久层的 JDBC 操作与对象映射 | 本章主要框架 |
| MyBatis-Plus | 基于 MyBatis 提供进一步开发支持 | 课件仅展示技术名称，不展开用法 |
| JPA、Hibernate、Spring Data | 其他持久化技术或相关生态 | 本章仅作技术背景 |

JDBC 是接口规范，MySQL 等数据库厂商提供驱动实现。Java 程序面向 JDBC 编程，实际数据库通信由驱动完成。MyBatis 进一步封装 JDBC，并不替代数据库、SQL 或 JDBC 驱动。

```mermaid
graph LR
    A[Java 程序] --> B[MyBatis]
    B --> C[JDBC]
    C --> D[数据库驱动]
    D --> E[数据库]
```

直接使用 JDBC 适合学习底层步骤；在项目中，重复的连接处理、参数设置和结果转换通常由框架协助完成。

<a id="m02"></a>

## 二、JDBC 入门与结果集

### 2.1 核心对象与操作步骤

JDBC：Java Database Connectivity，Java 数据库连接。

| 对象 | 作用 |
| --- | --- |
| `DriverManager` | 根据连接 URL 和凭据获取数据库连接 |
| `Connection` | 一次数据库连接，可创建语句对象和控制事务 |
| `Statement` | 执行静态 SQL |
| `PreparedStatement` | 带参数绑定的 SQL 执行对象 |
| `ResultSet` | 保存查询结果，并通过游标逐行访问 |

基本步骤：准备驱动依赖与数据库表，获取连接，创建语句对象，执行 SQL，处理结果，释放资源。课件还展示了显式注册驱动的写法。

```xml
<!-- 独立 JDBC Maven 项目的 pom.xml：课件使用的驱动版本 -->
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <version>8.0.33</version>
</dependency>
```

以下整理示例统一使用 `web01.user`。课件部分页面也使用 `web.user`，运行时 URL 必须指向实际建表的数据库。

**补充示例：** 为便于复现查询与更新，给出与课件字段相对应的最小表结构。它是学习用建表语句，不是课件提供的完整数据初始化脚本。

```sql
CREATE TABLE user (
    id INT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(20) NOT NULL UNIQUE,
    password VARCHAR(32) NOT NULL,
    name VARCHAR(20) NOT NULL,
    age INT UNSIGNED
);

INSERT INTO user (username, password, name, age)
VALUES ('daqiao', '123456', '大乔', 18);
```

这里的密码是课程演示数据，账号查询用于说明参数绑定，不构成完整的登录认证设计。

### 2.2 执行更新语句

课件需求：把 `id = 1` 的用户年龄修改为 `25`。

下面是独立演示类 `JdbcUpdateDemo.java`。运行前需设置本地数据库的 `DB_USERNAME`、`DB_PASSWORD` 环境变量；`DB_URL` 可选。为补足异常情况下的资源释放，采用 `try-with-resources`。

```java
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class JdbcUpdateDemo {
    public static void main(String[] args) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        String url = System.getenv().getOrDefault(
                "DB_URL", "jdbc:mysql://localhost:3306/web01");

        try (Connection connection = DriverManager.getConnection(
                    url, System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"));
             Statement statement = connection.createStatement()) {
            int rows = statement.executeUpdate(
                    "update user set age = 25 where id = 1");
            System.out.println("影响行数：" + rows);
        }
    }
}
```

- `Class.forName` 对应课件的显式驱动注册步骤。现代 JDBC 驱动通常支持自动发现，但驱动依赖仍需存在。
- 课件在末尾手动 `close()`；这里的自动关闭保持相同业务目的，也能覆盖中途抛异常的路径。
- 预期作用是更新目标行；影响行数应结合实际数据判断，不能仅凭代码假定数据库一定有该记录。

### 2.3 查询数据与 ResultSet

课件需求：查询用户名为 `daqiao`、密码为 `123456` 的用户，并封装成 `User`。

```java
// User.java：本章后续 MyBatis 示例也使用这组属性。
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private Integer id;
    private String username;
    private String password;
    private String name;
    private Integer age;
}
```

`@Data` 等注解需要 Lombok 依赖和注解处理；也可以自己编写构造方法、getter 和 setter。独立 JDBC 工程若未加入 Lombok，应采用后一种方式或补充依赖。

以下是查询方法片段，放入 JDBC 演示类；`User` 类和必要 import 应在工程中提供。

```java
public static java.util.List<User> queryUsers(
        java.sql.Connection connection, String username, String password)
        throws java.sql.SQLException {
    String sql = "select id, username, password, name, age "
            + "from user where username = ? and password = ?";
    java.util.List<User> users = new java.util.ArrayList<>();
    try (java.sql.PreparedStatement ps = connection.prepareStatement(sql)) {
        ps.setString(1, username);
        ps.setString(2, password);
        try (java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setPassword(rs.getString("password"));
                user.setName(rs.getString("name"));
                user.setAge(rs.getObject("age", Integer.class));
                users.add(user);
            }
        }
    }
    return users;
}
```

`ResultSet` 初始游标位于首行之前，先调用 `next()`，再读取当前行。

| 方法 | 返回值与含义 |
| --- | --- |
| `next()` | `true` 表示移到有效行，`false` 表示没有下一行 |
| `getInt("id")` | 读取当前行的整数字段 |
| `getString("name")` | 读取当前行的字符串字段 |
| `getObject("age", Integer.class)` | 保留可空整数的 `null`，避免把 SQL `NULL` 混作 `0` |

可以按列序号取值，但按列名或别名取值更容易与 SQL 对应。循环内只处理当前行，不要重复调用 `next()` 而跳过记录。

### 2.4 DML 与 DQL 的执行区别

| 操作 | `Statement` 调用 | `PreparedStatement` 调用 | 结果 |
| --- | --- | --- | --- |
| 增、删、改 | `executeUpdate(sql)` | `executeUpdate()` | 影响行数 `int` |
| 查询 | `executeQuery(sql)` | `executeQuery()` | `ResultSet` |

课件小结中的无参数调用是预编译语句对象的写法；普通 `Statement` 通常需要把 SQL 传入方法，不能混用两套调用形式。

<a id="m03"></a>

## 三、预编译 SQL 与参数绑定

### 3.1 使用占位符

静态 SQL 将条件写死；拼接用户输入又容易混淆数据与 SQL 语法。`PreparedStatement` 先提供 SQL 模板，再按顺序绑定参数。

```java
// 局部片段：connection 已由调用方获取并负责关闭。
String sql = "select * from user where username = ? and password = ?";
try (java.sql.PreparedStatement ps = connection.prepareStatement(sql)) {
    ps.setString(1, username);
    ps.setString(2, password);
    try (java.sql.ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
            System.out.println(rs.getString("name"));
        }
    }
}
```

参数序号从 `1` 开始，与 SQL 中 `?` 的位置对应。绑定的是数据值，不能用 `?` 代替表名、列名或 SQL 关键字。

### 3.2 SQL 注入与性能

SQL 注入是输入内容改变了原本预期的 SQL 结构。把用户名等值通过参数绑定传递，能避免把这些输入当成额外 SQL 语法。

课件把“安全、性能更高”作为预编译 SQL 的优势。理解时需要区分：

- 参数化首先保证值和 SQL 模板分离，不再手工拼接和转义数据值。
- 重复执行相同模板可能减少部分处理成本，但实际收益与驱动、服务端预处理、缓存和执行模式有关；不能理解为每次使用 `PreparedStatement` 都必然更快。
- MySQL Connector/J 的服务端预处理受 `useServerPrepStmts` 等参数控制，不能仅凭 Java 使用了该接口就断言服务端“永远只编译一次”。参见 [Connector/J 配置说明](https://dev.mysql.com/doc/connector-j/en/connector-j-reference-configuration-properties.html)。

<a id="m04"></a>

## 四、Spring Boot 集成 MyBatis

### 4.1 MyBatis 的职责

MyBatis 是持久层框架，用于简化 JDBC 开发。三层架构中，Controller 接收请求，Service 组织业务，Mapper 执行数据访问。

相较于手写 JDBC，MyBatis 可以协助完成 SQL 执行、参数设置和结果映射；连接通常交由集成环境中的数据源管理。业务规则仍需要自行编写。

| JDBC 中重复的工作 | Spring Boot + MyBatis 中的对应位置 |
| --- | --- |
| 每段代码中写连接参数 | `application.yml` 或 `application.properties` |
| 手工准备 SQL 与绑定值 | Mapper 注解或 XML 中的 SQL 和占位符 |
| 逐行创建对象、读取字段 | 结果自动映射或自定义结果映射 |
| 反复获取与关闭物理连接 | 数据源与连接池协助复用连接 |

### 4.2 工程准备与版本条件

课件步骤：创建 Spring Boot 工程，引入 MyBatis、MySQL 驱动等依赖，准备 `user` 表和 `User`，配置数据源，再创建 Mapper。

课件没有给出完整父 POM 与所有版本，因此以下是依赖片段，不是一份可独立使用的完整 POM。版本由实际工程的 Spring Boot 主版本及其依赖管理决定。

```xml
<!-- pom.xml 的 dependencies 内：MyBatis starter 版本必须与 Boot 对应 -->
<dependency>
    <groupId>org.mybatis.spring.boot</groupId>
    <artifactId>mybatis-spring-boot-starter</artifactId>
    <version>${mybatis-spring-boot.version}</version>
</dependency>
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <optional>true</optional>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
```

`${mybatis-spring-boot.version}` 是 Maven 属性，应在工程中定义适配版本。Boot 管理驱动、Lombok 和测试依赖的版本时，不必再重复写版本。

**版本补充：** 官方兼容表中，MyBatis starter `4.0` 系列对应 Spring Boot `4.0`，`3.0` 系列对应 Boot `3.2—3.5`，`2.3` 系列对应 Boot `2.7`。不要把多个系列随意混搭。参见 [MyBatis starter 官方要求](https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/)。

当前已有练习工程使用的父 POM 是 Spring Boot `4.0.8`、JDK `21`、MyBatis starter `4.0.1`；这是本地工程状态，不是从本课件确认的教学版本。本笔记保留课程写法，实际依赖需按工程检查。

### 4.3 数据源配置

`src/main/resources/application.properties`：

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/web01
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
```

课件个别 YAML 对照页出现旧驱动类名 `com.mysql.jdbc.Driver`；与其 Connector/J 8 示例统一时使用 `com.mysql.cj.jdbc.Driver`。

`User.java` 使用前文属性，加入工程实际的 `package`。后续 XML 示例统一以 `com.itheima` 为示意包前缀，迁入其他包名的工程时同步替换。

### 4.4 查询全部用户

`com.itheima.mapper.UserMapper`：

```java
package com.itheima.mapper;

import com.itheima.pojo.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface UserMapper {
    @Select("select id, username, password, name, age from user")
    List<User> findAll();
}
```

- 接口按 `XxxMapper` 命名；MyBatis 创建代理实现，通常不手写实现类。
- `@Mapper` 用于标识 Mapper 接口。接口还需要被集成环境发现，不要放在默认扫描范围之外而又没有相应扫描配置。
- 查询结果的列名与 `User` 属性对应时可自动映射。

测试类片段，位于引导类同包或其子包；数据库可访问且已建表后才能执行：

```java
import com.itheima.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class UserMapperTest {
    @Autowired
    private UserMapper userMapper;

    @Test
    void findAll() {
        userMapper.findAll().forEach(user ->
                System.out.println(user.getId() + ":" + user.getName()));
    }
}
```

`@SpringBootTest` 加载 Spring Boot 环境。预期得到数据库内用户列表；这里仅展示验证入口，不代表已连接用户数据库运行。

### 4.5 SQL 提示与日志

IDEA 中的 SQL 语法提示和项目运行是两件事：编辑器报“不识别表”不一定是 SQL 错误，也可能没有绑定数据源或 SQL 方言。

1. 对注解中的 SQL 设置语言注入或对应 SQL 方言。
2. 在 IDEA 的数据库工具中配置本地 MySQL 连接，选择正确数据库与 schema。
3. MyBatisX 插件可辅助 Mapper 与 XML 跳转、开发；它不替代运行时的 MyBatis 依赖。

课程中查看 SQL 输出的配置：

```properties
mybatis.configuration.log-impl=org.apache.ibatis.logging.stdout.StdOutImpl
```

开发时可观察 SQL、绑定参数和返回行数。与后续项目的 SLF4J、Logback 应用日志区分：该配置是 MyBatis SQL 日志实现的选择。

<a id="m05"></a>

## 五、数据库连接池

### 5.1 连接复用

连接池是管理数据库连接的容器。应用需要连接时借用，用完后归还，以减少反复建立连接的成本，并限制同时使用的连接数量。

```mermaid
graph LR
    A[业务请求] --> B[从池中借连接]
    B --> C[执行 SQL]
    C --> D[关闭逻辑连接]
    D --> E[连接归还池中]
```

对池化连接调用 `close()`，通常表示归还连接，不是立即关闭底层物理连接。连接池可以管理空闲连接、超时与校验，但不能保证自动修复所有未归还连接的问题，业务仍需正确释放资源。

### 5.2 DataSource 与常见产品

`javax.sql.DataSource` 是数据源接口，可以通过 `getConnection()` 获取连接。连接池产品实现或提供此接口；并非每个 `DataSource` 实现都一定具备连接池能力。

课件列举 C3P0、DBCP、Druid、HikariCP。课程的 Spring Boot JDBC 自动配置通常采用 HikariCP，实际仍取决于类路径、配置和自定义数据源。

### 5.3 课件中的 Druid 切换

课件提供的依赖与配置片段：

```xml
<dependency>
    <groupId>com.alibaba</groupId>
    <artifactId>druid-spring-boot-starter</artifactId>
    <version>1.2.19</version>
</dependency>
```

```properties
spring.datasource.type=com.alibaba.druid.pool.DruidDataSource
```

其他 URL、驱动类、用户名和密码配置继续保留。

**版本说明：** 这是课件的历史依赖，不能直接推断适用于当前 Boot 4 工程。Druid 官方分别提供面向 Boot 2、3、4 的 starter，切换前按对应版本文档检查，而不是直接把课件旧依赖复制到所有工程。参见 [Druid 官方项目](https://github.com/alibaba/druid)。

<a id="m06"></a>

## 六、注解实现增删改查

### 6.1 删除：从固定条件到参数化

课件先演示 `delete from user where id = 5`，再把固定 `5` 改成方法参数，以实现不同用户的删除。

```java
// UserMapper 内的方法片段
@org.apache.ibatis.annotations.Delete("delete from user where id = #{id}")
int deleteById(@org.apache.ibatis.annotations.Param("id") Integer id);
```

方法可以返回 `void`，但返回 `int` 能获知影响行数。返回的 `1` 不是用户 ID，也不是框架统一的“成功状态码”；应根据实际业务判断。

### 6.2 `#{}` 与 `${}`

| 写法 | 处理方式 | 适合场景 | 注意事项 |
| --- | --- | --- | --- |
| `#{id}` | 通常生成 `?`，作为参数值绑定 | ID、姓名等数据值 | 推荐的数据值传递方式 |
| `${tableName}` | 文本直接替换进 SQL | 某些动态标识符片段 | 必须控制合法取值，不能直接接受任意用户输入 |

例如 `where id = #{id}` 中不需要给占位符加引号。`${}` 不是“另一种安全参数绑定”；如果确需动态表名、列名或排序方向，应由程序从固定允许值中选择。两者也不能简单概括成永远固定的性能高低关系。

### 6.3 插入用户

`UserMapper` 的方法片段，使用 `User` 对象属性取值：

```java
@org.apache.ibatis.annotations.Insert(
    "insert into user(username,password,name,age) "
    + "values(#{username},#{password},#{name},#{age})")
int insert(User user);
```

传入对象中的 `username`、`password`、`name`、`age` 对应 SQL 占位符；占位符写属性名，不写数据库中与属性不同的列名。

课件演示数据是周瑜，用户名 `zhouyu`、年龄 `20`。需要遵守表中唯一键和非空约束，否则可能抛出数据库异常。

### 6.4 按 ID 修改用户

```java
@org.apache.ibatis.annotations.Update(
    "update user set username=#{username}, password=#{password}, "
    + "name=#{name}, age=#{age} where id=#{id}")
int update(User user);
```

传入对象必须包含目标 `id`。这里是固定字段更新，即使某属性为 `null`，SQL 仍会尝试更新它；后续 Tlias 的 `<set>`、`<if>` 用于处理有条件的更新。

### 6.5 多参数查询与 `@Param`

```java
@org.apache.ibatis.annotations.Select(
    "select id, username, password, name, age from user "
    + "where username=#{username} and password=#{password}")
User findByUsernameAndPassword(
    @org.apache.ibatis.annotations.Param("username") String uname,
    @org.apache.ibatis.annotations.Param("password") String pwd);
```

`@Param` 为方法参数指定 SQL 中可引用的名称。Java 参数叫 `uname`、`pwd`，SQL 仍使用指定的 `username`、`password`。

课件还演示了省略 `@Param`、直接引用 `#{uname}` 和 `#{pwd}`。这种方式依赖编译参数名保留和 MyBatis 设置，不能理解成任意工程都能省略。本笔记多参数示例显式使用 `@Param`，便于核对。

单个 `User` 对象参数通常直接引用其属性。若给对象参数增加 `@Param("user")`，对应占位符也应改为 `#{user.username}` 等，不能只改一端。

<a id="m07"></a>

## 七、XML 映射

### 7.1 课程中的同包同名布局

简单 SQL 可使用注解，复杂 SQL 或动态 SQL 更适合集中到 XML。课件采用 Mapper 接口与 XML 在运行时同包同名的组织方式。

```text
src/main/java/
└─ com/itheima/mapper/UserMapper.java

src/main/resources/
├─ application.yml
└─ com/itheima/mapper/UserMapper.xml
```

`resources` 下需要的是按路径建立的 `com/itheima/mapper` 目录，不能误建成单个名为 `com.itheima.mapper` 的目录。

### 7.2 接口与完整 XML 示例

以下示例是把前面的 `findAll` 改为 XML 实现。**同一个方法保留一种 SQL 定义**，移除原来的 `@Select`，避免重复注册。

```java
package com.itheima.mapper;

import com.itheima.pojo.User;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface UserMapper {
    List<User> findAll();
}
```

`UserMapper.xml`：

```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper
    PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
    "https://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.itheima.mapper.UserMapper">
    <select id="findAll" resultType="com.itheima.pojo.User">
        select id, username, password, name, age from user
    </select>
</mapper>
```

对应关系：

| 位置 | 必须对应的内容 |
| --- | --- |
| `namespace` | Mapper 接口全限定名 |
| SQL 元素的 `id` | 接口方法名 |
| `resultType` | 单行结果映射的对象类型，这里是 `User`，不是 `List<User>` |
| SQL 的占位符 | 方法参数、`@Param` 名称或参数对象属性 |

接口返回 `List<User>` 表示多行结果组成集合；每一行仍按 `User` 映射。

### 7.3 其他 XML 位置与常见问题

“同包同名”是课件采用的一种约定布局，XML 并非在所有配置下都只能放在这里。若改用 `resources/mapper/`，需要通过适当配置加载，例如：

```yaml
mybatis:
  mapper-locations: classpath:mapper/*.xml
```

这段配置只对应上述一层目录的示例，不是已经改变课程文件布局。原布局可继续使用，不要无故同时维护两套 XML。参见 [MyBatis starter 的 XML 位置配置](https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/)。

遇到 `Invalid bound statement (not found)`，按顺序检查：XML 是否进入运行时资源、位置能否被加载、`namespace` 是否正确、方法名与 `id` 是否一致。遇到结果对象字段为空，先检查返回列名和实体属性名。

<a id="m08"></a>

## 八、Spring Boot 配置文件

### 8.1 properties、yaml 与 yml

三种常见文件名为 `application.properties`、`application.yaml`、`application.yml`。后两者使用相同的 YAML 格式。

`properties` 使用完整点分键，YAML 用缩进表达层次。下面展示等价配置，实际工程选择统一的主要配置文件，不为演示重复添加冲突的同名配置项。

```properties
server.port=8080
spring.datasource.url=jdbc:mysql://localhost:3306/web01
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
mybatis.configuration.log-impl=org.apache.ibatis.logging.stdout.StdOutImpl
```

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/web01
    driver-class-name: com.mysql.cj.jdbc.Driver
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

mybatis:
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```

此处 `${DB_PASSWORD}` 是 Spring 配置占位符，与 MyBatis SQL 中的 `${}` 文本替换分属不同场景。

### 8.2 YAML 语法

- `key: value` 的冒号后保留空格。
- 使用空格缩进，不能用制表符作为缩进；本笔记统一每层两格。
- 同一层的键左侧对齐，层次由缩进决定。
- `#` 可以引入注释；字符串本身包含需要保留的特殊内容时加引号。
- 对象使用嵌套键，列表使用 `-`。

```yaml
server:
  port: 8080
  address: 127.0.0.1

user:
  name: 张三
  age: 18
  code: '00123'

hobby:
  - java
  - game
  - sport
```

课件提醒以 `0` 开头的值可能被当作八进制。不同 YAML 版本和解析器存在差异，因此不要概括成所有环境的绝对规则；学号、编码、手机号、演示密码等本来是字符串的值应加引号，保留原文含义。

### 8.3 配置转换练习

把数据库连接、应用名称和 SQL 日志从 `properties` 改为 YAML 时，先按键前缀分组，再对齐层级。完成后核对每个键值，特别注意驱动类全名、数据库名、密码字符串及 `mybatis` 是否误缩进到 `spring` 下。

<a id="m09"></a>

## 九、方法整理与易错点

| 现象或问题 | 优先检查 |
| --- | --- |
| 连接数据库失败 | 驱动是否存在、URL 中数据库名、账号凭据、数据库服务和连接权限 |
| Mapper 没有被注入 | 接口是否被扫描、`@Mapper` 或扫描配置、包结构 |
| SQL 参数找不到 | `@Param` 名称、对象属性、XML 中引用方式 |
| 多行结果只想返回一个对象 | 查询条件是否真正唯一，方法返回类型是否符合行数 |
| XML 中的方法找不到 | XML 资源、加载路径、`namespace`、方法 `id` |
| 查询字段为空 | 列名、SQL 别名、实体属性与映射配置 |
| 修改或删除范围错误 | `where` 是否完整、ID 是否正确、是否误用文本拼接 |
| 数据源依赖加入后仍异常 | starter 与 Boot 主版本是否匹配，是否存在重复或冲突依赖 |

从 JDBC 到 MyBatis 的关键是理解底层步骤以及框架分别承担了哪些工作。后续 [Tlias 系统](../Tlias系统/Tlias系统.md) 将这些知识用于接口、分页、事务与复杂结果映射。
