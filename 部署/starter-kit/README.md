# starter-kit：把现有前后端项目跑成一套容器

对应 [部署能力提升计划](../部署能力提升计划.md) 的**阶段 A**。跑通后按阶段 B 上线。

## 目录内容

```
starter-kit/
├── docker-compose.yml     # web / api / postgres / redis 四服务
├── backend.Dockerfile     # Spring Boot 多阶段构建
├── frontend.Dockerfile    # Node 构建 → nginx 托管
├── nginx.conf             # 静态托管 + /api 反代 + SSE 关闭缓冲
├── .env.example
└── scripts/
    ├── deploy.sh          # 构建 + 启动 + 健康检查
    ├── backup_pg.sh       # pg_dump + 保留 7 天
    └── restore_pg.sh      # 从备份恢复
```

## 三步适配

### 1. 复制构建文件到项目根目录

```powershell
copy backend.Dockerfile ..\backend\Dockerfile
copy backend.dockerignore ..\backend\.dockerignore
copy frontend.Dockerfile ..\frontend\Dockerfile
copy frontend.dockerignore ..\frontend\.dockerignore
copy nginx.conf ..\frontend\nginx.conf
```

### 2. 生成 .env 并改密码

```powershell
copy .env.example .env
notepad .env
```

必须改：`DB_PASSWORD`、`REDIS_PASSWORD`。同时确认 `FRONTEND_DIR`、`BACKEND_DIR` 指向真实目录。

### 3. 启动

```powershell
bash scripts/deploy.sh
```

浏览器打开 `http://localhost`，接口走 `http://localhost/api/`。

## 按你的技术栈调整

| 情况 | 改哪里 |
| --- | --- |
| 前端产物目录（Vite=`dist` / CRA=`build`） | 已自动兼容：没有 `dist` 就把 `build` 改名 |
| 前端用 pnpm / yarn | 把 `npm ci` 换成 `pnpm i --frozen-lockfile` 等 |
| 没有 `package-lock.json` | 把 `npm ci` 改成 `npm install`，并记得提交锁文件 |
| 后端不是 Maven | 换 build 阶段镜像与命令（Gradle/Node/Go 同理） |
| 后端端口不是 8080 | `nginx.conf` 的 `proxy_pass`、compose 的 healthcheck |
| 没有 actuator | 要么加 `spring-boot-starter-actuator`，要么 healthcheck 改成一个已有 GET 接口 |
| 不需要向量能力 | `pgvector/pgvector:pg16` 可换成 `postgres:16-alpine`，行为一致 |
| 上传目录 | 在 api 服务下加 `volumes: ["./uploads:/app/uploads"]` |

## React 项目需要确认的两点

1. **接口地址要用相对路径**：`axios.create({ baseURL: '/api' })`，不要在代码里写 `http://localhost:8080`。开发环境的 `vite.config.js` 里的 proxy 只在 `npm run dev` 生效，打包后不生效
2. **环境变量是构建期注入**：Vite 用 `VITE_API_BASE_URL`（Dockerfile 已声明），CRA 用 `REACT_APP_*`。改了变量必须重新 build，只重启容器不会生效

## 阶段 A 验收自测

```powershell
# 1. 看健康状态（api/postgres/redis 应为 healthy，web 为 Up）
docker compose ps

# 2. 删容器重建后数据不丢（restart 验证不了持久化，容器和可写层都还在）
docker compose down
docker compose up -d
docker compose exec postgres psql -U app -d app -c "\dt"

# 3. 镜像大小
docker images --format "{{.Repository}} {{.Size}}"

# 4. 日志时间正确
docker compose logs --tail=20 api
```

达标线：全新机器 clone → 可访问 ≤ 30 分钟；删掉容器重建后数据不丢；前端镜像 < 50MB、后端 < 300MB。

## 阶段 B 上线时补的三件事

1. **证书**：宿主机装 nginx 或 caddy，反代到 `127.0.0.1:80`，用 certbot 自动续期
2. **备份**：`crontab -e` 加 `0 3 * * * /opt/myapp/deploy/backup_pg.sh`，再配 rclone 上传对象存储
3. **恢复演练**：拿一份备份执行 `restore_pg.sh`，核对关键表行数，把结果记进上线检查清单

## 常见问题

- **502**：api 没起来或健康检查没过，先 `docker compose logs api`
- **前端刷新 404**：nginx 的 `try_files` 没生效，确认 `nginx.conf` 已复制进镜像
- **数据库连不上**：compose 里用的是服务名 `postgres` 而不是 `localhost`
- **中文乱码**：镜像与数据库都设了 `TZ=Asia/Shanghai`，还乱码就检查连接串 `?useUnicode=true&characterEncoding=utf8`（MySQL 才有此参数，PG 不需要）
