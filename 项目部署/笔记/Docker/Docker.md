# Docker 与 Compose 部署

> 第十五章。依据《20. Docker》56 页、配套 docker 命令/Compose/Nginx 配置，以及 MySQL、Nginx 官方镜像离线说明整理。Dockerfile 74 页文档作为查阅资料，重点补充课内涉及的指令，不逐页翻译全部参考手册。以下是命令与配置笔记，未安装 Docker、拉取镜像或实际部署。

[返回部署导航](../../项目部署导航.md) · [前置：Linux](../Linux/Linux.md) · [Tlias 前端](../../../前端大学习/vue+ajax/笔记/Tlias前端实战/Tlias前端实战.md)

## 导航

- [1. Docker 解决什么问题](#s01)
- [2. 第一个 MySQL 容器](#s02)
- [3. 常用命令：镜像与容器分开](#s03)
- [4. 数据卷与目录挂载](#s04)
- [5. Dockerfile：构建自己的 Java 镜像](#s05)
- [6. 自定义网络与容器通信](#s06)
- [7. 手动部署 Tlias 的衔接](#s07)
- [8. Compose：一份文件组织三项服务](#s08)
- [9. 核查与常见错误](#s09)
- [10. 课件对应与复习](#s10)

<a id="s01"></a>

## 1. Docker 解决什么问题

手工安装 MySQL 需要处理软件包、依赖、配置、用户、数据目录等，换机器又要重复。Docker 将应用及用户态运行依赖做成镜像，以容器运行并统一管理。它减少环境差异，仍需考虑架构、内核能力、网络、权限和数据存储，并非任意程序跨任意平台都能直接运行。

| 概念 | 含义 |
| --- | --- |
| Image 镜像 | 分层组织的应用和运行文件模板 |
| Container 容器 | 由镜像创建的运行实例，拥有自己的可写层与隔离环境 |
| Registry 仓库服务 | 存储/分发镜像，如 Docker Hub、团队仓库 |
| Repository:tag | 镜像命名与标签，例如 mysql:8 |
| Docker CLI / daemon | 客户端发指令，daemon 管理镜像、容器等 |

镜像不包含为每个容器独立启动的一整套宿主机内核；Linux 容器共享其 Linux 主机/虚拟化环境的内核。标签可以移动，`latest` 不保证“版本号最新”或最合适；需要可复现部署时固定经过验证的版本/摘要。课件出现 mysql:8 命令却在截图显示 latest，应以实际命令和镜像 inspect 为准。

<a id="s02"></a>

## 2. 第一个 MySQL 容器

以下多行命令在 **Linux bash** 执行，反斜杠后不能留空格；PowerShell 的续行语法不同，可改成单行使用。假设已安装并启动兼容的 Docker Engine，运行前自行设置真实密码环境变量，不把密码写进公开笔记。

```bash
# MYSQL_ROOT_PASSWORD 已在当前环境安全设置
docker run -d --name mysql-demo \
  -p 127.0.0.1:3307:3306 \
  -e TZ=Asia/Shanghai \
  -e MYSQL_ROOT_PASSWORD \
  mysql:8
```

| 参数 | 含义 |
| --- | --- |
| run | 创建并启动新容器，不是启动已有容器 |
| -d | 后台运行 |
| --name | 容器名，在同一 daemon 内需唯一 |
| -p 主机IP:主机端口:容器端口 | 把宿主机入口转发到容器；本例只监听本机 3307 |
| -e | 提供环境变量；只有变量名时从当前环境读取 |
| mysql:8 | 使用该镜像标签，缺少时尝试拉取 |

连接宿主机 `127.0.0.1:3307` 对应容器 `3306`。若有意给其他机器连接，应另设监听地址并核对防火墙/账号来源限制。此入门命令未显式命名数据卷；MySQL 镜像可能为数据目录创建匿名卷，后续管理不够清晰，正式案例使用明确命名卷。

<a id="s03"></a>

## 3. 常用命令：镜像与容器分开

```bash
docker pull nginx:1.20.2
docker images
docker run -d --name nginx-demo -p 8088:80 nginx:1.20.2
docker ps
docker ps -a
docker logs --tail 100 -f nginx-demo
docker exec -it nginx-demo sh
docker stop nginx-demo
docker start nginx-demo
docker inspect nginx-demo
```

`exec` 在已运行容器中执行命令；`run` 产生新容器；`start` 启动已存在的停止容器。停止容器不等于删除，容器主进程退出则容器停止，`-d` 不会强行让已经退出的进程继续运行。

```bash
# 删除示例容器/镜像前，确认其中没有需要保留的数据
docker rm nginx-demo
docker rmi nginx:1.20.2
docker save -o nginx-image.tar nginx:1.20.2
docker load -i nginx-image.tar
```

save/load 转移镜像，不等于备份运行中的数据库数据。镜像被容器引用时删除可能受限；不应只为了清理磁盘随意强制删除。推送镜像需有目标仓库权限，并先给镜像正确仓库名/tag，再 docker push。

<a id="s04"></a>

## 4. 数据卷与目录挂载

容器可写层与容器生命周期关联；需要持久化的数据应挂载出去。数据卷由 Docker 管理，bind mount 把主机指定路径映射进去。

![容器、持久卷与主机目录](assets/Docker-01-数据持久化.svg)

| 写法 | 类型 |
| --- | --- |
| `-v mysql-data:/var/lib/mysql` | 命名卷 |
| `-v /srv/tlias/mysql/conf:/etc/mysql/conf.d:ro` | Linux 主机目录绑定，只读 |
| `--mount type=bind,src=/srv/tlias/html,dst=/usr/share/nginx/html,readonly` | 显式 bind mount |

```bash
docker volume create mysql-data
docker volume ls
docker volume inspect mysql-data
```

课件的 `/var/lib/docker/volumes/...` 是常见 Linux rootful 本地驱动位置，不保证适用于 rootless、Docker Desktop、远程 daemon 或定制 data-root。以 inspect 及实际 daemon 为准，不直接进内部目录手改数据库文件。

绑定覆盖已有容器路径时，原内容会被遮蔽，不能把挂载后的空目录误认为镜像没有文件。`-v` 的主机源路径不存在时可能创建成目录；若期望挂载配置文件，应先确认文件已存在。显式 `--mount` 可让不存在路径尽早报错。参见 [Docker bind mounts](https://docs.docker.com/engine/storage/bind-mounts/)。

`docker volume rm 卷名` 会删除对应卷数据；`volume prune` 会清理符合条件的未用卷，使用前需核对范围。删除容器不表示命名卷已删除，也不意味着匿名卷已被正确备份。

### 4.1 MySQL 持久化与初始化

准备 Linux 主机目录 `/srv/tlias/mysql/conf`、`/srv/tlias/mysql/init`，确认 init 内是课程 SQL 的副本，然后运行：

```bash
docker run -d --name mysql \
  -p 127.0.0.1:3307:3306 \
  -e MYSQL_ROOT_PASSWORD -e TZ=Asia/Shanghai \
  -v mysql-data:/var/lib/mysql \
  --mount type=bind,src=/srv/tlias/mysql/conf,dst=/etc/mysql/conf.d,readonly \
  --mount type=bind,src=/srv/tlias/mysql/init,dst=/docker-entrypoint-initdb.d,readonly \
  mysql:8
```

三个目录分别为配置、数据库文件、初始化脚本。`/docker-entrypoint-initdb.d` 中脚本只在首次初始化空数据目录时执行；已有数据后改 SQL 或环境密码不会自动重建库、改账号密码。新建库和用户可用 MYSQL_DATABASE、MYSQL_USER、MYSQL_PASSWORD 配合指定。依据配套离线镜像说明及 [MySQL 官方镜像文档](https://github.com/docker-library/docs/blob/master/mysql/README.md)。

数据库尚未初始化完成时，容器“运行中”不代表已经能执行查询。排查用 docker logs；备份使用数据库支持的导出/备份机制，不能把运行中数据目录的随意复制当一致性备份。

<a id="s05"></a>

## 5. Dockerfile：构建自己的 Java 镜像

镜像由基础层加应用文件/运行依赖逐步组成，构建缓存可复用未变层。课件先演示 CentOS 7＋JDK 压缩包＋jar 的构建过程；CentOS 7 已停止维护，保留其结构理解，不作为新部署默认基础镜像。

| 指令 | 作用 |
| --- | --- |
| FROM | 基础镜像 |
| ENV | 镜像/容器环境变量 |
| COPY | 从构建上下文复制文件 |
| RUN | 构建阶段执行命令 |
| WORKDIR | 后续工作目录，补充说明 |
| EXPOSE | 声明预期端口，不自动向主机发布 |
| ENTRYPOINT | 容器启动时的主命令 |

**补充的简化方案**：直接使用与编译目标匹配的 Java 运行时基础镜像。以下示例面向 Java 17 的 Boot jar；若工程目标为 21，应整体换成经过验证的 Java 21 运行时。

`server/Dockerfile`：

```dockerfile
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY app.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

`server/app.jar` 是 mvn package 得到的可执行 jar 副本。这里未把源码放进镜像编译，也不需要把完整 JDK 安装包复制进去。运行镜像、架构与应用依赖仍需验证。

```bash
docker build -t tlias-server:1.0 ./server
docker run -d --name tlias-server -p 8080:8080 tlias-server:1.0
```

最后的 `./server` 是**构建上下文**，COPY 从这个上下文取 app.jar。使用 `-f` 指定 Dockerfile 并不会自动改变上下文。镜像仓库名应使用小写；课件形式 `myImage` 应改为合法小写名。ENTRYPOINT 的 exec 数组形式不自动进行 shell 变量替换。参见 [Dockerfile 指令参考](https://docs.docker.com/reference/dockerfile/)。

<a id="s06"></a>

## 6. 自定义网络与容器通信

```bash
docker network create tlias-net
docker network ls
docker network connect tlias-net mysql
docker network inspect tlias-net
```

同一自定义网络中，容器通常可用容器名/服务名做 DNS 通信；不要硬编码会变化的容器 IP。`docker network disconnect 网络 容器` 断开连接；删除网络前先确认没有需要的连接。

| 发起位置 | MySQL 地址 | 后端地址 |
| --- | --- | --- |
| 宿主机（有相应端口映射） | 127.0.0.1:3307 | 127.0.0.1:8080 |
| 同网络容器 | mysql:3306 | tlias-server:8080，或 Compose 服务名 tlias:8080 |
| 浏览器 | 通常不直接访问 MySQL | 对外 Nginx 地址 /api/... |

容器内 localhost 指**该容器自身**，不是宿主机或另一个容器。容器间连接使用容器内部端口 3306，不使用宿主机映射的 3307。使用同一自定义网络并在配置中写正确的名字是关键。

<a id="s07"></a>

## 7. 手动部署 Tlias 的衔接

数据库先准备好 schema 和账号；后台 datasource URL 改为 `jdbc:mysql://mysql:3306/tlias` 并设置对应用户名密码；应用镜像加入网络；Nginx 同网络部署，静态资源映射到 `/usr/share/nginx/html`，上游用后台容器名。

仅启动一个 app.jar 镜像不会自动配置数据库和 OSS/JWT。可通过 Spring Boot 环境变量覆盖配置，也可挂载外部配置；需要与工程实际配置绑定名一致。只读配置文件与可写日志/数据目录分开考虑。

<a id="s08"></a>

## 8. Compose：一份文件组织三项服务

Compose 把相关服务组织为项目；每个 service 指定 image/build、环境、端口、卷、网络。课程使用 `docker-compose.yml`，新工具也识别 `compose.yaml`。以下使用 `docker compose` 子命令，不假设旧独立 docker-compose 可用。

![Compose 服务依赖与请求](assets/Docker-02-Compose网络.svg)

以下是**课程案例的补全模板**：三服务、命名数据卷、数据库健康检查与独立应用账号。示例仍沿用 mysql:8、nginx:1.20.2 作为课件版本对照；实际部署前应确认标签可获取并选取受维护且兼容的固定版本。应用其他参数如 OSS/JWT 需按已用功能补齐。

### 8.1 目录与环境变量

```text
tlias-deploy/
├─ compose.yaml
├─ .env                    本机填写，不能提交真实凭证
├─ server/
│  ├─ Dockerfile            第 5 节示例
│  └─ app.jar
├─ mysql/init/              课程建表/初始化 SQL 副本
├─ nginx/
│  ├─ default.conf
│  └─ html/                 dist 的内部文件
└─ logs/
```

`.env` 的键（值须自行填写，示例占位符不是可用密码）：

```dotenv
MYSQL_ROOT_PASSWORD=替换为独立随机根密码
APP_DB_PASSWORD=替换为独立随机应用密码
JWT_SECRET_BASE64=替换为至少32字节随机密钥的Base64
```

若密码含 `$`、`#` 等特殊字符，须按照 Compose 环境文件引用/转义规则保存，避免被截断或插值；环境变量不是机密保险箱，生产可进一步使用 secrets/凭证管理。以下 `:?` 会在缺值时尽早报错。

### 8.2 compose.yaml

```yaml
services:
  mysql:
    image: mysql:8
    environment:
      TZ: Asia/Shanghai
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD:?请设置根密码}
      MYSQL_DATABASE: tlias
      MYSQL_USER: tlias
      MYSQL_PASSWORD: ${APP_DB_PASSWORD:?请设置应用密码}
    volumes:
      - mysql-data:/var/lib/mysql
      - ./mysql/init:/docker-entrypoint-initdb.d:ro
    networks:
      - tlias-net
    healthcheck:
      test: ["CMD-SHELL", "MYSQL_PWD=\"$${MYSQL_PASSWORD}\" mysql -h 127.0.0.1 -u tlias -D tlias -e 'SELECT 1' >/dev/null 2>&1"]
      interval: 10s
      timeout: 5s
      retries: 12
      start_period: 30s
  tlias:
    build:
      context: ./server
      dockerfile: Dockerfile
    image: tlias-server:1.0
    environment:
      TZ: Asia/Shanghai
      SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/tlias
      SPRING_DATASOURCE_USERNAME: tlias
      SPRING_DATASOURCE_PASSWORD: ${APP_DB_PASSWORD:?请设置应用密码}
      JWT_SECRET_BASE64: ${JWT_SECRET_BASE64:?请设置JWT密钥}
      LOGGING_FILE_NAME: /app/logs/tlias.log
    volumes:
      - ./logs:/app/logs
    depends_on:
      mysql:
        condition: service_healthy
    networks:
      - tlias-net
  nginx:
    image: nginx:1.20.2
    ports:
      - "80:80"
    volumes:
      - ./nginx/html:/usr/share/nginx/html:ro
      - ./nginx/default.conf:/etc/nginx/conf.d/default.conf:ro
    depends_on:
      - tlias
    networks:
      - tlias-net
volumes:
  mysql-data:
networks:
  tlias-net:
```

MySQL、后台只在内部网络暴露，不强制发布到宿主机。需要临时从宿主机排查 MySQL 时，可另加仅绑定本机的 `127.0.0.1:3307:3306` 映射。示例挂载 default.conf 到 conf.d，**不是覆盖整个 nginx.conf**；这两种配置层级不能混用。

`$${MYSQL_PASSWORD}` 把 `$` 留给容器 shell 展开，而不是由 Compose 在主机解析。健康检查用 TCP、应用账号和 SELECT 1 判断能否查询；仍未核验所有业务表，建表脚本成功、应用启动完成也需另行检查。init SQL 若自带 `CREATE DATABASE/USE`，需核对它使用 tlias 而非其他库，否则应用会连到空库。

普通 `depends_on: [mysql]` 只保证启动顺序，不保证数据库就绪；service_healthy 依赖健康检查。本例 nginx 对 tlias 仅要求已启动，应用启动间隙仍可能短暂 502，不能宣称整套已完全就绪。依据 [Compose 启动顺序](https://docs.docker.com/compose/how-tos/startup-order/)。后端也应能应对数据库暂时断连。

### 8.3 nginx/default.conf

```nginx
server {
    listen 80;
    server_name localhost;
    root /usr/share/nginx/html;
    index index.html;
    client_max_body_size 10m;
    location / {
        try_files $uri $uri/ /index.html;
    }
    location /api/ {
        proxy_pass http://tlias:8080/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

此处 tlias 是 Compose 服务名。浏览器请求 `http://宿主机/api/emps` → Nginx → tlias:8080/emps → mysql:3306/tlias。不要把课件中硬编码容器 IP 或 localhost 直接复制到此处。

### 8.4 启动、观察与停止

在 tlias-deploy 目录运行（笔记展示，当前未执行）：

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose logs --tail 100 -f tlias
docker compose exec nginx nginx -t
docker compose stop
docker compose start
docker compose down
```

config --quiet 校验合成配置，不输出含已插值凭证的完整正文。up 创建/更新并启动；start 只启动已有容器，不重新应用配置；restart 重启，修改镜像/环境后通常用 up 重新创建；down 停止并移除项目容器及非外部网络，**默认不删除命名卷**。

`docker compose down -v` 会额外删除该项目管理的数据卷，可能丢失数据库，不能作为日常“重启”。`-f` 指定文件，`-p` 指定项目名，ps/logs/top 可观察状态、日志和进程。项目名改变也可能让默认卷名改变，看到空库时先查是不是使用了另一个卷。

<a id="s09"></a>

## 9. 核查与常见错误

| 问题 | 重点检查 |
| --- | --- |
| run 提示名字冲突 | 已有停止或运行容器；不要反复 run 同名 |
| 浏览器进不了 Nginx | ports、80 被占用、防火墙、容器状态 |
| Nginx 配置变成目录 | bind 源文件是否实际存在、挂载层级 |
| 502 | tlias 是否启动、上游服务名、同网络、8080 监听 |
| 后台连数据库失败 | mysql:3306、账号、健康状态、数据目录历史密码 |
| SQL 修改不生效 | 初始化只发生在新空数据目录；不是每次启动执行 |
| 删除容器后数据仍在/丢失 | 命名卷、匿名卷、bind mount 和 down -v 的实际使用 |
| COPY 找不到 jar | context 路径、文件名、.dockerignore |
| Java 版本错误 | jar 编译目标与镜像运行时匹配 |

部署完成应分别检查静态资源、History 刷新、登录、token、CRUD、图片上传、数据库持久化与日志。本笔记只完成整理与静态核查，未实际验证这些运行结果。

<a id="s10"></a>

## 10. 课件对应与复习

| 页码 | 本文位置 |
| --- | --- |
| 1—11 | 手工安装痛点、Docker 作用 |
| 12—20 | MySQL 入门、概念与 run 参数 |
| 21—24 | 常用命令与 Nginx 练习 |
| 25—33 | 数据卷、目录挂载、MySQL |
| 34—41 | 自定义镜像、分层、Dockerfile |
| 42—44 | 网络与容器通信 |
| 45—49 | Tlias 后端与前端部署 |
| 50—56 | Compose、配置与管理命令 |

《Web开发-完结》4 页主要为课程结束与后续学习方向，已在 [后端开发总结](../../../Backend%20Web%20Fundamentals/笔记/后端开发总结/后端开发总结.md) 对应说明，没有额外虚构技术章节。

自测：run/start/exec 的区别？3307:3306 从哪边到哪边？为什么容器内不能用 localhost 连另一个服务？删除容器与删除卷是否同一件事？depends_on 为什么可能还不够？
