package com.ling.lingpicturebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ling.lingpicturebackend.model.dto.category.CategoryAddRequest;
import com.ling.lingpicturebackend.model.dto.category.CategoryQueryRequest;
import com.ling.lingpicturebackend.model.dto.category.CategoryUpdateRequest;
import com.ling.lingpicturebackend.model.entits.Category;

import java.util.List;

/**
 * @description 针对表【category(分类)】的数据库操作Service
 */
public interface CategoryService extends IService<Category> {

    /**
     * 创建分类
     */
    Long addCategory(CategoryAddRequest categoryAddRequest, Long userId);

    /**
     * 删除分类
     */
    boolean deleteCategory(Long id, Long userId);

    /**
     * 更新分类
     */
    boolean updateCategory(CategoryUpdateRequest categoryUpdateRequest, Long userId);

    /**
     * 获取分类详情
     */
    Category getCategory(Long id);

    /**
     * 分页查询分类
     */
    Page<Category> listCategoryByPage(CategoryQueryRequest categoryQueryRequest);

    /**
     * 获取所有分类列表
     */
    List<String> listAllCategories();

    /**
     * 获取热门分类（按使用次数排序）
     */
    List<Category> listHotCategories(int limit);

    /**
     * 增加分类使用次数
     */
    void increaseUseCount(String categoryName);

    /**
     * 减少分类使用次数
     */
    void decreaseUseCount(String categoryName);

    /**
     * 构建查询条件
     */
    QueryWrapper<Category> getQueryWrapper(CategoryQueryRequest categoryQueryRequest);
}
