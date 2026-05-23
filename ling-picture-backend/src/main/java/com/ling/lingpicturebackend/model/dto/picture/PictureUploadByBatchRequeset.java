package com.ling.lingpicturebackend.model.dto.picture;

import lombok.Data;

/**
 * 批量抓取上传图片请求
 */
@Data
public class PictureUploadByBatchRequeset {

    /**
     * 搜索词
     */
    private String searchText;

    /**
     * 抓取数量
     */
    private Integer count = 10;

    /**
     * 图片名称前缀（可选），为空则使用搜索词
     */
    private String namePrefix;
}
