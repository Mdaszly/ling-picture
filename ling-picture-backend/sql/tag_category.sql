-- 旧库增量迁移脚本（仅当你从小皮 yu_picture 升级、且表已存在但缺字段时使用）
-- 全新环境请直接用 sql/docker/01-schema.sql，不要执行本文件

-- 若缺少 tag / category 表，请改用 docker/01-schema.sql 全量初始化

-- 以下为历史 ALTER，按需取消注释执行：

-- ALTER TABLE picture ADD COLUMN reviewStatus INT DEFAULT 0 NOT NULL COMMENT '审核状态';
-- ALTER TABLE picture ADD COLUMN reviewMessage VARCHAR(512) NULL;
-- ALTER TABLE picture ADD COLUMN reviewerId BIGINT NULL;
-- ALTER TABLE picture ADD COLUMN reviewTime DATETIME NULL;
-- CREATE INDEX idx_reviewStatus ON picture (reviewStatus);
-- ALTER TABLE picture ADD COLUMN thumbnailUrl varchar(512) NULL;
-- ALTER TABLE picture ADD COLUMN spaceId bigint NULL;
-- CREATE INDEX idx_spaceId ON picture (spaceId);
-- ALTER TABLE picture ADD COLUMN picColor varchar(32) NULL;
-- ALTER TABLE space ADD COLUMN spaceType int DEFAULT 0 NOT NULL;
-- CREATE INDEX idx_spaceType ON space (spaceType);
