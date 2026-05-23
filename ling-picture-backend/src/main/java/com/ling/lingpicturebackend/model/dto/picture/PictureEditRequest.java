package com.ling.lingpicturebackend.model.dto.picture;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ling.lingpicturebackend.common.StringToListDeserializer;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/*
 * 图片编辑请求类
 * */
@Data
public class PictureEditRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /*
     * 图片 id
     * */
    private Long id;

    /*
     * 图片名称
     * */
    private String name;

    /*
     * 简介
     * */
    private String introduction;

    /*
     * 分类
     * */
    private String category;

    /*
     * 标签 (JSON 数组)
     * */
    @JsonDeserialize(using = StringToListDeserializer.class)
    private List<String> tags;
}
