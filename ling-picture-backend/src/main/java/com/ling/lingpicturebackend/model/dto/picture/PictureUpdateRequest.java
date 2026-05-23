package com.ling.lingpicturebackend.model.dto.picture;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ling.lingpicturebackend.common.StringToListDeserializer;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/*
 * 图片更新请求类 (管理员使用)
 * */
@Data
public class PictureUpdateRequest implements Serializable {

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
     * 标签 (改为 List 方便前端处理)
     * */
    @JsonDeserialize(using = StringToListDeserializer.class)
    private List<String> tags;


}
