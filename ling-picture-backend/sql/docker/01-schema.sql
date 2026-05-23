-- =============================================================================
-- ling-picture-backend 数据库初始化（Docker 首次启动自动执行）
-- 库名由 MYSQL_DATABASE 决定，默认 ling_picture
--
-- 实体对照（CodeGraph / Mapper 共 6 张表）:
--   user, picture, space, space_user, tag, category
-- PictureTagCategory 仅为接口 DTO，无对应表
-- =============================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------- user (IdType.ASSIGN_ID)
DROP TABLE IF EXISTS `space_user`;
DROP TABLE IF EXISTS `picture`;
DROP TABLE IF EXISTS `space`;
DROP TABLE IF EXISTS `tag`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `user`;

CREATE TABLE `user`
(
    `id`           bigint       NOT NULL COMMENT 'id',
    `userAccount`  varchar(256) NOT NULL COMMENT '账号',
    `userPassword` varchar(512) NOT NULL COMMENT '密码',
    `userName`     varchar(256)          DEFAULT NULL COMMENT '用户昵称',
    `userAvatar`   varchar(1024)         DEFAULT NULL COMMENT '用户头像',
    `userProfile`  varchar(512)          DEFAULT NULL COMMENT '用户简介',
    `userRole`     varchar(256) NOT NULL DEFAULT 'user' COMMENT 'user/admin',
    `editTime`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '编辑时间',
    `createTime`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updateTime`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `isDelete`     tinyint      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_userAccount` (`userAccount`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '用户';

-- 默认管理员 admin / 12345678（盐: UserConstant.PASSWORD_SALT）
INSERT INTO `user` (`id`, `userAccount`, `userPassword`, `userName`, `userRole`)
VALUES (1, 'admin', '33c9bdc65a65f466ebe8c7f16be5ebda', '管理员', 'admin');

-- ----------------------------------------------------------------------------- picture (IdType.ASSIGN_ID)
CREATE TABLE `picture`
(
    `id`            bigint       NOT NULL COMMENT 'id',
    `url`           varchar(512) NOT NULL COMMENT '图片 url',
    `thumbnailUrl`  varchar(512)          DEFAULT NULL COMMENT '缩略图 url',
    `name`          varchar(128)          DEFAULT NULL COMMENT '名称',
    `introduction`  varchar(512)          DEFAULT NULL COMMENT '简介',
    `category`      varchar(64)           DEFAULT NULL COMMENT '分类',
    `tags`          varchar(512)          DEFAULT NULL COMMENT '标签 JSON',
    `picSize`       bigint                DEFAULT NULL COMMENT '体积',
    `picWidth`      int                   DEFAULT NULL COMMENT '宽',
    `picHeight`     int                   DEFAULT NULL COMMENT '高',
    `picScale`      double                DEFAULT NULL COMMENT '宽高比',
    `picFormat`     varchar(32)           DEFAULT NULL COMMENT '格式',
    `userId`        bigint       NOT NULL COMMENT '上传用户',
    `spaceId`       bigint                DEFAULT NULL COMMENT '空间 id，空=公共图库',
    `createTime`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `editTime`      datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updateTime`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `reviewStatus`  int          NOT NULL DEFAULT 0 COMMENT '0待审 1通过 2拒绝',
    `reviewMessage` varchar(512)          DEFAULT NULL,
    `reviewerId`    bigint                DEFAULT NULL,
    `reviewTime`    datetime              DEFAULT NULL,
    `picColor`      varchar(32)           DEFAULT NULL COMMENT '主色调',
    `isDelete`      tinyint      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_userId` (`userId`),
    KEY `idx_reviewStatus` (`reviewStatus`),
    KEY `idx_spaceId` (`spaceId`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '图片';

-- ----------------------------------------------------------------------------- space (IdType.AUTO)
CREATE TABLE `space`
(
    `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT 'id',
    `spaceName`  varchar(128)          DEFAULT NULL COMMENT '空间名称',
    `spaceLevel` int          NOT NULL DEFAULT 0 COMMENT '0普通 1专业 2旗舰',
    `spaceType`  int          NOT NULL DEFAULT 0 COMMENT '0私有 1团队',
    `maxSize`    bigint       NOT NULL DEFAULT 0,
    `maxCount`   bigint       NOT NULL DEFAULT 0,
    `totalSize`  bigint       NOT NULL DEFAULT 0,
    `totalCount` bigint       NOT NULL DEFAULT 0,
    `userId`     bigint       NOT NULL COMMENT '创建者',
    `createTime` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `editTime`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updateTime` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `isDelete`   tinyint      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_userId` (`userId`),
    KEY `idx_spaceName` (`spaceName`),
    KEY `idx_spaceLevel` (`spaceLevel`),
    KEY `idx_spaceType` (`spaceType`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '空间';

-- ----------------------------------------------------------------------------- space_user (IdType.AUTO)
CREATE TABLE `space_user`
(
    `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT 'id',
    `spaceId`    bigint       NOT NULL,
    `userId`     bigint       NOT NULL,
    `spaceRole`  varchar(128) NOT NULL DEFAULT 'viewer' COMMENT 'viewer/editor/admin',
    `createTime` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updateTime` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_spaceId_userId` (`spaceId`, `userId`),
    KEY `idx_spaceId` (`spaceId`),
    KEY `idx_userId` (`userId`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '空间成员';

-- ----------------------------------------------------------------------------- tag (IdType.ASSIGN_ID)
CREATE TABLE `tag`
(
    `id`         bigint       NOT NULL COMMENT 'id',
    `name`       varchar(128) NOT NULL,
    `category`   varchar(64)           DEFAULT NULL,
    `userId`     bigint       NOT NULL,
    `useCount`   int          NOT NULL DEFAULT 0,
    `createTime` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updateTime` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `isDelete`   tinyint      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`),
    KEY `idx_useCount` (`useCount`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '标签';

INSERT INTO `tag` (`id`, `name`, `category`, `userId`, `useCount`)
VALUES (101, '热门', '通用', 1, 0),
       (102, '搞笑', '通用', 1, 0),
       (103, '生活', '通用', 1, 0),
       (104, '高清', '质量', 1, 0),
       (105, '艺术', '风格', 1, 0),
       (106, '校园', '场景', 1, 0),
       (107, '背景', '用途', 1, 0),
       (108, '简历', '用途', 1, 0),
       (109, '创意', '风格', 1, 0),
       (110, '风景', '内容', 1, 0),
       (111, '人物', '内容', 1, 0);

-- ----------------------------------------------------------------------------- category (IdType.ASSIGN_ID)
CREATE TABLE `category`
(
    `id`          bigint       NOT NULL COMMENT 'id',
    `name`        varchar(128) NOT NULL,
    `description` varchar(512)          DEFAULT NULL,
    `userId`      bigint       NOT NULL,
    `useCount`    int          NOT NULL DEFAULT 0,
    `createTime`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updateTime`  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `isDelete`    tinyint      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`),
    KEY `idx_useCount` (`useCount`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '分类';

INSERT INTO `category` (`id`, `name`, `description`, `userId`, `useCount`)
VALUES (201, '模板', '设计模板类图片', 1, 0),
       (202, '电商', '电商相关图片', 1, 0),
       (203, '表情包', '表情包图片', 1, 0),
       (204, '素材', '设计素材', 1, 0),
       (205, '海报', '海报设计', 1, 0),
       (206, '插画', '插画作品', 1, 0),
       (207, '摄影', '摄影作品', 1, 0);

SET FOREIGN_KEY_CHECKS = 1;
