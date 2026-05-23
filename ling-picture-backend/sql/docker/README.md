# 数据库脚本说明

## 表清单（与 Java 实体一一对应）

| 表 | 实体 | 主键策略 |
|----|------|----------|
| `user` | User | ASSIGN_ID（雪花） |
| `picture` | Picture | ASSIGN_ID |
| `space` | Space | AUTO |
| `space_user` | SpaceUser | AUTO |
| `tag` | Tag | ASSIGN_ID |
| `category` | Category | ASSIGN_ID |

无表：`PictureTagCategory`（仅接口返回用，标签/分类列表见 `GET /picture/tag_category` 或 tag/category 表）

## Docker 自动初始化

`docker compose up -d` 首次创建卷时执行 `01-schema.sql`。

## 手动重建（会清空数据）

```bash
docker compose down -v
docker compose up -d
```

## 仅重跑 SQL（保留卷）

```bash
docker exec -i ling-picture-mysql mysql -uling -pling123456 ling_picture < sql/docker/01-schema.sql
```

## IDEA 数据源

| 项 | 值 |
|----|-----|
| Host | `localhost` |
| Port | **3307**（不是 3306） |
| Database | **ling_picture**（不是 yu_picture） |
| User | `ling` |
| Password | `ling123456` |
