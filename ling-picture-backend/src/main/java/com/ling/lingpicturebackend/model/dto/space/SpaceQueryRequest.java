package com.ling.lingpicturebackend.model.dto.space;

import com.ling.lingpicturebackend.common.PageRequset;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/*
 * 图片查询请求类
 * */
@Data
@EqualsAndHashCode(callSuper = true)
public class SpaceQueryRequest extends PageRequset implements Serializable {

    private static final long serialVersionUID = 1L;

    /*
     * 空间 id
     * */
    private Long id;


    /*
     * 空间名称
     * */
    private String spaceName;


    /*
     * 创建用户 id
     * */
    private Long userId;

    /*
     * 空间等级
     * */
    private Integer spaceLevel;

    /*
     * 空间类型：0-私有 1-团队
     * */
    private Integer spaceType;
}
