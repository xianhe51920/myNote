# Linux 基础与 Tlias 部署

> 第十四章。依据《19. 项目部署(Linux)》70 页和配套配置整理。课程环境：CentOS 7、JDK 17.0.10、MySQL 8.0.30、Nginx 1.20.2。下文命令是学习示例，未在当前电脑安装软件、修改网络或部署服务。

[返回部署导航](../../项目部署导航.md) · [前置：Tlias 前端](../../../前端大学习/vue+ajax/笔记/Tlias前端实战/Tlias前端实战.md) · [下一章：Docker](../Docker/Docker.md)

## 导航

- [1. Linux、发行版与课程环境](#s01)
- [2. 虚拟机网络与 SSH](#s02)
- [3. 目录树与路径](#s03)
- [4. 命令与目录操作](#s04)
- [5. 查看文件、复制与移动](#s05)
- [6. tar 打包与压缩](#s06)
- [7. Vim 三种模式与查找](#s07)
- [8. 软件安装方式](#s08)
- [9. Tlias 前后端部署](#s09)
- [10. 部署排查与课件对应](#s10)

<a id="s01"></a>

## 1. Linux、发行版与课程环境

Linux 内核负责进程、内存、设备等底层功能，发行版把内核、工具、包管理器等组合为可用系统。Ubuntu、Debian、Red Hat 系与 CentOS 等发行版的工具和生命周期不同，不能简单认定某个发行版“只能桌面用”或“完全免费/收费”而忽略具体版本和服务。

**版本校正：**CentOS Linux 7 已于 2024-06-30 停止维护。课程虚拟机可用于隔离复现旧操作，新的长期服务器应选择仍受维护、与依赖兼容的系统；旧 yum 镜像源可能失效。参见 [CentOS 官方生命周期](https://www.centos.org/centos-linux/)。本章保留旧课件命令以便对照，不冒充适用于所有新发行版。

虚拟机通过虚拟硬件运行独立客户机系统。VMware 打开资料中的 `.vmx` 是导入现成虚拟机，不等于直接把 Linux 程序装入 Windows；实体机安装则直接使用物理硬件。

<a id="s02"></a>

## 2. 虚拟机网络与 SSH

课程在 VMware 里选择 NAT，宿主机与虚拟机要位于兼容的虚拟网络配置中；课件使用 `192.168.100.*` 仅为示例，不要把该网段覆盖到自己的网络。

Linux 中查看地址：

```bash
ip addr
```

查看实际网卡名与 IPv4 地址。网卡不一定叫 ens33；脚本 `start-ens33.sh` 应先阅读内容、核对网卡与配置再使用，不能当所有虚拟机通用修复命令。

SSH 客户端（课程演示 FinalShell，也可其他客户端）填写虚拟机 IP、SSH 端口、账号与认证方式。标准端口通常为 22，但以服务器配置为准。不要把课件提供的初始弱口令当作实际部署凭证。

| 连不上时的现象 | 检查 |
| --- | --- |
| IP 不通/超时 | 虚拟机是否运行、NAT/网段、路由、防火墙 |
| Connection refused | SSH 服务是否监听、端口是否正确 |
| Authentication failed | 用户名、密码/密钥、允许的认证方式 |
| 能 SSH 但网页不通 | 应用监听地址、端口、防火墙/安全组、服务是否启动 |

本机 PowerShell 操作的是 Windows；SSH 终端里的命令操作远程 Linux。上传 jar 后执行路径也应使用 Linux 路径。

<a id="s03"></a>

## 3. 目录树与路径

Linux 以 `/` 为唯一根目录，挂载不同磁盘仍组织在同一目录树。路径区分大小写，`/root` 是 root 用户家目录，`/` 是文件系统根，二者不同。

| 路径 | 常见用途 |
| --- | --- |
| /bin、/sbin | 命令与系统管理程序；在部分新系统中链接到 /usr 下 |
| /boot | 启动相关文件 |
| /dev | 设备文件 |
| /etc | 系统/服务配置 |
| /home | 普通用户家目录 |
| /root | root 家目录 |
| /lib 等 | 共享库、内核模块等，因架构/发行版而异 |
| /usr | 大量系统与应用程序资源 |
| /usr/local | 常见本地安装位置 |
| /opt | 可选附加软件 |
| /tmp | 临时数据 |
| /var | 日志、缓存等可变数据 |

绝对路径从 `/` 起；相对路径以当前目录为基准。`.` 当前，`..` 上一级，`~` 当前用户家目录。sbin 存放系统管理程序不代表“只有 root 能读取这个目录”；执行权限与操作权限需分别判断。

<a id="s04"></a>

## 4. 命令与目录操作

基本形式 `command [options] [arguments]`。空格分隔参数；含空格路径用引号。Tab 补全、上下键历史、Ctrl+C 中断前台程序、clear 清屏是常用操作。

```bash
pwd
ls
ls -al /usr/local
cd /usr/local
cd ..
cd ~
cd -
mkdir -p ~/linux-practice/a/b
```

`ls -a` 显示点开头的隐藏项，`-l` 用长格式；`ll` 多数情况下是 shell 别名，不是所有系统必有命令。`cd -` 返回上一次所在目录。

删除命令按参数判断，不保证默认询问：`rm -r` 递归，`-f` 强制/不询问，`-i` 逐项确认。只对已检查的练习路径使用，例如：

```bash
# 会删除刚才创建的练习子目录；先确认路径
ls -ld ~/linux-practice/a
rm -ri ~/linux-practice/a
```

不要把 `rm -rf` 当普通清屏或撤销操作。课件若说 `rm -r` 一定提示确认，实际取决于选项、别名及环境。

<a id="s05"></a>

## 5. 查看文件、复制与移动

```bash
cat -n app.log
more app.log
head -n 20 app.log
tail -n 20 app.log
tail -f app.log
```

cat 一次输出，more 分屏：空格向下一屏、回车下一行、b 回上一屏、q 退出；tail -f 追踪新增内容，Ctrl+C 结束跟踪。大日志不要无条件 cat 全部。

```bash
cp hello.txt hello-copy.txt
cp -r source-dir backup-dir
cp -a source-dir/. existing-backup/
mv hello-copy.txt renamed.txt
mv renamed.txt existing-backup/
```

`cp -r` 递归目录；`cp -a source-dir/. dest/` 常用于连隐藏项一起复制并尽量保留属性。`source-dir/*` 不包含普通点文件，不能说复制了全部内容。目标目录是否已经存在会改变 cp/mv 结果：`mv a b` 中 b 已存在且为目录时，把 a 移入；b 不存在时常表示重命名为 b。覆盖前应核对目标。

<a id="s06"></a>

## 6. tar 打包与压缩

| 参数 | 含义 |
| --- | --- |
| -c | 创建归档 |
| -x | 解包 |
| -t | 列出归档内容 |
| -z | gzip 压缩/解压 |
| -v | 显示处理的条目 |
| -f | 后面指定归档文件名 |
| -C | 切换到指定目录后处理 |

```bash
tar -cvf hello.tar hello
tar -zcvf hello.tar.gz hello
tar -tf hello.tar
tar -xvf hello.tar
tar -zxvf hello.tar.gz -C /usr/local
```

前两条只归档名为 hello 的文件/目录，**不是自动把当前目录所有文件打包**，这是课件文字说明的错误。tar 本身负责归档，`.tar.gz` 额外 gzip 压缩；解包目录需存在且有权限。资料中的 `.tar.xz` 使用 xz 压缩，可用支持该格式的 tar 自动识别 `tar -xf 包名.tar.xz`。

<a id="s07"></a>

## 7. Vim 三种模式与查找

`vim filename` 默认命令模式；按 i/a/o 等进入插入模式，Esc 返回；命令模式按冒号进入底行命令，`:wq` 保存退出，`:q!` **丢弃未保存修改**后退出，不能仅写为普通“退出”。

```bash
find . -name '*.log'
grep -n 'ERROR' app.log
grep -in -A 5 -B 5 'exception' app.log
```

find 按路径和文件属性找文件，grep 按文本内容找匹配行。`-i` 忽略大小写，`-n` 行号，`-A/-B` 显示之后/之前若干行。课件 `–name` 的长横线需改 ASCII `-name`；`"*. log"` 多出的空格会找另一种名字，应改 `'*.log'`。

<a id="s08"></a>

## 8. 软件安装方式

| 方式 | 特点 |
| --- | --- |
| 二进制发布包 | 已编译，解压配置；需匹配架构与系统库 |
| rpm | Red Hat 系包格式；直接安装时需自行处理依赖等 |
| yum | 基于配置仓库处理软件包与依赖，CentOS 7 常见 |
| 源码编译 | configure/make/install 等，需编译器与开发库 |

不同系统可能用 dnf、apt 等，不可混用。课件 `rpm -e --nodeps` 卸载 MariaDB 的做法会绕开依赖检查，不应未经检查移除系统组件；先确认冲突包和依赖，选择合适的新环境复现。

### 8.1 JDK 17：课程二进制包

在 Linux 上传对应架构的课程安装包，以下是课程路径：

```bash
tar -zxvf jdk-17.0.10_linux-x64_bin.tar.gz -C /usr/local
```

`/etc/profile` 或专用 profile.d 文件中的配置（修改需管理权限）：

```bash
export JAVA_HOME=/usr/local/jdk-17.0.10
export PATH="$JAVA_HOME/bin:$PATH"
```

```bash
source /etc/profile
java -version
javac -version
```

source 使当前 shell 重新读取配置，不会修改所有已经运行进程的环境。课件 jar 用 Java 17 不代表任何 jar 都能在 17 运行：如果编译目标是 Java 21，运行时也需支持相应字节码，或重设目标重新构建。

### 8.2 MySQL 8.0.30：手工安装流程

课件使用 Linux glibc2.12 x86_64 二进制包。以下为**首次全新安装流程的对照片段**，需提前检查依赖库（如 libaio）、`/etc/my.cnf` 是否有冲突、安装路径及服务用户是否已存在；不能在已有数据库目录上重新初始化。

```bash
tar -xf mysql-8.0.30-linux-glibc2.12-x86_64.tar.xz
# 将解包目录放到 /usr/local/mysql；目标必须确认不存在或已妥善处理
# 服务组与用户若已存在，不重复创建
groupadd mysql
useradd -r -g mysql -s /bin/false mysql
mkdir -p /usr/local/mysql/data
chown -R mysql:mysql /usr/local/mysql/data
/usr/local/mysql/bin/mysqld --initialize --user=mysql \
  --basedir=/usr/local/mysql --datadir=/usr/local/mysql/data
```

初始化会输出临时 root 密码，登录后应修改。课件用 `support-files/mysql.server` 配合 `/etc/init.d/mysql` 和 `chkconfig --add mysql` 注册旧式服务，再 `systemctl start mysql`；这是特定 CentOS 环境的兼容方式，新发行版需采用匹配的包/服务单元，不保证同样可用。

```bash
/usr/local/mysql/bin/mysql -uroot -p
```

下面属于 **MySQL 客户端内执行的 SQL**，不是 bash：

```sql
ALTER USER 'root'@'localhost' IDENTIFIED BY '替换为新密码';
CREATE DATABASE IF NOT EXISTS tlias;
CREATE USER 'tlias'@'192.168.100.10' IDENTIFIED BY '替换为应用密码';
GRANT SELECT, INSERT, UPDATE, DELETE ON tlias.* TO 'tlias'@'192.168.100.10';
```

应用来源地址必须替换成真实地址；所需额外权限根据导入/迁移任务单独授予。课件为方便演示创建 `'root'@'%'` 并授予全库权限，笔记改为应用专用账号，不把全网 root 作为默认部署方式。MySQL 8.0 的旧认证插件示例也不要原样迁到新大版本；登录兼容应与驱动、服务版本共同核对。导入课程建表数据应在已选定数据库中执行配套 SQL，不会因只 CREATE DATABASE 就自动拥有 emp 表。

### 8.3 firewalld：状态、开机与端口

| 命令 | 作用 |
| --- | --- |
| `systemctl status firewalld` | 查看服务状态 |
| `systemctl start/stop firewalld` | 当前启动/停止，实际输入其中一个动作 |
| `systemctl enable/disable firewalld` | 设置/取消开机启动 |
| `firewall-cmd --state` | 运行状态 |
| `firewall-cmd --zone=public --add-port=8080/tcp --permanent` | 永久配置增加端口 |
| `firewall-cmd --zone=public --remove-port=8080/tcp --permanent` | 移除永久端口 |
| `firewall-cmd --reload` | 重载配置 |
| `firewall-cmd --zone=public --list-ports` | 查看端口规则 |

stop 与 disable 含义不同；为了访问一个服务应核对所在 zone 并开放必要端口，不应把关闭整个防火墙作为常规步骤。云服务器还可能有单独安全组；程序未监听时，开放端口也不能使它可访问。

### 8.4 Nginx：源码安装与配置

课程在 CentOS 7 编译 Nginx 1.20.2：安装 gcc、pcre-devel、zlib-devel、openssl-devel 等依赖，解包源码，在源码目录运行 configure、make、make install。这些命令会安装文件，须按当前环境确认版本和目标路径。

```bash
./configure --prefix=/usr/local/nginx
make
make install
/usr/local/nginx/sbin/nginx -t
/usr/local/nginx/sbin/nginx
```

`-t` 检查配置语法，修改成功后用 `nginx -s reload` 平滑重载；控制命令使用同一个安装实例和配置路径。编译启用的模块决定可用指令，安装过程不等于已完成业务代理。

<a id="s09"></a>

## 9. Tlias 前后端部署

![单机部署与请求路径](assets/Linux-01-单机部署.svg)

### 9.1 前端静态文件与反向代理

本机 `npm run build`，将 dist 内文件上传到 `/usr/local/nginx/html`。以下 server 放进主 nginx.conf 的 http 块内（示例片段）：

```nginx
server {
    listen 80;
    server_name localhost;
    root /usr/local/nginx/html;
    index index.html;
    client_max_body_size 10m;
    location / {
        try_files $uri $uri/ /index.html;
    }
    location /api/ {
        proxy_pass http://127.0.0.1:8080/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

浏览器 `/api/emps` → 后端 `/emps`，因为 proxy_pass 带 URI `/`，替换匹配的 `/api/` 前缀。这里后台与 Nginx 在同一主机；若后台在别处需改地址。`try_files` 支持 Vue History 刷新；上传限制还需与应用配置一致。具体 URI 规则见 [Nginx proxy_pass](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_pass)。

### 9.2 后端 jar

在后端工程执行 Maven package，确认产物是可执行 Boot jar，配置服务器数据库地址、账号、OSS/JWT 等环境参数，再上传到 `/usr/local/tlias-app`。先在前台观察能否正常启动：

```bash
cd /usr/local/tlias-app
java -jar app.jar
```

停止前台进程后，可按课件使用 nohup 在后台启动：

```bash
nohup java -jar app.jar > tlias.log 2>&1 &
tail -f tlias.log
ps -ef | grep '[a]pp.jar'
```

`>` 覆盖目标文件，`>>` 追加；`2>&1` 将标准错误重定向到当前标准输出，顺序不可随便倒置；`&` 后台执行；nohup 使进程忽略挂断信号，**不是开机自启或完整服务管理器**。长期运行宜额外配置 systemd 等进程管理，这是扩展内容。

关闭时先确认 PID 属于目标应用，再 `kill PID` 发送 TERM，让程序有机会清理；不要把 `kill -9` 作为第一步。升级前还要规划配置、日志与备份，不能只把新 jar 覆盖旧文件就认定升级完成。

<a id="s10"></a>

## 10. 部署排查与课件对应

| 问题 | 检查顺序 |
| --- | --- |
| Nginx 默认页仍出现 | 上传位置是否是当前实例 root、是否有缓存、是否重载 |
| 子路由刷新 404 | try_files 回退及部署 base |
| API 404 | /api 前缀是否按预期去掉、后端路径 |
| API 502 | jar 进程、监听地址/端口、Nginx 错误日志 |
| 数据库连接失败 | MySQL 服务、账号 host、权限、驱动、URL |
| UnsupportedClassVersionError | 编译目标和运行 JDK 是否匹配 |
| SSH 能连但业务超时 | 应用监听、防火墙 zone、安全组 |

| 页码 | 本文位置 |
| --- | --- |
| 1—17 | Linux、虚拟机、网络、SSH |
| 18—21 | 目录与路径 |
| 22—29 | 命令与目录操作 |
| 30—39 | 文件查看、复制移动 |
| 40—51 | tar、Vim、find/grep |
| 52—63 | 安装方式、JDK、MySQL、防火墙、Nginx |
| 64—70 | 前后端部署、重定向与进程 |

自测：/ 与 /root 有何区别？tar 指定 hello 会打包整个当前目录吗？为什么 Windows 的 E 盘路径不能直接给远程 Linux 使用？为什么 nohup 后台启动不等于开机自启？
