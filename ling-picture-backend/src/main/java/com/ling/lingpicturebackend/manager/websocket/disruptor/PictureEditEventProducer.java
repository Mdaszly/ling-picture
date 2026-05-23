package com.ling.lingpicturebackend.manager.websocket.disruptor;


import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.dsl.Disruptor;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditRequestMessage;
import com.ling.lingpicturebackend.model.entits.User;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

/**
 * 图片编辑事件生产者
 * 负责将数据（事件）发到 Disruptor 的环形缓冲区中
 */
@Component
@Slf4j
public class PictureEditEventProducer {

    // 注入 Disruptor 实例（Spring 启动时 PictureEditEventDisruptorConfig 创建的）
    @Resource
    Disruptor<PictureEditEvent> pictureEditEventDisruptor;

    /**
     * 发布事件到 Disruptor 环形缓冲区
     *
     * @param pictureEditRequestMessage 编辑请求消息
     * @param session                   WebSocket会话
     * @param user                      当前用户
     * @param pictureId                 图片ID
     */
    public void publishEvent(PictureEditRequestMessage pictureEditRequestMessage, WebSocketSession session, User user, Long pictureId) {
        // 获取环形缓冲区
        RingBuffer<PictureEditEvent> ringBuffer = pictureEditEventDisruptor.getRingBuffer();
        
        // 1. 申请一个空位（next 是缓冲区的索引位置）
        // 如果缓冲区满了，这里会阻塞等待消费者消费
        long next = ringBuffer.next();
        
        // 2. 获取该位置的事件对象（对象是预创建的，避免频繁 new）
        PictureEditEvent pictureEditEvent = ringBuffer.get(next);
        
        // 3. 填充数据
        pictureEditEvent.setSession(session);
        pictureEditEvent.setPictureEditRequestMessage(pictureEditRequestMessage);
        pictureEditEvent.setUser(user);
        pictureEditEvent.setPictureId(pictureId);
        
        // 4. 发布事件，消费者就能看到这个位置有数据了
        ringBuffer.publish(next);
    }

    /**
     * 优雅停机
     * Spring 容器关闭时自动调用，确保队列里的消息都处理完再关机
     */
    @PreDestroy
    public void close() {
        pictureEditEventDisruptor.shutdown();
    }
}
