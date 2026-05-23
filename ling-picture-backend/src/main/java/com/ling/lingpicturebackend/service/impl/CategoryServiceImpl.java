package com.ling.lingpicturebackend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.mapper.CategoryMapper;
import com.ling.lingpicturebackend.model.dto.category.CategoryAddRequest;
import com.ling.lingpicturebackend.model.dto.category.CategoryQueryRequest;
import com.ling.lingpicturebackend.model.dto.category.CategoryUpdateRequest;
import com.ling.lingpicturebackend.model.entits.Category;
import com.ling.lingpicturebackend.service.CategoryService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @description 针对表【category(分类)】的数据库操作Service实现
 */
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Override
    public Long addCategory(CategoryAddRequest categoryAddRequest, Long userId) {
        ThrowUtils.throwIf(categoryAddRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(StrUtil.isBlank(categoryAddRequest.getName()), ErrorCode.PARAMS_ERROR, "分类名称不能为空");

        long count = this.lambdaQuery().eq(Category::getName, categoryAddRequest.getName()).count();
        ThrowUtils.throwIf(count > 0, ErrorCode.PARAMS_ERROR, "分类已存在");

        Category category = new Category();
        category.setName(categoryAddRequest.getName());
        category.setDescription(categoryAddRequest.getDescription());
        category.setUserId(userId);
        category.setUseCount(0);

        boolean result = this.save(category);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建分类失败");

        return category.getId();
    }

    @Override
    public boolean deleteCategory(Long id, Long userId) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);

        Category category = this.getById(id);
        ThrowUtils.throwIf(category == null, ErrorCode.NOT_FOUND_ERROR, "分类不存在");

        return this.removeById(id);
    }

    @Override
    public boolean updateCategory(CategoryUpdateRequest categoryUpdateRequest, Long userId) {
        ThrowUtils.throwIf(categoryUpdateRequest == null || categoryUpdateRequest.getId() == null || categoryUpdateRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);

        Category oldCategory = this.getById(categoryUpdateRequest.getId());
        ThrowUtils.throwIf(oldCategory == null, ErrorCode.NOT_FOUND_ERROR, "分类不存在");

        Category category = new Category();
        category.setId(categoryUpdateRequest.getId());
        category.setName(categoryUpdateRequest.getName());
        category.setDescription(categoryUpdateRequest.getDescription());

        return this.updateById(category);
    }

    @Override
    public Category getCategory(Long id) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);
        Category category = this.getById(id);
        ThrowUtils.throwIf(category == null, ErrorCode.NOT_FOUND_ERROR, "分类不存在");
        return category;
    }

    @Override
    public Page<Category> listCategoryByPage(CategoryQueryRequest categoryQueryRequest) {
        ThrowUtils.throwIf(categoryQueryRequest == null, ErrorCode.PARAMS_ERROR);

        long current = categoryQueryRequest.getCurrent();
        long pageSize = categoryQueryRequest.getPageSize();

        QueryWrapper<Category> queryWrapper = getQueryWrapper(categoryQueryRequest);
        return this.page(new Page<>(current, pageSize), queryWrapper);
    }

    @Override
    public List<String> listAllCategories() {
        List<Category> categoryList = this.lambdaQuery().select(Category::getName).list();
        return categoryList.stream().map(Category::getName).toList();
    }

    @Override
    public List<Category> listHotCategories(int limit) {
        return this.lambdaQuery()
                .orderByDesc(Category::getUseCount)
                .last("LIMIT " + limit)
                .list();
    }

    /**
     * 增加分类使用次数
     */
    @Override
    public void increaseUseCount(String categoryName) {
        if (StrUtil.isBlank(categoryName)) {
            return;
        }

        Category category = this.lambdaQuery().eq(Category::getName, categoryName).one();
        if (category != null) {
            category.setUseCount(category.getUseCount() + 1);
            this.updateById(category);
        }
    }

    /**
     * 减少分类使用次数
     */
    @Override
    public void decreaseUseCount(String categoryName) {
        if (StrUtil.isBlank(categoryName)) {
            return;
        }

        Category category = this.lambdaQuery().eq(Category::getName, categoryName).one();
        if (category != null && category.getUseCount() > 0) {
            category.setUseCount(category.getUseCount() - 1);
            this.updateById(category);
        }
    }

    @Override
    public QueryWrapper<Category> getQueryWrapper(CategoryQueryRequest categoryQueryRequest) {
        QueryWrapper<Category> queryWrapper = new QueryWrapper<>();

        if (categoryQueryRequest == null) {
            return queryWrapper;
        }

        Long id = categoryQueryRequest.getId();
        String name = categoryQueryRequest.getName();
        Long userId = categoryQueryRequest.getUserId();
        String sortField = categoryQueryRequest.getSortField();
        String sortOrder = categoryQueryRequest.getSortOrder();

        queryWrapper.eq(id != null, "id", id);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.eq(userId != null, "userId", userId);
        queryWrapper.orderBy(StrUtil.isNotBlank(sortField), sortOrder.equals("ascend"), sortField);

        return queryWrapper;
    }
}
