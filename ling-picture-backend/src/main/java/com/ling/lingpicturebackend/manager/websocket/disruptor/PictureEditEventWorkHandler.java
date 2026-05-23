package com.ling.lingpicturebackend.manager.websocket.disruptor;

import cn.hutool.json.JSONUtil;
import com.lmax.disruptor.WorkHandler;
import com.ling.lingpicturebackend.manager.websocket.PictureEditHandler;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditMessageTypeEnum;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditRequestMessage;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditResponseMessage;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.service.UserService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * 图片编辑事件处理器（消费者）
 * 理解：从 Disruptor 队列里取出事件，根据消息类型调用对应的处理方法
 * 类比：传送带另一端的工人，拿到包裹后拆包处理
 */
@Slf4j
@Component
public class PictureEditEventWorkHandler implements WorkHandler<PictureEditEvent> {

    // 注入 PictureEditHandler（真正的业务逻辑），加 @Lazy 避免循环依赖
    @Resource
    @Lazy
    private PictureEditHandler pictureEditHandler;

    @Resource
    private UserService userService;

    /**
     * 消费者核心方法，Disruptor 自动调用
     * 有事件发布后，这个方法会被触发
     */
    @Override
    public void onEvent(PictureEditEvent event) throws Exception {
        // 从事件中取出所有参数
        PictureEditRequestMessage pictureEditRequestMessage = event.getPictureEditRequestMessage();
        WebSocketSession session = event.getSession();
        User user = event.getUser();
        Long pictureId = event.getPictureId();
        
        // 获取到消息类别
        String type = pictureEditRequestMessage.getType();
        PictureEditMessageTypeEnum pictureEditMessageTypeEnum = PictureEditMessageTypeEnum.valueOf(type);
        
        // 调用对应的消息处理方法
        switch (pictureEditMessageTypeEnum) {
            case ENTER_EDIT:
                // 进入编辑：锁定图片，通知其他人
                pictureEditHandler.handleEnterEditMessage(pictureEditRequestMessage, session, user, pictureId);
                break;
            case EDIT_ACTION:
                // 编辑操作：同步画笔、缩放等操作给其他人
                pictureEditHandler.handleEditActionMessage(pictureEditRequestMessage, session, user, pictureId);
                break;
            case EXIT_EDIT:
                // 退出编辑：释放锁，通知其他人
                pictureEditHandler.handleExitEditMessage(pictureEditRequestMessage, session, user, pictureId);
                break;
            default:
                // 未知类型，返回错误消息
                PictureEditResponseMessage pictureEditResponseMessage = new PictureEditResponseMessage();
                pictureEditResponseMessage.setType(PictureEditMessageTypeEnum.ERROR.getValue());
                pictureEditResponseMessage.setMessage("消息类型错误");
                pictureEditResponseMessage.setUser(userService.getUserVO(user));
                session.sendMessage(new TextMessage(JSONUtil.toJsonStr(pictureEditResponseMessage)));
        }
    }
}
