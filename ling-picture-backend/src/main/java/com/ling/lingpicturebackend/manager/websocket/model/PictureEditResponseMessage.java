package com.ling.lingpicturebackend.manager.websocket.model;

import com.ling.lingpicturebackend.model.vo.UserVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 图片编辑响应消息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PictureEditResponseMessage {

    /**
     * 消息类型，例如 "INFO", "ERROR", "ENTER_EDIT", "EXIT_EDIT", "EDIT_ACTION", "OPERATION_RECORDS"
     */
    private String type;

    /**
     * 信息
     */
    private String message;

    /**
     * 执行的编辑操作
     */
    private String editAction;

    /**
     * 用户信息
     */
    private UserVO user;

    /**
     * 操作记录列表
     */
    private List<PictureEditOperationRecord> operationRecords;
}
