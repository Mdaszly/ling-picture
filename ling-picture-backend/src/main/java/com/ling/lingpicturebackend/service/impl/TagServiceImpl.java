package com.ling.lingpicturebackend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.exception.ThrowUtils;
import com.ling.lingpicturebackend.mapper.TagMapper;
import com.ling.lingpicturebackend.model.dto.tag.TagAddRequest;
import com.ling.lingpicturebackend.model.dto.tag.TagQueryRequest;
import com.ling.lingpicturebackend.model.dto.tag.TagUpdateRequest;
import com.ling.lingpicturebackend.model.entits.Tag;
import com.ling.lingpicturebackend.service.TagService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @description 针对表【tag(标签)】的数据库操作Service实现
 */
@Service
@Slf4j
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    @Override
    public Long addTag(TagAddRequest tagAddRequest, Long userId) {
        // 1. 参数校验
        ThrowUtils.throwIf(tagAddRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(StrUtil.isBlank(tagAddRequest.getName()), ErrorCode.PARAMS_ERROR, "标签名称不能为空");

        // 2. 检查标签是否已存在
        long count = this.lambdaQuery().eq(Tag::getName, tagAddRequest.getName()).count();
        ThrowUtils.throwIf(count > 0, ErrorCode.PARAMS_ERROR, "标签已存在");

        // 3. 创建标签
        Tag tag = new Tag();
        tag.setName(tagAddRequest.getName());
        tag.setCategory(tagAddRequest.getCategory());
        tag.setUserId(userId);
        tag.setUseCount(0);

        // 4. 保存到数据库
        boolean result = this.save(tag);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建标签失败");

        return tag.getId();
    }

    @Override
    public boolean deleteTag(Long id, Long userId) {
        // 1. 参数校验
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 检查标签是否存在
        Tag tag = this.getById(id);
        ThrowUtils.throwIf(tag == null, ErrorCode.NOT_FOUND_ERROR, "标签不存在");

        // 3. 权限校验（仅本人或管理员可删除）
        // 注意：这里需要结合实际情况判断权限，暂时简化处理

        // 4. 删除标签
        return this.removeById(id);
    }

    @Override
    public boolean updateTag(TagUpdateRequest tagUpdateRequest, Long userId) {
        // 1. 参数校验
        ThrowUtils.throwIf(tagUpdateRequest == null || tagUpdateRequest.getId() == null || tagUpdateRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);

        // 2. 检查标签是否存在
        Tag oldTag = this.getById(tagUpdateRequest.getId());
        ThrowUtils.throwIf(oldTag == null, ErrorCode.NOT_FOUND_ERROR, "标签不存在");

        // 3. 更新标签
        Tag tag = new Tag();
        tag.setId(tagUpdateRequest.getId());
        tag.setName(tagUpdateRequest.getName());
        tag.setCategory(tagUpdateRequest.getCategory());

        return this.updateById(tag);
    }

    @Override
    public Tag getTag(Long id) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);
        Tag tag = this.getById(id);
        ThrowUtils.throwIf(tag == null, ErrorCode.NOT_FOUND_ERROR, "标签不存在");
        return tag;
    }

    @Override
    public Page<Tag> listTagByPage(TagQueryRequest tagQueryRequest) {
        ThrowUtils.throwIf(tagQueryRequest == null, ErrorCode.PARAMS_ERROR);

        long current = tagQueryRequest.getCurrent();
        long pageSize = tagQueryRequest.getPageSize();

        QueryWrapper<Tag> queryWrapper = getQueryWrapper(tagQueryRequest);
        return this.page(new Page<>(current, pageSize), queryWrapper);
    }

    @Override
    public List<String> listAllTags() {
        List<Tag> tagList = this.lambdaQuery().select(Tag::getName).list();
        return tagList.stream().map(Tag::getName).toList();
    }

    @Override
    public List<Tag> listHotTags(int limit) {
        return this.lambdaQuery()
                .orderByDesc(Tag::getUseCount)
                .last("LIMIT " + limit)
                .list();
    }

    /**
     * 增加标签使用次数
     */
    @Override
    public void increaseUseCount(String tagName) {
        if (StrUtil.isBlank(tagName)) {
            log.info("[标签统计] 标签名为空，跳过统计");
            return;
        }

        log.info("[标签统计] 查询标签 '{}' 是否存在", tagName);
        // 查询标签是否存在
        Tag tag = this.lambdaQuery().eq(Tag::getName, tagName).one();
        if (tag != null) {
            log.info("[标签统计] 标签 '{}' 存在，当前useCount: {}", tagName, tag.getUseCount());
            // 增加使用次数
            tag.setUseCount(tag.getUseCount() + 1);
            this.updateById(tag);
            log.info("[标签统计] 标签 '{}' useCount更新为: {}", tagName, tag.getUseCount());
        } else {
            log.info("[标签统计] 标签 '{}' 不存在于tag表中，跳过统计", tagName);
        }
    }

    /**
     * 减少标签使用次数
     */
    @Override
    public void decreaseUseCount(String tagName) {
        if (StrUtil.isBlank(tagName)) {
            return;
        }

        Tag tag = this.lambdaQuery().eq(Tag::getName, tagName).one();
        if (tag != null && tag.getUseCount() > 0) {
            tag.setUseCount(tag.getUseCount() - 1);
            this.updateById(tag);
        }
    }

    @Override
    public QueryWrapper<Tag> getQueryWrapper(TagQueryRequest tagQueryRequest) {
        QueryWrapper<Tag> queryWrapper = new QueryWrapper<>();

        if (tagQueryRequest == null) {
            return queryWrapper;
        }

        Long id = tagQueryRequest.getId();
        String name = tagQueryRequest.getName();
        String category = tagQueryRequest.getCategory();
        Long userId = tagQueryRequest.getUserId();
        String sortField = tagQueryRequest.getSortField();
        String sortOrder = tagQueryRequest.getSortOrder();

        queryWrapper.eq(id != null, "id", id);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.eq(StrUtil.isNotBlank(category), "category", category);
        queryWrapper.eq(userId != null, "userId", userId);
        queryWrapper.orderBy(StrUtil.isNotBlank(sortField), sortOrder.equals("ascend"), sortField);

        return queryWrapper;
    }
}
