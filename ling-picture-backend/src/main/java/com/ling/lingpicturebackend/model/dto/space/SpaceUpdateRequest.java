package com.ling.lingpicturebackend.model.dto.space;

import lombok.Data;

import java.io.Serializable;

/*
 * 图片更新请求类 (管理员使用)
 * */
@Data
public class SpaceUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /*
     * 空间 id
     * */
    private Long id;

    /*
     * 空间等级
     * */
    private Integer spaceLevel;

    /*
     * 空间名称
     * */
    private String spaceName;

    /*
     * 空间图片的最大总大小
     * */
    private Long maxSize;

    /*
     * 空间图片的最大数量
     *
     * */
    private Integer maxCount;


}
