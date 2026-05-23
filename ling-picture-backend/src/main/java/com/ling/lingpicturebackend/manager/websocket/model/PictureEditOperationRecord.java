package com.ling.lingpicturebackend.manager.websocket.model;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 图片编辑操作记录
 */
@Data
public class PictureEditOperationRecord {

    /**
     * 图片ID
     */
    private Long pictureId;

    /**
     * 操作类型
     */
    private String operationType;

    /**
     * 操作数据
     */
    private String operationData;

    /**
     * 操作时间
     */
    private LocalDateTime operationTime;

    /**
     * 操作用户ID
     */
    private Long userId;

    /**
     * 操作用户名称
     */
    private String userName;
}
