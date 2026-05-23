// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 应用AI识别结果 将AI生成的简介、标签和分类应用到图片 POST /picture/ai/apply */
export async function applyAiResult(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.applyAiResultParams,
  body: API.AiRecognizePictureResult,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/picture/ai/apply', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    params: {
      ...params,
    },
    data: body,
    ...(options || {}),
  })
}

/** AI识别图片 上传图片后调用AI服务生成简介、标签和分类 POST /picture/ai/recognize */
export async function aiRecognizePicture(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.aiRecognizePictureParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseAiRecognizePictureResult>('/picture/ai/recognize', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 手动刷新图片缓存 清除所有图片列表缓存，确保数据一致性，仅管理员可用 POST /picture/cache/refresh */
export async function refreshPictureCache(options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/picture/cache/refresh', {
    method: 'POST',
    ...(options || {}),
  })
}

/** 查看缓存开关状态 管理员查看当前缓存是否开启 GET /picture/cache/status */
export async function getCacheStatus(options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/picture/cache/status', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 删除图片 删除图片 POST /picture/delete */
export async function deletePicture(
  body: API.PictureDeleteRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/picture/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 编辑图片信息 修改图片元数据 POST /picture/edit */
export async function editPicture(body: API.PictureEditRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/picture/edit', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 批量编辑图片 批量更新图片分类、标签、简介 POST /picture/edit/batch */
export async function editPictureByBatch(
  body: API.PictureEditByBatchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/picture/edit/batch', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 管理员查看图片详情 查看图片完整信息，包含系统字段 GET /picture/get */
export async function getPictureById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPictureByIdParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePicture>('/picture/get', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 查看图片详情 查看图片信息及上传者信息 GET /picture/get/vo */
export async function byId(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.ByIdParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePictureVO>('/picture/get/vo', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 管理员分页查询图片 后台管理用，返回原始数据 POST /picture/list/page */
export async function listPictureByPage(
  body: API.PictureQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePicture>('/picture/list/page', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 分页查询图片列表 前端展示用，返回脱敏数据 POST /picture/list/page/vo */
export async function listPictureVoByPage(
  body: API.PictureQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePictureVO>('/picture/list/page/vo', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 分页查询图片列表（带多级缓存） 前端展示用，返回脱敏数据，使用本地缓存 + Redis 二级缓存加速（受开关控制） POST /picture/list/page/vo/cache */
export async function listPictureVoByPageWithCache(
  body: API.PictureQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePictureVO>('/picture/list/page/vo/cache', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 创建扩图任务 调用阿里云AI服务创建图片扩图任务 POST /picture/out_painting/create_task */
export async function createPictureOutPaintingTask(
  body: API.CreatePictureOutPaintingTaskRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseCreateOutPaintingTaskResponse>(
    '/picture/out_painting/create_task',
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      data: body,
      ...(options || {}),
    }
  )
}

/** 查询扩图任务 查询阿里云AI服务的扩图任务状态和结果 GET /picture/out_painting/get_task */
export async function getPictureOutPaintingTask(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPictureOutPaintingTaskParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseGetOutPaintingTaskResponse>('/picture/out_painting/get_task', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 刷新图片主色调 为空间内所有图片添加主色调 POST /picture/refresh/color */
export async function refreshPictureColor(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.refreshPictureColorParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseInteger>('/picture/refresh/color', {
    method: 'POST',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 图片审核 管理员审核图片 POST /picture/review */
export async function doReviewPicture(
  body: API.PictureReviewRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/picture/review', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 根据颜色搜索图片 根据图片主色调搜索图片 POST /picture/search/color */
export async function searchPictureByColor(
  body: API.SearchPictureByPictureRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListPictureVO>('/picture/search/color', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 获取预设标签和分类 返回固定的标签和分类选项，便于用户筛选 GET /picture/tag_category */
export async function listPictureTagCategory(options?: { [key: string]: any }) {
  return request<API.BaseResponsePictureTagCategory>('/picture/tag_category', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 更新图片 更新图片元数据 POST /picture/update */
export async function updatePicture(
  body: API.PictureUpdateRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/picture/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 上传图片 上传图片到 COS 并记录到数据库，支持新增和更新 POST /picture/upload */
export async function uploadPicture(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.uploadPictureParams,
  body: {
    pictureUploadRequest?: API.PictureUploadRequest
  },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePictureVO>('/picture/upload', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    params: {
      ...params,
    },
    data: body,
    ...(options || {}),
  })
}

/** 批量抓取上传图片 管理员通过搜索引擎批量抓取图片并上传，仅管理员可用 POST /picture/upload/batch */
export async function uploadPictureByBatch(
  body: API.PictureUploadByBatchRequeset,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListPictureVO>('/picture/upload/batch', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 通过URL上传图片 通过URL上传图片到 COS 并记录到数据库 POST /picture/upload/url */
export async function uploadPictureByUrl(
  body: API.PictureUploadRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePictureVO>('/picture/upload/url', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
