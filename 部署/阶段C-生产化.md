# 阶段 C：生产化

> 对应总计划：[部署能力提升计划](部署能力提升计划.md)
> 时间：第 5~6 周 ｜ 前置：阶段 B 验收全部通过
> 本阶段目标：**改一行代码 → 10 分钟内自动上线；发一个坏版本 → 自动回滚且用户基本无感。**

## 1. 前置条件

- [ ] 代码在 GitHub / GitLab 上
- [ ] 服务器能拉取镜像（镜像仓库已登录）
- [ ] 有一套能跑的压测目标（如首页 + 一个核心接口）

## 2. 任务清单

### 2.1 CI：push 即测试 + 构建

```yaml
# .github/workflows/deploy.yml 结构
on: push
jobs:
  test:    # mvn test / npm test
  build:   # docker build -t registry/app:${sha}
  push:    # docker push
  deploy:  # ssh 到服务器执行发布脚本
```

- [ ] 测试不过不构建
- [ ] 镜像 tag 用 `git sha`，`latest` 只做别名
- [ ] 构建缓存（`cache-from/to`）开启，构建时间可接受

### 2.2 CD：发布与回滚

```bash
# 发布脚本要点
1. 记录当前运行镜像 tag（回滚锚点）
2. 拉新镜像
3. up -d
4. 健康检查轮询（最多 60s）
5. 失败 → 用旧 tag 重新 up -d
```

- [ ] 发布前自动 `backup_pg.sh`
- [ ] 健康检查失败自动回滚
- [ ] 回滚过程有日志、有耗时记录

### 2.3 压测

```bash
k6 run --vus 20 --duration 1m script.js
```

- [ ] 记录 P95、错误率、CPU/内存曲线
- [ ] 找出瓶颈：CPU / DB 连接 / 单实例 / 慢 SQL
- [ ] 写清「当前配置能扛多少 QPS」

### 2.4 日志与安全

- [ ] 容器日志集中（Loki 或云日志），保留 7~30 天
- [ ] `trivy image` 扫描，高危为 0 或已评估
- [ ] 依赖漏洞扫描（`mvn dependency-check` / `npm audit`）
- [ ] 服务器上的 `.env` 权限 600，不进仓库

## 3. 参考资料（只看这几节）

| 资源 | 看哪部分 | 链接 |
| --- | --- | --- |
| ★ GitHub Actions 文档 | workflow 语法、secrets、matrix | https://docs.github.com/en/actions |
| ★ docker/build-push-action | 构建缓存、多平台 | https://github.com/docker/build-push-action |
| GitHub Actions 部署示例 | ssh 部署、环境变量 | https://docs.github.com/en/actions/deployment |
| ★ k6 文档 | 脚本、阈值、结果指标 | https://grafana.com/docs/k6/latest/ |
| Trivy 文档 | 镜像扫描、退出码 | https://trivy.dev/latest/docs/ |
| Loki 文档 | 日志采集与查询 | https://grafana.com/docs/loki/latest/ |
| Prometheus 文档 | 指标类型、抓取配置 | https://prometheus.io/docs/introduction/overview/ |
| Grafana 文档 | 面板、告警 | https://grafana.com/docs/grafana/latest/ |
| 12-Factor App | 构建/发布/运行分离 | https://12factor.net/build-release-run |

## 4. 成果物

| 成果 | 形式 | 放在哪 | 完成标准 |
| --- | --- | --- | --- |
| CI/CD 流水线 | YAML | 仓库 `.github/workflows/` | 一次 push 全自动 |
| 发布/回滚脚本 | Shell | `scripts/` | 失败自动切回 |
| 压测报告 | 文档 + 图 | 本文件第 6 节 | 有 P95、错误率、瓶颈结论 |
| 运维手册 v2 | 文档 | 本文件第 6 节 | 含回滚与排障 |
| 安全扫描记录 | 报告 | 本文件第 6 节 | 高危为 0 或有处置 |

## 5. 验收标准（必须带数字）

- [ ] 一次提交到上线 **≤ 10 分钟**，全程无手工
- [ ] 故意发布坏版本，**≤ 3 分钟**自动回滚，错误率回落
- [ ] 压测报告能指出瓶颈，并给出「当前上限 QPS」
- [ ] 镜像高危漏洞 **0**（或有明确豁免理由）
- [ ] 任意一次线上问题能用日志 + 指标定位到服务

## 6. 我的记录（可复习）

**流水线指标**

| 指标 | 实测 |
| --- | --- |
| 测试耗时 | |
| 构建耗时（含缓存） | |
| 推送到上线总耗时 | |
| 回滚耗时 | |
| 一次部署的镜像大小 | |

**压测结果**

| 场景 | VU | QPS | P95 | 错误率 | CPU | 内存 |
| --- | --- | --- | --- | --- | --- | --- |
| 基线 | | | | | | |
| 加缓存后 | | | | | | |

**瓶颈结论**

```text
（一句话：瓶颈在 ___，证据是 ___，下一步优化 ___）
```

**排障速查（自己写）**

```text
1. 看服务是否在跑：
2. 看最近日志：
3. 看资源占用：
4. 看数据库连接数：
5. 回滚到上一版：
```

## 7. 踩坑记录

| 现象 | 原因 | 修法 |
| --- | --- | --- |
| | | |

## 8. 复盘三问

1. 自动回滚的触发条件是什么？如果健康检查本身误判，会发生什么？
2. 压测出的瓶颈，和你直觉中的瓶颈一致吗？不一致说明什么？
3. 现在的发布流程里，还有哪一步「只有你会做」？怎么变成文档或脚本？

## 9. 进入阶段 D 的准入门槛

- [ ] 全自动发布 + 自动回滚都演练过
- [ ] 有带数字的压测报告
- [ ] 能说清「这个项目现在为什么（不）需要 K8s」
