# ling-picture-backend

图片协同管理平台后端（Spring Boot 3 + MyBatis-Plus + Redis + Sa-Token）。

## 技术栈

- Java 17 · Spring Boot 3.5
- MySQL 8 · Redis 7
- 腾讯云 COS（对象存储）
- WebSocket 协同编辑 · SpringDoc Swagger

## 快速开始（推荐：Docker）

不依赖小皮 / phpStudy，克隆后只需安装 [Docker Desktop](https://www.docker.com/products/docker-desktop/)。

### 1. Docker 启动 MySQL + Redis（推荐日常开发）

```bash
copy .env.example .env
docker compose up -d
```

- MySQL：`localhost:3307`，库名 `ling_picture`
- Redis：`localhost:6379`（由 Docker 映射，无需单独安装 Redis）
- 首次启动会自动执行 `sql/docker/01-schema.sql`

**IDEA 数据库工具请连 `ling_picture` @ `localhost:3307`**（不是小皮的 `yu_picture` @ `3306`），详见 [sql/docker/README.md](sql/docker/README.md)。

> 若本机已占用 6379 端口，在 `.env` 里把 `REDIS_HOST_PORT` 改为 `6380`，并在 `application-local.yml` 里同步修改 Redis 端口。

复制本地配置：

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

在 IDEA 运行 `LingPictureBackendApplication`，VM 选项或环境变量：

```
-Dspring.profiles.active=local
```

或在 `application-local.yml` 同目录生效（`application-local.yml` 已被 git 忽略）。

### 2. Docker 一键启动后端 + MySQL + Redis

```bash
copy .env.example .env
# 填写 COS_SECRET_ID / COS_SECRET_KEY / COS_BUCKET / COS_HOST
docker compose --profile app up -d --build
```

- API：`http://localhost:8123/api`
- Swagger：`http://localhost:8123/api/swagger-ui.html`
- 健康检查：`http://localhost:8123/api/health`

### 默认账号（仅 Docker 全新库）

| 账号 | 密码 | 角色 |
|------|------|------|
| admin | 12345678 | admin |

生产环境请立即修改密码。

## 从小皮 / phpStudy 迁移数据

你的旧库一般是 `yu_picture`，可以这样迁到 Docker：

1. 小皮面板 → 数据库工具 → 导出 `yu_picture` 为 `.sql`
2. 启动 Docker：`docker compose up -d`
3. 导入（示例，按你的 `.env` 改端口和密码）：

```bash
docker exec -i ling-picture-mysql mysql -uling -pling123456 ling_picture < yu_picture_backup.sql
```

若 SQL 里带 `CREATE DATABASE yu_picture`，可先全文替换为 `ling_picture` 再导入。

本地 IDEA 仍连小皮时：在 `application-local.yml` 里把库名改回 `yu_picture` 即可，与 Docker 方案互不冲突。

## 配置说明

| 文件 | 用途 |
|------|------|
| `application.yml` | 默认配置（可被环境变量覆盖） |
| `application-local.yml` | 本机私密配置（不提交 Git） |
| `application-docker.yml` | 容器内 profile `docker` |
| `.env` | Docker Compose 环境变量（不提交 Git） |

### 环境变量（常用）

| 变量 | 说明 | 默认 |
|------|------|------|
| `DB_NAME` | 数据库名 | `ling_picture` |
| `DB_USERNAME` / `DB_PASSWORD` | 数据库账号 | `ling` / `ling123456` |
| `MYSQL_HOST_PORT` | 宿主机映射端口 | `3307` |
| `REDIS_HOST_PORT` | Redis 映射到宿主机的端口 | `6379` |
| `COS_SECRET_ID` / `COS_SECRET_KEY` | 腾讯云 COS | 空（上传需配置） |

## 项目结构

```
src/main/java/com/ling/lingpicturebackend/
  controller/    # REST API
  service/       # 业务逻辑
  manager/       # COS、缓存、WebSocket
sql/
  docker/        # Docker 首次初始化 SQL
  tag_category.sql  # 旧库增量迁移脚本
```

## 开发

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## License

MIT（可按需修改）
