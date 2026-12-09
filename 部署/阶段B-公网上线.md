# 阶段 B：公网真正上线

> 对应总计划：[部署能力提升计划](部署能力提升计划.md)
> 时间：第 3~4 周 ｜ 前置：阶段 A 验收全部通过
> 本阶段目标：**别人用手机能打开 `https://你的域名`，并且你敢删库演练恢复。**

## 1. 前置条件

- [ ] 阶段 A 的 compose 能一键起
- [ ] 已买云主机（2C4G 起步）和域名
- [ ] **国内主机：第一天就提交备案**（1~2 周，别等做完再办）
- [ ] 想好 RPO / RTO：允许丢多少数据、多久必须恢复

## 2. 任务清单

### 2.1 云主机初始化

```bash
# 用密钥登录后
adduser deploy && usermod -aG sudo deploy
# 禁用 root 密码登录、禁用密码认证（改 /etc/ssh/sshd_config）
ufw allow 22 && ufw allow 80 && ufw allow 443 && ufw enable
timedatectl set-timezone Asia/Shanghai
```

- [ ] 安全组只放 22 / 80 / 443
- [ ] 非 root 部署用户 + 密钥登录
- [ ] fail2ban 防爆破
- [ ] swap 2G（2C4G 跑 PG + Redis 建议开）

### 2.2 部署与 TLS

```bash
git clone <你的仓库> && cd starter-kit
cp .env.example .env && vim .env
docker compose up -d --build

# 证书
sudo certbot --nginx -d yourdomain.com -d www.yourdomain.com
sudo certbot renew --dry-run
```

- [ ] PG / Redis 不映射宿主机端口
- [ ] HTTP 强制跳转 HTTPS
- [ ] HSTS、上传大小限制、反代超时已配

### 2.3 备份与恢复

```bash
# 每日 3 点备份（crontab）
0 3 * * * /opt/starter-kit/scripts/backup_pg.sh >> /var/log/pg-backup.log 2>&1

# 演练：恢复到临时库
docker exec -i pg psql -U app -d postgres -c "CREATE DATABASE restore_test;"
```

- [ ] 每日 `pg_dump -Fc` + 异地（对象存储 / rclone）
- [ ] 保留 7 天
- [ ] 恢复演练做过一次，并核对关键表行数

### 2.4 监控与告警

- [ ] Uptime Kuma 探活（或云监控）
- [ ] 磁盘 > 80%、内存 > 85%、证书 < 14 天 三条告警
- [ ] 告警能真的发到手机/邮箱（测试一次）

## 3. 参考资料（只看这几节）

| 资源 | 看哪部分 | 链接 |
| --- | --- | --- |
| ★ certbot 官方 instructions | 选 Nginx + 你的系统 | https://certbot.eff.org/instructions |
| ★ Let's Encrypt 文档 | 续期、速率限制 | https://letsencrypt.org/docs/ |
| Nginx HTTPS 配置 | `ssl_certificate`、跳转 | https://nginx.org/en/docs/http/configuring_https_servers.html |
| ★ PostgreSQL `pg_dump` | `-Fc`、`-Fd`、并行 | https://www.postgresql.org/docs/current/app-pgdump.html |
| PostgreSQL `pg_restore` | `-d`、`--clean`、校验 | https://www.postgresql.org/docs/current/app-pgrestore.html |
| UFW 防火墙 | 只开必要端口 | https://help.ubuntu.com/community/UFW |
| fail2ban | sshd jail | https://github.com/fail2ban/fail2ban |
| rclone | 备份推到对象存储 | https://rclone.org/docs/ |
| Uptime Kuma | 探活 + 通知 | https://github.com/louislam/uptime-kuma |
| 阿里云备案 | 流程与材料 | https://help.aliyun.com/zh/icp-filing/ |
| 腾讯云备案 | 流程与材料 | https://cloud.tencent.com/document/product/243 |
| 阿里云轻量服务器 | 防火墙、快照 | https://help.aliyun.com/zh/simple-application-server/ |
| 腾讯云轻量服务器 | 防火墙、快照 | https://cloud.tencent.com/document/product/1207 |

## 4. 成果物

| 成果 | 形式 | 放在哪 | 完成标准 |
| --- | --- | --- | --- |
| 可公网访问的地址 | URL | 本文件第 6 节 | 手机 4G 能打开 |
| 恢复演练记录 | 表格 | 本文件第 6 节 | 有耗时、行数核对 |
| 运维手册 | 文档 | 本文件第 6 节 | 部署/重启/备份/回滚各 3 条命令 |
| 上线检查清单 | 勾选记录 | 总计划文末 | 全部打勾 |
| 端口扫描结果 | 截图/文本 | 本文件第 6 节 | 只有 22/80/443 |

## 5. 验收标准（必须带数字）

- [ ] `https://你的域名` 可访问，HTTP 自动跳转，`certbot renew --dry-run` 通过
- [ ] `docker rm -f` 删容器后一键恢复，**数据不丢**
- [ ] 备份恢复到新库 **≤ 30 分钟**，关键表行数一致
- [ ] 外网端口扫描只有 **22 / 80 / 443**
- [ ] 告警测试：拔掉磁盘/让证书临期（模拟）能在 5 分钟内收到通知

## 6. 我的记录（可复习）

**上线信息**

| 项 | 值 |
| --- | --- |
| 域名 | |
| 主机配置 / 厂商 / 地域 | |
| 备案号 / 完成日期 | |
| 证书到期日 | |
| 备份存放位置 | |
| 每日备份大小 | |

**恢复演练记录**

| 项 | 实测 |
| --- | --- |
| 备份文件大小 | |
| 恢复到新库耗时 | |
| 关键表行数（源 / 目标） | |
| 遇到的问题 | |

**端口扫描**

```text
（贴 nmap 或云防火墙截图结论）
```

**运维手册（自己写，三条命令一组）**

```text
部署：
重启：
备份：
回滚：
看日志：
```

## 7. 踩坑记录

| 现象 | 原因 | 修法 |
| --- | --- | --- |
| | | |

## 8. 复盘三问

1. 如果现在数据库磁盘写满，你的第一反应是什么？能不能在 5 分钟内判断是磁盘、连接数还是慢查询？
2. 备份「有」和备份「能恢复」差在哪？这次演练暴露了什么？
3. 上线过程中哪个环节最依赖人工？它能不能变成脚本？

## 9. 进入阶段 C 的准入门槛

- [ ] 公网可访问且 HTTPS 正常
- [ ] 备份 + 恢复演练有记录
- [ ] 三条告警都能真实触达
- [ ] 能背出「部署/重启/备份/回滚」的命令
