# ling-picture

图片协同管理平台（前后端 monorepo）。

## 目录结构

```
ling-picture/
├── ling-picture-backend/   # Spring Boot 后端
├── ling-picture-frontend/  # Vue 3 前端
└── README.md
```

## 本地开发

### Docker（MySQL + Redis）

在 **项目根目录** 或 `ling-picture-backend/` 下均可：

```powershell
cd D:\IDEA\ling-picture
copy ling-picture-backend\.env.example ling-picture-backend\.env
docker compose up -d
```

- MySQL：`localhost:3307`，库 `ling_picture`
- Redis：`localhost:6379`

1. 后端详情：见 [ling-picture-backend/README.md](ling-picture-backend/README.md)
2. 前端：

```bash
cd ling-picture-frontend
npm install
npm run dev
```

## 旧路径清理

复制完成后，请 **关闭 Cursor/IDEA**，再手动删除（确认新目录正常后）：

- `D:\IDEA\yu-picture-backend`
- `D:\IDEA\VUE1\yu-picture-fronted`

并在 IDE 中 **重新打开** `D:\IDEA\ling-picture`。
