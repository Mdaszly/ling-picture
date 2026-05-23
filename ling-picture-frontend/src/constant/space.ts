// 空间级别枚举
export const SPACE_LEVEL_ENUM = {
  COMMON: 0,
  PROFESSIONAL: 1,
  FLAGSHIP: 2,
} as const;

// 空间级别文本映射
export const SPACE_LEVEL_MAP: Record<number, string> = {
  0: '普通版',
  1: '专业版',
  2: '旗舰版',
};

// 空间级别选项映射
export const SPACE_LEVEL_OPTIONS = Object.keys(SPACE_LEVEL_MAP).map((key) => {
  const value = Number(key);
  return {
    label: SPACE_LEVEL_MAP[value],
    value,
  };
});

// 空间类型枚举
export const SPACE_TYPE_ENUM = {
  PRIVATE: 0,
  TEAM: 1,
} as const;

// 空间类型文本映射
export const SPACE_TYPE_MAP: Record<number, string> = {
  0: '私有空间',
  1: '团队空间',
};

// 空间类型选项映射
export const SPACE_TYPE_OPTIONS = Object.keys(SPACE_TYPE_MAP).map((key) => {
  const value = Number(key);
  return {
    label: SPACE_TYPE_MAP[value],
    value,
  };
});

// 空间权限枚举
export const SPACE_PERMISSION_ENUM = {
  SPACE_USER_MANAGE: 'space_user_manage',
  PICTURE_UPLOAD: 'picture_upload',
  PICTURE_DELETE: 'picture_delete',
  PICTURE_EDIT: 'picture_edit',
} as const;

// 空间角色枚举
export const SPACE_ROLE_ENUM = {
  ADMIN: 'admin',
  EDITOR: 'editor',
  VIEWER: 'viewer',
} as const;

// 空间角色选项映射
export const SPACE_ROLE_OPTIONS = [
  {
    label: '管理员',
    value: SPACE_ROLE_ENUM.ADMIN,
  },
  {
    label: '编辑者',
    value: SPACE_ROLE_ENUM.EDITOR,
  },
  {
    label: '查看者',
    value: SPACE_ROLE_ENUM.VIEWER,
  },
] as const;