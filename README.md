# ling-picture

图片协同管理平台（前后端 monorepo）。

## 目录结构

```
ling-picture/
├── ling-picture-backend/   # Spring Boot 后端
├── ling-picture-frontend/  # Vue 3 前端
└── README.md
```

## 快速开始

### 1. 启动 MySQL + Redis（Docker）

在项目根目录或 `ling-picture-backend/` 下执行：

```bash
# Windows
copy ling-picture-backend\.env.example ling-picture-backend\.env

# Linux / macOS
cp ling-picture-backend/.env.example ling-picture-backend/.env

docker compose up -d
```

- MySQL：`localhost:3307`，库名 `ling_picture`
- Redis：`localhost:6379`

### 2. 启动后端

详见 [ling-picture-backend/README.md](ling-picture-backend/README.md)。

### 3. 启动前端

```bash
cd ling-picture-frontend
npm install
npm run dev
```

前端开发服务器默认 `http://localhost:5173`，API 通过 Vite 代理转发至 `http://localhost:8123`。

## 技术栈概览

| 层级 | 技术 |
|------|------|
| 前端 | Vue 3 · Vite · Ant Design Vue · Pinia · ECharts |
| 后端 | Spring Boot 3 · MyBatis-Plus · Redis · Sa-Token · WebSocket |
| 存储 | MySQL 8 · 腾讯云 COS |
