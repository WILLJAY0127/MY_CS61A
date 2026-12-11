---
title: MySQL healthcheck 解析：它测的不是你以为的那件事
tags:
  - 类型/笔记
  - 领域/部署
  - 领域/数据
  - 场景/个人项目
  - 状态/已完成
created: 2026-12-11
updated: 2026-12-11
status: 已完成
---

# MySQL healthcheck 解析

> **一句话结论**：`mysqladmin ping` 只回答「MySQL 进程还在应答吗」，**连密码错了都返回 0**。它能挡住「数据库还没起好」，挡不住「账号错、库不存在、连上就超时」。而且 `-h localhost` 走的是 Unix socket 不是 TCP，在首次初始化阶段会**提前判定健康**。真正兜住运行时故障的是应用侧的重试，不是 Compose。

## 一、逐字段拆开看

```yaml
healthcheck:
  test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
  interval: 5s
  timeout: 5s
  retries: 5
```

| 字段 | 真实语义 | 容易误解的地方 |
| --- | --- | --- |
| `test` | 在**容器内部**执行的命令，退出码 0 = 健康，非 0 = 失败 | 不是「探端口」，是真的 fork 一个进程去连 |
| `CMD` | exec 形式，**不经 shell**，不做变量展开 | 写 `$MYSQL_PASSWORD` 不会展开，要用 `CMD-SHELL` 且 `$$` 转义 |
| `interval` | 两次检查的间隔 | 不是「总超时」 |
| `timeout` | 单次检查最长等多久，到点直接 kill | 超时算一次失败 |
| `retries` | **连续**失败几次才标记 `unhealthy` | 中间成功一次就清零 |

时间账：判 `unhealthy` 最快约 `retries × interval`（25s），最坏约 `retries × (interval + timeout)`（50s）。

还有两个字段这段没写，但 MySQL 几乎必配：

| 字段 | 为什么必须有 |
| --- | --- |
| `start_period` | 首次启动要初始化数据目录、建库建用户，可能 30s 到几分钟。**这段期间的失败不计入 retries**，否则容器会在初始化还没完时就被判 unhealthy |
| `start_interval` | 引擎 25+ 支持，启动阶段用更短的间隔探测，加快就绪判定（可选） |

## 二、`mysqladmin ping` 到底返回什么

MySQL 官方手册原文：

> `ping` — Check whether the server is available. The return status from `mysqladmin` is 0 if the server is running, 1 if it is not. **This is 0 even in case of an error such as `Access denied`**, because this means that the server is running but refused the connection, which is different from the server not running.

翻译成人话：

```
进程活着 + 能应答握手  →  退出码 0  （哪怕密码错、库不存在）
进程不在 / socket 连不上 →  退出码 1
```

所以这个探针的语义是 **liveness of the server process**，不是 **readiness of your application's connection**。

这也是为什么会出现「healthcheck 绿的，但应用启动报 `Access denied` / `Unknown database`」——探针根本没验账号和库。

## 三、`-h localhost` 是个陷阱

MySQL 客户端对 `localhost` 有特殊处理，官方手册写得很明确：

> On Unix, MySQL programs treat the host name `localhost` specially: the client connects using a **Unix socket file**. … any option that specifies a port number is ignored.

也就是说：

| 写法 | 实际走什么 | 能不能验证 TCP 已就绪 |
| --- | --- | --- |
| `-h localhost` | Unix socket（`/var/run/mysqld/mysqld.sock`） | **不能** |
| `-h 127.0.0.1` | TCP 127.0.0.1:3306 | 能 |

为什么这在容器里会出事：MySQL 官方镜像的 entrypoint 在**首次初始化**时会先起一个临时实例，它只监听 socket、并且用 `--skip-networking` 关掉了网络，跑完初始化脚本才关掉、再起正式实例。

于是：

```
初始化中：socket 已存在 → mysqladmin ping -h localhost 返回 0 → 探针判定 healthy
          但此刻 TCP 3306 还没开，业务连不上
```

用 `-h 127.0.0.1` 就没这个问题：临时实例阶段 TCP 连接被拒，探针老老实实等，直到正式实例起来。

一行改动，去掉一整类「明明 healthy 却连不上」的怪问题。

## 四、三个版本，按你需要选

### 版本 1：只验进程能应答（最省事，也最容易被误读）

```yaml
healthcheck:
  test: ["CMD", "mysqladmin", "ping", "-h", "127.0.0.1", "--silent"]
  interval: 10s
  timeout: 5s
  retries: 5
  start_period: 30s
```

`--silent` 只是不打印 `mysqld is alive`，退出码不变。

### 版本 2：验账号和库都真的可用（推荐）

```yaml
services:
  mysql:
    image: mysql:8.4
    environment:
      MYSQL_DATABASE: app
      MYSQL_USER: app
      MYSQL_PASSWORD: ${DB_PASSWORD}
      MYSQL_ROOT_PASSWORD: ${DB_ROOT_PASSWORD}
    healthcheck:
      test:
        - CMD-SHELL
        - mysql -h 127.0.0.1 -u"$$MYSQL_USER" -p"$$MYSQL_PASSWORD" -D "$$MYSQL_DATABASE" -e 'SELECT 1'
      interval: 10s
      timeout: 5s
      retries: 5
      start_period: 60s
```

三个细节：

1. **必须 `CMD-SHELL`**，`CMD` 不展开 `$MYSQL_USER`。
2. **必须写 `$$`**，因为 Compose 自己会先解析 `$`；`$$` 才是留给容器的字面量。
3. 这一步真的执行了 `SELECT 1`，所以它验证了：TCP 开、账号密码对、`app` 库存在。这三个正是应用启动时最容易踩的。

代价是每次检查会留一条连接记录，`interval: 10s` 足够，别用 5s。

### 版本 3：不想让密码出现在命令行

命令行传 `-p` 会让客户端打印 `Using a password on the command line interface can be insecure` 警告（退出码仍是 0，不影响判定，只是噪音）。用环境变量更干净：

```yaml
      test:
        - CMD-SHELL
        - MYSQL_PWD="$$MYSQL_PASSWORD" mysql -h 127.0.0.1 -u"$$MYSQL_USER" -D "$$MYSQL_DATABASE" -e 'SELECT 1'
```

## 五、`depends_on` 的边界：只管启动，不管运行

你贴的这段补丁方向对，但结论要修正一下：

```yaml
depends_on:
  mysql:
    condition: service_healthy
    restart: true
```

Compose 官方文档对 `restart: true` 的原文是：

> `restart: true` ensures that if `db` is updated or restarted **due to an explicit Compose operation**, for example `docker compose restart`, the `web` service is also restarted automatically.

关键词是 **explicit Compose operation**。它不覆盖「MySQL 容器自己崩了、被 Docker 守护进程按 `restart: unless-stopped` 拉起来」这种情况——那时 Compose 根本不在场。

把各种情况摊开：

| 场景 | Compose 会做什么 | 应用会怎样 |
| --- | --- | --- |
| `compose up` 时 MySQL 还没 healthy | 等它 healthy，再创建应用容器 | 不会被提前拉起 |
| 运行中 MySQL 变 `unhealthy` | **什么都不做**。`unhealthy` 只是个状态标签 | 应用继续跑，连接池开始报错 |
| MySQL 容器崩溃，被 restart policy 拉起 | 不介入 | 应用不动 |
| 你执行 `docker compose restart mysql`（配了 `restart: true`） | 应用一起重启 | 借此重新建连 |
| 你执行 `docker compose up -d` 重建 MySQL（配了 `restart: true`） | 应用一起重启 | 同上 |

所以准确的说法是：

> `restart: true` 解决的是「**你在 Compose 里主动动了 MySQL 时，别把应用落下**」，不是「MySQL 自己挂了，应用要跟着重启」。

这也是单机 Compose 的定位：它是**启动编排工具**，不是运行时协调器。真想做运行时联动，得上 K8s（探针失败 → 重建 Pod）或者 systemd 这种常驻 supervisor。

## 六、运行时故障该由谁兜

既然 Compose 不管运行时，那 MySQL 半夜重启、主从切换、连接被防火墙掐断时，能救你的只有应用自己。

**连接池层（HikariCP，Spring Boot 默认）**

| 参数 | 默认 | 作用 |
| --- | --- | --- |
| `connectionTimeout` | 30s | 从池里拿连接最多等多久 |
| `validationTimeout` | 5s | 借出前验证连接是否还活着 |
| `maximumPoolSize` | 10 | 池大小 |
| `minIdle` | = maxPoolSize | 保底空闲连接 |
| `keepaliveTime` | 0（关） | 定期探测空闲连接，建议设 30s~5min |

**启动期**最关键的参数：

```yaml
spring:
  datasource:
    hikari:
      initialization-fail-timeout: -1   # 启动时连不上不要直接退出，先起来再重试
      connection-timeout: 3000
      validation-timeout: 2000
      keepalive-time: 60000
```

默认 `initializationFailTimeout=1`，意味着**启动那一刻连不上就直接抛异常、应用起不来**。设成 `-1` 后，应用会正常启动，后续请求再按 `connectionTimeout` 重试——这才是「数据库慢半拍起来也能活」。

**业务层**：写一个带退避的重试（1s、2s、4s…，有上限），只包住「可重试」的异常（连接类），别把业务异常也重试了。

**可观测**：应用自己的 `/actuator/health` 里 `db` 指标才是「业务可用性」的真相，Compose 的 healthy 不是。

## 七、一直 unhealthy 怎么查

```bash
# 1. 当前状态与最后一次输出
docker compose ps

# 2. 最近几次探测的退出码和输出（引擎只保留最近 5 次）
docker inspect --format '{{json .State.Health}}' mysql

# 3. 不带 jq 的版本，直接看日志条目
docker inspect --format '{{range .State.Health.Log}}exit={{.ExitCode}} {{.Output}}{{end}}' mysql

# 4. 进容器手动跑同一条命令，排除「探针写法」问题
docker compose exec mysql mysqladmin ping -h 127.0.0.1
docker compose exec mysql sh -c 'mysql -h 127.0.0.1 -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" -D "$MYSQL_DATABASE" -e "SELECT 1"'
```

排查顺序固定：**先看退出码，再看 stderr，最后手动复现**。`unhealthy` 只告诉你「失败了」，不告诉你「为什么」，`.State.Health.Log` 里的 `Output` 才有原因。

另外两个常见原因：

- **`start_period` 设太短**：首次初始化没跑完就被判死。看 `docker logs mysql` 里有没有 `Initializing database`。
- **`--silent` 之外还加了 `-p` 却没给密码**：`mysqladmin ping -p` 会等终端输入密码，非交互环境下卡住直到 `timeout`，每次都超时。

## 八、参考

- `mysqladmin` 手册（`ping` 的退出码语义，含 Access denied 仍返回 0）：https://dev.mysql.com/doc/refman/8.0/en/mysqladmin.html
- MySQL 连接方式（`localhost` 使用 Unix socket、`--port` 被忽略）：https://dev.mysql.com/doc/refman/8.0/en/connecting.html
- Compose 启动顺序与 `depends_on`（含 `restart: true` 的原文）：https://docs.docker.com/compose/how-tos/startup-order/
- Compose services 参考（`healthcheck.test` / `interval` / `timeout` / `retries` / `start_period`）：https://docs.docker.com/reference/compose-file/services/
- MySQL 官方镜像 entrypoint（首次初始化会起只开 socket 的临时实例）：https://github.com/docker-library/mysql
- HikariCP 配置项：https://github.com/brettwooldridge/HikariCP#configuration-knobs-baby
- Spring Boot 数据源配置：https://docs.spring.io/spring-boot/reference/data/sql.html

访问日期：2026-12-11
