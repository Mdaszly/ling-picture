package com.ling.lingpicturebackend.model.dto.picture;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ling.lingpicturebackend.common.StringToListDeserializer;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/*
 * 图片批量编辑请求类
 * */
@Data
public class PictureEditByBatchRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /*
     * 图片 id 列表
     * */
    private List<Long> pictureIdList;

    /*
     * 空间 id
     * */
    private Long spaceId;

    /*
     * 分类
     * */
    private String category;

    /*
     * 标签 (JSON 数组)
     * */
    @JsonDeserialize(using = StringToListDeserializer.class)
    private List<String> tags;

    /**
     * 命名规则
     * 格式示例：图片{序号}
     */
    private String nameRule;
}
