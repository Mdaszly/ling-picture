package com.ling.lingpicturebackend.model.dto.picture;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;

/**
 * 以图搜图请求
 * 支持两种方式：
 * 1. 根据图片ID搜索（复用数据库中已有的图片）
 * 2. 上传新图片搜索（支持文件或URL）
 */
@Data
public class SearchPictureByPictureRequest implements Serializable {

    /**
     * 图片 id（方式1：复用数据库中已有的图片）
     */
    private Long pictureId;

    /**
     * 图片文件（方式2：上传新图片）
     */
    private MultipartFile file;

    /**
     * 图片 URL（方式2：直接传入图片地址）
     */
    private String imageUrl;

    /**
     * 图片主色调
     */
    private String picColor;

    /**
     * 空间 id
     */
    private Long spaceId;

    private static final long serialVersionUID = 1L;
}

