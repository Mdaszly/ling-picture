package com.ling.lingpicturebackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ling.lingpicturebackend.common.BaseResponse;
import com.ling.lingpicturebackend.common.DeleteRequest;
import com.ling.lingpicturebackend.common.ResultUtils;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.model.dto.tag.TagAddRequest;
import com.ling.lingpicturebackend.model.dto.tag.TagQueryRequest;
import com.ling.lingpicturebackend.model.dto.tag.TagUpdateRequest;
import com.ling.lingpicturebackend.model.entits.Tag;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.service.TagService;
import com.ling.lingpicturebackend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 标签管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/tag")
@io.swagger.v3.oas.annotations.tags.Tag(name = "标签管理", description = "标签的增删改查及热门标签")
public class TagController {

    @Resource
    private TagService tagService;

    @Resource
    private UserService userService;

    /**
     * 创建标签（管理员）
     */
    @PostMapping("/add")
    @Operation(summary = "创建标签", description = "管理员创建新标签")
    public BaseResponse<Long> addTag(@RequestBody TagAddRequest tagAddRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(tagAddRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        Long tagId = tagService.addTag(tagAddRequest, loginUser.getId());
        return ResultUtils.success(tagId);
    }

    /**
     * 删除标签（管理员）
     */
    @PostMapping("/delete")
    @Operation(summary = "删除标签", description = "管理员删除标签")
    public BaseResponse<Boolean> deleteTag(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = tagService.deleteTag(deleteRequest.getId(), loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 更新标签（管理员）
     */
    @PostMapping("/update")
    @Operation(summary = "更新标签", description = "管理员更新标签信息")
    public BaseResponse<Boolean> updateTag(@RequestBody TagUpdateRequest tagUpdateRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(tagUpdateRequest == null || tagUpdateRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = tagService.updateTag(tagUpdateRequest, loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 获取标签详情
     */
    @GetMapping("/get")
    @Operation(summary = "获取标签详情", description = "根据ID获取标签信息")
    public BaseResponse<Tag> getTagById(Long id) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);
        Tag tag = tagService.getTag(id);
        return ResultUtils.success(tag);
    }

    /**
     * 分页查询标签（管理员）
     */
    @PostMapping("/list/page")
    @Operation(summary = "分页查询标签", description = "管理员分页获取标签列表")
    public BaseResponse<Page<Tag>> listTagByPage(@RequestBody TagQueryRequest tagQueryRequest) {
        ThrowUtils.throwIf(tagQueryRequest == null, ErrorCode.PARAMS_ERROR);
        Page<Tag> tagPage = tagService.listTagByPage(tagQueryRequest);
        return ResultUtils.success(tagPage);
    }

    /**
     * 获取所有标签列表
     */
    @GetMapping("/list/all")
    @Operation(summary = "获取所有标签", description = "获取所有标签名称列表")
    public BaseResponse<List<String>> listAllTags() {
        List<String> tagList = tagService.listAllTags();
        return ResultUtils.success(tagList);
    }

    /**
     * 获取热门标签
     */
    @GetMapping("/list/hot")
    @Operation(summary = "获取热门标签", description = "按使用次数排序获取热门标签")
    public BaseResponse<List<Tag>> listHotTags(@RequestParam(defaultValue = "10") int limit) {
        List<Tag> hotTags = tagService.listHotTags(limit);
        return ResultUtils.success(hotTags);
    }
}
