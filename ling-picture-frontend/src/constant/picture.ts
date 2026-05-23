// 审核状态枚举
export const PIC_REVIEW_STATUS_ENUM = {
  REVIEWING: 0, // 待审核
  PASS: 1,      // 通过
  REJECT: 2,    // 拒绝
}

// 审核状态中文映射
export const PIC_REVIEW_STATUS_MAP = {
  0: '待审核',
  1: '通过',
  2: '拒绝',
}

// 审核状态选项（用于下拉框）
export const PIC_REVIEW_STATUS_OPTIONS = Object.keys(PIC_REVIEW_STATUS_MAP).map((key) => {
  return {
    label: PIC_REVIEW_STATUS_MAP[key], // 显示文本
    value: key,                        // 值
  }
})