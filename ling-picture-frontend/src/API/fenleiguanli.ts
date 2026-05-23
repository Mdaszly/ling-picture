// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 创建分类 管理员创建新分类 POST /category/add */
export async function addCategory(body: API.CategoryAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseLong>('/category/add', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 删除分类 管理员删除分类 POST /category/delete */
export async function deleteCategory(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean>('/category/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 获取分类详情 根据ID获取分类信息 GET /category/get */
export async function getCategoryById(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getCategoryByIdParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseCategory>('/category/get', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 获取所有分类 获取所有分类名称列表 GET /category/list/all */
export async function listAllCategories(options?: { [key: string]: any }) {
  return request<API.BaseResponseListString>('/category/list/all', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 获取热门分类 按使用次数排序获取热门分类 GET /category/list/hot */
export async function listHotCategories(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.listHotCategoriesParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListCategory>('/category/list/hot', {
    method: 'GET',
    params: {
      // limit has a default value: 10
      limit: '10',
      ...params,
    },
    ...(options || {}),
  })
}

/** 分页查询分类 管理员分页获取分类列表 POST /category/list/page */
export async function listCategoryByPage(
  body: API.CategoryQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageCategory>('/category/list/page', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 更新分类 管理员更新分类信息 POST /category/update */
export async function updateCategory(
  body: API.CategoryUpdateRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/category/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
