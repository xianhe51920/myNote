# Maven 高级

> 第十一章。依据《14. 后端Web进阶(Maven高级)》36 页及配套 settings、父子模块示例整理。版本示例沿用课程 Spring Boot 3.2.10；Nexus 地址、凭证均用占位配置，不执行发布。

[返回课程导航](../../后端Web课程导航.md) · [前置：Maven 基础](../Maven基础/Maven基础.md) · [前一章：Spring Boot 原理](../SpringBoot原理/SpringBoot原理.md) · [后端开发总结](../后端开发总结/后端开发总结.md)

## 导航

- [1. 为什么拆模块](#s01)
- [2. 继承：共享父 POM 配置](#s02)
- [3. dependencyManagement 不自动引入依赖](#s03)
- [4. 聚合：一次构建多个模块](#s04)
- [5. 私服：团队依赖的中转与发布](#s05)
- [6. 常见失败排查](#s06)
- [7. 课件对应与复习](#s07)

<a id="s01"></a>

## 1. 为什么拆模块

单一工程把实体、工具、业务全部放一起，会降低复用与维护效率。可按功能拆分，也可按层拆分；课程按层把 Tlias 拆为：

| 模块 | 职责 | 依赖方向 |
| --- | --- | --- |
| tlias-pojo | 实体、DTO 等数据结构 | 尽量保持少依赖 |
| tlias-utils | 公共工具 | 只依赖真正需要的库 |
| tlias-web-management | 控制器、业务、持久层与启动入口 | 依赖 pojo、utils |
| tlias-parent | 统一版本/依赖管理，可聚合构建 | packaging 为 pom |

![继承、聚合与依赖](assets/Maven-01-模块关系.svg)

分模块是代码与构建组织方式，不自动变成微服务，不一定多进程运行。避免 utils 反向依赖 web 形成环。

<a id="s02"></a>

## 2. 继承：共享父 POM 配置

以下使用课程“父模块与子模块为兄弟目录”的结构：

```text
workspace/
├─ tlias-parent/pom.xml
├─ tlias-pojo/pom.xml
├─ tlias-utils/pom.xml
└─ tlias-web-management/pom.xml
```

父 POM（核心完整结构，依赖按实际项目继续添加）：

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.10</version>
        <relativePath/>
    </parent>
    <groupId>com.itheima</groupId>
    <artifactId>tlias-parent</artifactId>
    <version>1.0-SNAPSHOT</version>
    <packaging>pom</packaging>
    <properties>
        <java.version>17</java.version>
        <jjwt.version>0.9.1</jjwt.version>
    </properties>
    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>io.jsonwebtoken</groupId>
                <artifactId>jjwt</artifactId>
                <version>${jjwt.version}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>
    <modules>
        <module>../tlias-pojo</module>
        <module>../tlias-utils</module>
        <module>../tlias-web-management</module>
    </modules>
</project>
```

子模块 POM 的 parent 片段：

```xml
<parent>
    <groupId>com.itheima</groupId>
    <artifactId>tlias-parent</artifactId>
    <version>1.0-SNAPSHOT</version>
    <relativePath>../tlias-parent/pom.xml</relativePath>
</parent>
<artifactId>tlias-utils</artifactId>
<dependencies>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt</artifactId>
    </dependency>
</dependencies>
```

子模块可继承 groupId、version 等，自己的 artifactId 必须明确。父 POM 放在普通 dependencies 中不等于继承。一个 POM 只能有一个直接 parent，但该 parent 还可继承上级。

### 2.1 relativePath 的真实含义

省略时默认 `../pom.xml`，Maven 会尝试该位置的父 POM，再按坐标从仓库解析；不是“省略就完全不看本地文件”。`<relativePath/>` 禁用这条相对路径查找，按仓库解析。指定路径时必须指向坐标匹配的父 POM，不能以任意 pom 文件顶替。依据 [Maven parent 模型说明](https://maven.apache.org/ref/3.9.1/maven-model/maven.html)。

<a id="s03"></a>

## 3. dependencyManagement 不自动引入依赖

| 写在哪里 | 子模块的效果 |
| --- | --- |
| 父 POM 的 dependencies | 子模块通常直接继承这些依赖 |
| 父 POM 的 dependencyManagement | 只管理默认版本/相关配置，子模块仍需声明实际使用的依赖 |
| properties | 通过 `${属性名}` 复用值，不因定义属性就增加依赖 |

统一版本时改父属性即可，减少多个子模块版本漂移。子模块显式版本可能覆盖管理值，排查时看 effective POM 和依赖树，不能只看父文件。

```shell
mvn help:effective-pom
mvn dependency:tree
```

课程的 JJWT 0.9.1 保留用于对照，其 JDK 兼容与密钥要求见 [登录认证](../登录认证/登录认证.md)。父 POM 的 Java 版本应与构建、运行环境一致；不要因为新版 JDK 已安装就认定旧字节码目标自动改变。

<a id="s04"></a>

## 4. 聚合：一次构建多个模块

聚合通过 `modules` 组织 reactor；继承通过 `parent` 共享配置。两者独立：可只聚合不继承，也可继承但不在同一个聚合构建中。

在上面结构的 `tlias-parent` 目录执行：

```shell
mvn clean install
mvn -pl ../tlias-web-management -am package
```

`-pl` 选择 reactor 中的模块，`-am` 同时构建其所需模块；具体路径相对当前聚合项目。也可用 `-pl :tlias-web-management` 按 artifactId 选择。

构建主要按模块间依赖关系排序，不是简单照 XML 从上到下。不存在依赖约束时，声明顺序可作为顺序依据之一；不能断言 module 顺序在所有情况下都无意义。父子目录位置改变后，modules 和 relativePath 都需重新核对。

<a id="s05"></a>

## 5. 私服：团队依赖的中转与发布

Nexus 等仓库管理器可保存内部构件并代理公共仓库。常见仓库角色：

| 类型 | 用途 |
| --- | --- |
| hosted release | 内部正式版 |
| hosted snapshot | 内部开发快照 |
| proxy | 缓存并转发上游仓库请求 |
| group | 对客户端提供统一下载入口，组合多个仓库 |

`install` 放到当前本地仓库，`deploy` 发布到远程仓库；两者不是同义命令。开发版本通常带 `-SNAPSHOT`，正式版不带。正式版本尽量保持不可变，修复后发布新版本。

下载到底走哪里取决于 repositories、settings profile、mirror、缓存等配置；并不总是“本地→私服→中央”这条唯一固定链。

### 5.1 settings.xml：下载入口与凭证

以下是可对照填写的结构模板，使用前替换仓库域名并设置环境变量；不要把它覆盖为你现有 settings 的全部内容而丢失其他必要配置。

```xml
<settings xmlns="http://maven.apache.org/SETTINGS/1.2.0">
    <servers>
        <server>
            <id>team-group</id>
            <username>${env.NEXUS_USER}</username>
            <password>${env.NEXUS_PASSWORD}</password>
        </server>
        <server>
            <id>team-releases</id>
            <username>${env.NEXUS_USER}</username>
            <password>${env.NEXUS_PASSWORD}</password>
        </server>
        <server>
            <id>team-snapshots</id>
            <username>${env.NEXUS_USER}</username>
            <password>${env.NEXUS_PASSWORD}</password>
        </server>
    </servers>
    <mirrors>
        <mirror>
            <id>team-group</id>
            <mirrorOf>*</mirrorOf>
            <url>https://nexus.example.com/repository/maven-public/</url>
        </mirror>
    </mirrors>
    <profiles>
        <profile>
            <id>team</id>
            <repositories>
                <repository>
                    <id>team-dependencies</id>
                    <url>https://nexus.example.com/repository/maven-public/</url>
                    <releases><enabled>true</enabled></releases>
                    <snapshots><enabled>true</enabled></snapshots>
                </repository>
            </repositories>
        </profile>
    </profiles>
    <activeProfiles><activeProfile>team</activeProfile></activeProfiles>
</settings>
```

mirrorOf `*` 影响所有匹配下载仓库，需确保 group 中确实包含所需上游与内部仓库。使用镜像后，下载认证匹配镜像 id `team-group`；server 的 id 不是随便取个名字就会生效。插件仓库与依赖仓库有所区分，若要从私服下载内部插件，还应按团队配置补充 pluginRepositories。

### 5.2 POM：发布目标

放在父 POM 的 project 下；子模块继承后可使用。

```xml
<distributionManagement>
    <repository>
        <id>team-releases</id>
        <url>https://nexus.example.com/repository/maven-releases/</url>
    </repository>
    <snapshotRepository>
        <id>team-snapshots</id>
        <url>https://nexus.example.com/repository/maven-snapshots/</url>
    </snapshotRepository>
</distributionManagement>
```

发布目标的 id 与 settings 的 server id 对应。**下载镜像不代替上传的 distributionManagement**。`mvn deploy` 会发布构件，应只在确认目标、权限和版本后执行；本次整理没有运行该命令。

<a id="s06"></a>

## 6. 常见失败排查

| 现象 | 优先检查 |
| --- | --- |
| parent 找不到 | parent 坐标、relativePath、父 POM 是否在仓库 |
| 子模块缺少某依赖 | 是否仅写 dependencyManagement 而未实际声明 |
| 聚合构建成功，单独模块失败 | 依赖模块是否 install/已发布；是否需要 -am |
| 私服 401 | server id、账号/令牌及权限 |
| deploy 到错误仓库 | version 是否带 SNAPSHOT、distributionManagement |
| 快照找不到 | profile 是否激活、snapshots 是否启用、group 成员 |
| 拉到了不同版本 | dependency:tree、effective-pom、显式覆盖与传递依赖 |

<a id="s07"></a>

## 7. 课件对应与复习

| 页码 | 本文位置 |
| --- | --- |
| 1—9 | 分模块与依赖方向 |
| 10—19 | 继承、父 POM、版本管理 |
| 20—23 | 聚合与继承对比 |
| 24—36 | 私服、下载与发布配置 |

自测：dependencyManagement 为什么不会让所有子模块自动拥有 JJWT？省略 relativePath 与空 relativePath 有何区别？install 与 deploy 分别写到哪里？
