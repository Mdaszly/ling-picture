package com.ling.lingpicturebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ling.lingpicturebackend.model.dto.tag.TagAddRequest;
import com.ling.lingpicturebackend.model.dto.tag.TagQueryRequest;
import com.ling.lingpicturebackend.model.dto.tag.TagUpdateRequest;
import com.ling.lingpicturebackend.model.entits.Tag;

import java.util.List;

/**
 * @description 针对表【tag(标签)】的数据库操作Service
 */
public interface TagService extends IService<Tag> {

    /**
     * 创建标签
     */
    Long addTag(TagAddRequest tagAddRequest, Long userId);

    /**
     * 删除标签
     */
    boolean deleteTag(Long id, Long userId);

    /**
     * 更新标签
     */
    boolean updateTag(TagUpdateRequest tagUpdateRequest, Long userId);

    /**
     * 获取标签详情
     */
    Tag getTag(Long id);

    /**
     * 分页查询标签
     */
    Page<Tag> listTagByPage(TagQueryRequest tagQueryRequest);

    /**
     * 获取所有标签列表
     */
    List<String> listAllTags();

    /**
     * 获取热门标签（按使用次数排序）
     */
    List<Tag> listHotTags(int limit);

    /**
     * 增加标签使用次数
     */
    void increaseUseCount(String tagName);

    /**
     * 减少标签使用次数
     */
    void decreaseUseCount(String tagName);

    /**
     * 构建查询条件
     */
    QueryWrapper<Tag> getQueryWrapper(TagQueryRequest tagQueryRequest);
}
