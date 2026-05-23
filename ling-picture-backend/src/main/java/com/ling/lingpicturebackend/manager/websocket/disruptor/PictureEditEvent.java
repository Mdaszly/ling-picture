package com.ling.lingpicturebackend.manager.websocket.disruptor;

import com.ling.lingpicturebackend.manager.websocket.model.PictureEditRequestMessage;
import com.ling.lingpicturebackend.model.entits.User;
import lombok.Data;
import org.springframework.web.socket.WebSocketSession;

/**
 * 图片编辑事件
 * Disruptor 执行的核心单位，充当上下文容器
 */
@Data
public class PictureEditEvent {

    /**
     * 消息
     */
    private PictureEditRequestMessage pictureEditRequestMessage;

    /**
     * 当前用户的 session
     */
    private WebSocketSession session;

    /**
     * 当前用户
     */
    private User user;

    /**
     * 图片 id
     */
    private Long pictureId;
}
