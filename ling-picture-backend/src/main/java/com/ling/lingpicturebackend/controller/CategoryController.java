package com.ling.lingpicturebackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ling.lingpicturebackend.common.BaseResponse;
import com.ling.lingpicturebackend.common.DeleteRequest;
import com.ling.lingpicturebackend.common.ResultUtils;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.model.dto.category.CategoryAddRequest;
import com.ling.lingpicturebackend.model.dto.category.CategoryQueryRequest;
import com.ling.lingpicturebackend.model.dto.category.CategoryUpdateRequest;
import com.ling.lingpicturebackend.model.entits.Category;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.service.CategoryService;
import com.ling.lingpicturebackend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分类管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/category")
@Tag(name = "分类管理", description = "分类的增删改查及热门分类")
public class CategoryController {

    @Resource
    private CategoryService categoryService;

    @Resource
    private UserService userService;

    /**
     * 创建分类（管理员）
     */
    @PostMapping("/add")
    @Operation(summary = "创建分类", description = "管理员创建新分类")
    public BaseResponse<Long> addCategory(@RequestBody CategoryAddRequest categoryAddRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(categoryAddRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        Long categoryId = categoryService.addCategory(categoryAddRequest, loginUser.getId());
        return ResultUtils.success(categoryId);
    }

    /**
     * 删除分类（管理员）
     */
    @PostMapping("/delete")
    @Operation(summary = "删除分类", description = "管理员删除分类")
    public BaseResponse<Boolean> deleteCategory(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = categoryService.deleteCategory(deleteRequest.getId(), loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 更新分类（管理员）
     */
    @PostMapping("/update")
    @Operation(summary = "更新分类", description = "管理员更新分类信息")
    public BaseResponse<Boolean> updateCategory(@RequestBody CategoryUpdateRequest categoryUpdateRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(categoryUpdateRequest == null || categoryUpdateRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = categoryService.updateCategory(categoryUpdateRequest, loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 获取分类详情
     */
    @GetMapping("/get")
    @Operation(summary = "获取分类详情", description = "根据ID获取分类信息")
    public BaseResponse<Category> getCategoryById(Long id) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);
        Category category = categoryService.getCategory(id);
        return ResultUtils.success(category);
    }

    /**
     * 分页查询分类（管理员）
     */
    @PostMapping("/list/page")
    @Operation(summary = "分页查询分类", description = "管理员分页获取分类列表")
    public BaseResponse<Page<Category>> listCategoryByPage(@RequestBody CategoryQueryRequest categoryQueryRequest) {
        ThrowUtils.throwIf(categoryQueryRequest == null, ErrorCode.PARAMS_ERROR);
        Page<Category> categoryPage = categoryService.listCategoryByPage(categoryQueryRequest);
        return ResultUtils.success(categoryPage);
    }

    /**
     * 获取所有分类列表
     */
    @GetMapping("/list/all")
    @Operation(summary = "获取所有分类", description = "获取所有分类名称列表")
    public BaseResponse<List<String>> listAllCategories() {
        List<String> categoryList = categoryService.listAllCategories();
        return ResultUtils.success(categoryList);
    }

    /**
     * 获取热门分类
     */
    @GetMapping("/list/hot")
    @Operation(summary = "获取热门分类", description = "按使用次数排序获取热门分类")
    public BaseResponse<List<Category>> listHotCategories(@RequestParam(defaultValue = "10") int limit) {
        List<Category> hotCategories = categoryService.listHotCategories(limit);
        return ResultUtils.success(hotCategories);
    }
}
