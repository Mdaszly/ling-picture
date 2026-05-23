/**
 * 格式化文件大小
 * @param size
 */
export const formatSize = (size?: number) => {
  if (!size) return '未知'
  if (size < 1024) return size + ' B'
  if (size < 1024 * 1024) return (size / 1024).toFixed(2) + ' KB'
  return (size / (1024 * 1024)).toFixed(2) + ' MB'
}

/**
 * 下载图片
 * @param url 图片下载地址
 * @param fileName 要保存为的文件名
 */
export function downloadImage(url?: string, fileName?: string) {
  if (!url) {
    return
  }
  saveAs(url, fileName)
}

/**
 * 保存文件
 * @param url 文件下载地址
 * @param fileName 要保存为的文件名
 */
function saveAs(url: string, fileName?: string) {
  // 创建一个a标签
  const link = document.createElement('a')
  link.href = url
  // 设置下载的文件名
  link.download = fileName || 'image.jpg'
  // 触发点击事件
  link.click()
}