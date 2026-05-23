# ling-picture-backend

图片协同管理平台后端（Spring Boot 3 + MyBatis-Plus + Redis + Sa-Token）。

## 技术栈

- Java 17 · Spring Boot 3.5
- MySQL 8 · Redis 7
- 腾讯云 COS（对象存储）
- WebSocket 协同编辑 · SpringDoc Swagger

## 快速开始

克隆仓库后，安装 [Docker Desktop](https://www.docker.com/products/docker-desktop/) 即可启动依赖服务。

### 1. Docker 启动 MySQL + Redis（推荐日常开发）

```bash
# Windows
copy .env.example .env

# Linux / macOS
cp .env.example .env

docker compose up -d
```

- MySQL：`localhost:3307`，库名 `ling_picture`
- Redis：`localhost:6379`
- 首次启动会自动执行 `sql/docker/01-schema.sql`

数据库连接说明见 [sql/docker/README.md](sql/docker/README.md)。

> 若本机 6379 端口已被占用，在 `.env` 里把 `REDIS_HOST_PORT` 改为 `6380`，并在 `application-local.yml` 里同步修改 Redis 端口。

复制本地配置：

```bash
cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
```

在 IDE 中运行 `LingPictureBackendApplication`，激活 `local` profile：

```
-Dspring.profiles.active=local
```

`application-local.yml` 已在 `.gitignore` 中，不会提交到 Git。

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
| `MYSQL_HOST_PORT` | 宿主机 MySQL 映射端口 | `3307` |
| `REDIS_HOST_PORT` | 宿主机 Redis 映射端口 | `6379` |
| `COS_SECRET_ID` / `COS_SECRET_KEY` | 腾讯云 COS | 空（上传需配置） |

## 项目结构

```
src/main/java/com/ling/lingpicturebackend/
  controller/    # REST API
  service/       # 业务逻辑
  manager/       # COS、缓存、WebSocket
sql/
  docker/        # Docker 首次初始化 SQL
  tag_category.sql  # 标签/分类增量迁移脚本
```

## 开发

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## License

MIT
