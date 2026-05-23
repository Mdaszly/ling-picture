package com.ling.lingpicturebackend.model.dto.picture;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ling.lingpicturebackend.common.PageRequset;
import com.ling.lingpicturebackend.common.StringToListDeserializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/*
 * 图片查询请求类
 * */
@Data
@EqualsAndHashCode(callSuper = true)
public class PictureQueryRequest extends PageRequset implements Serializable {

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
     * 标签 (JSON 数组)集合封装
     * */
    @JsonDeserialize(using = StringToListDeserializer.class)
    private List<String> tags;

    /*
     * 图片宽度
     * */
    private Integer picWidth;

    /*
     * 图片高度
     * */
    private Integer picHeight;

    /*
     * 图片宽高比例
     * */
    private Double picScale;

    /*
     * 图片格式
     * */
    private String picFormat;
    /*
     * 图片体积
     * */
    private Long picSize;
    /**
     * 状态：0-待审核；1-通过；2-拒绝
     */
    private Integer reviewStatus;

    /**
     * 审核信息
     */
    private String reviewMessage;

    /**
     * 审核人 id
     */
    private Long reviewerId;

    /*
     * 搜索词
     * */
    private String searchText;

    /*
     * 创建用户 id
     * */
    private Long userId;
    /*
     * 空间id
     * */
    private Long spaceId;

    /*
    * 开始编辑时间
    * */
    private Date startEditTime;/*

    * 结束编辑时间
    * */
    private Date endEditTime;
    /*
    * 是否只查询spaceId为null的数据
    * */
    private Boolean nullSpaceId;
    
    /*
    * 图片主色调
    * */
    private String picColor;
}
