package com.ling.lingpicturebackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/*
 * 图片删除请求类
 * */
@Data
public class PictureDeleteRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /*
     * 图片 id (用于单条删除)
     * */
    private Long id;

    /*
     * 空间 ID
     * */
    private Long spaceId;

    /*
     * 图片 id 列表 (用于批量删除)
     * */
    private List<Long> idList;
}
