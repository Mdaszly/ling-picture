package com.ling.lingpicturebackend.manager.websocket.disruptor;


import cn.hutool.core.thread.ThreadFactoryBuilder;
import com.lmax.disruptor.dsl.Disruptor;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Disruptor 配置类
 * 理解：负责初始化整个队列系统
 * 1. 创建环形缓冲区（RingBuffer）
 * 2. 绑定消费者（WorkHandler）
 * 3. 启动队列
 */
@Configuration
public class PictureEditEventDisruptorConfig {

    @Resource
    private PictureEditEventWorkHandler pictureEditEventWorkHandler;

    /**
     * 创建并启动 Disruptor
     * 这个方法在 Spring 启动时自动执行
     */
    @Bean("pictureEditEventDisruptor")
    public Disruptor<PictureEditEvent> messageModelRingBuffer() {
        // 环形缓冲区大小，必须是 2 的 n 次方（Disruptor 要求，底层用位运算优化）
        int bufferSize = 1024 * 256;
        
        // 创建 Disruptor 实例
        // 参数1：事件工厂（怎么创建 PictureEditEvent 对象）
        // 参数2：缓冲区大小
        // 参数3：线程工厂（给消费者线程起个名字，方便排查问题）
        Disruptor<PictureEditEvent> disruptor = new Disruptor<>(
                PictureEditEvent::new,
                bufferSize,
                ThreadFactoryBuilder.create().setNamePrefix("pictureEditEventDisruptor").build()
        );
        
        // 设置消费者：WorkerPool 模式，多个消费者竞争消费（负载均衡）
        // 这里只有一个消费者，如果传多个 WorkHandler 可以并行处理
        disruptor.handleEventsWithWorkerPool(pictureEditEventWorkHandler);
        
        // 启动 Disruptor，消费者线程开始监听缓冲区
        disruptor.start();
        
        return disruptor;
    }
}
