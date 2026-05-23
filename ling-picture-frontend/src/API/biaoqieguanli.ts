// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 创建标签 管理员创建新标签 POST /tag/add */
export async function addTag(body: API.TagAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseLong>('/tag/add', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 删除标签 管理员删除标签 POST /tag/delete */
export async function deleteTag(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/tag/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 获取标签详情 根据ID获取标签信息 GET /tag/get */
export async function getTagById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getTagByIdParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseTag>('/tag/get', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 获取所有标签 获取所有标签名称列表 GET /tag/list/all */
export async function listAllTags(options?: { [key: string]: any }) {
  return request<API.BaseResponseListString>('/tag/list/all', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 获取热门标签 按使用次数排序获取热门标签 GET /tag/list/hot */
export async function listHotTags(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.listHotTagsParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListTag>('/tag/list/hot', {
    method: 'GET',
    params: {
      // limit has a default value: 10
      limit: '10',
      ...params,
    },
    ...(options || {}),
  })
}

/** 分页查询标签 管理员分页获取标签列表 POST /tag/list/page */
export async function listTagByPage(body: API.TagQueryRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponsePageTag>('/tag/list/page', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 更新标签 管理员更新标签信息 POST /tag/update */
export async function updateTag(body: API.TagUpdateRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/tag/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
