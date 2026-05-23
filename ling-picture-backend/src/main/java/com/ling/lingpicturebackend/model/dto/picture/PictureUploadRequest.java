package com.ling.lingpicturebackend.model.dto.picture;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ling.lingpicturebackend.common.StringToListDeserializer;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class PictureUploadRequest implements Serializable {
    /*
     * 图片id (用于修改)
     *
     * */
    private Long id;
    /*
     * 空间id (用于修改)
     *
     * */
    private Long spaceId;

    /*
     * 标签列表（可选）
     * */
    @JsonDeserialize(using = StringToListDeserializer.class)
    private List<String> tags;

    /*
     * 分类（可选）
     * */
    private String category;

    /**
     * 文件地址
     */
    private String fileUrl;

    /**
     * 图片名称（可选），用于手动指定上传图片的名称
     */
    private String picName;

    private static final long serialVersionUID = 1L;
}
