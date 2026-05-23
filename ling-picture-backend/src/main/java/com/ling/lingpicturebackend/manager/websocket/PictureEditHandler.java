package com.ling.lingpicturebackend.manager.websocket;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ling.lingpicturebackend.manager.websocket.disruptor.PictureEditEventProducer;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditActionEnum;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditMessageTypeEnum;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditOperationRecord;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditRequestMessage;
import com.ling.lingpicturebackend.manager.websocket.model.PictureEditResponseMessage;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.time.LocalDateTime;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class PictureEditHandler extends TextWebSocketHandler {

    @Resource
    private UserService userService;

    @Resource
    private PictureEditEventProducer pictureEditEventProducer;

    @Resource
    private PictureEditOperationService pictureEditOperationService;

    // 每张图的编辑状态，key: pictureId, value: 当前正在编辑的用户 ID
    private final Map<Long, Long> pictureEditingUsers = new ConcurrentHashMap<>();

    // 保存所有连接的会话，key: pictureId, value: 用户会话集合
    private final Map<Long, Set<WebSocketSession>> pictureSessions = new ConcurrentHashMap<>();

    /**
     * 连接建立成功时调用
     * 作用：保存用户会话，发送操作记录给新用户
     * @param session WebSocket会话
     * @throws Exception 异常
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // 保存会话到集合中
        User user = (User) session.getAttributes().get("user");
        Long pictureId = (Long) session.getAttributes().get("pictureId");
        pictureSessions.putIfAbsent(pictureId, ConcurrentHashMap.newKeySet());
        pictureSessions.get(pictureId).add(session);

        // 构造响应
        PictureEditResponseMessage pictureEditResponseMessage = new PictureEditResponseMessage();
        pictureEditResponseMessage.setType(PictureEditMessageTypeEnum.INFO.getValue());
        String message = String.format("%s加入编辑", user.getUserName());
        pictureEditResponseMessage.setMessage(message);
        pictureEditResponseMessage.setUser(userService.getUserVO(user));
        // 广播给同一张图片的用户
        broadcastToPicture(pictureId, pictureEditResponseMessage);

        // 发送操作记录给新用户
        sendOperationRecordsToNewUser(session, user, pictureId);
    }

    /**
     * 发送操作记录给新用户
     * @param session WebSocket会话
     * @param user 用户
     * @param pictureId 图片ID
     * @throws IOException IO异常
     */
    private void sendOperationRecordsToNewUser(WebSocketSession session, User user, Long pictureId) throws IOException {
        // 从 Redis 获取操作记录
        java.util.List<PictureEditOperationRecord> operationRecords = pictureEditOperationService.getOperationRecords(pictureId);
        if (operationRecords != null && !operationRecords.isEmpty()) {
            // 构造操作记录响应
            PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
            responseMessage.setType(PictureEditMessageTypeEnum.OPERATION_RECORDS.getValue());
            responseMessage.setMessage("同步操作记录");
            responseMessage.setUser(userService.getUserVO(user));
            responseMessage.setOperationRecords(operationRecords);
            // 发送给新用户
            sendToSession(session, responseMessage);
        }
    }

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 发送消息到指定会话
     * @param session WebSocket会话
     * @param message 响应消息
     * @throws IOException IO异常
     */
    private void sendToSession(WebSocketSession session, PictureEditResponseMessage message) throws IOException {
        if (session.isOpen()) {
            // 序列化为JSON字符串
            String jsonMessage = objectMapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(jsonMessage);
            session.sendMessage(textMessage);
        }
    }

    /**
     * 处理接收到的文本消息
     * 作用：解析消息并根据消息类型分发到对应的处理方法
     * @param session WebSocket会话
     * @param message 文本消息
     * @throws Exception 异常
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // 将消息解析为 PictureEditMessage
        PictureEditRequestMessage pictureEditRequestMessage = JSONUtil.toBean(message.getPayload(), PictureEditRequestMessage.class);
        // 从 Session 属性中获取公共参数
        Map<String, Object> attributes = session.getAttributes();
        User user = (User) attributes.get("user");
        Long pictureId = (Long) attributes.get("pictureId");
        // 生产消息：投递到 Disruptor 队列，立刻返回
        pictureEditEventProducer.publishEvent(pictureEditRequestMessage, session, user, pictureId);
    }

    /**
     * 处理编辑操作消息
     * 作用：将编辑操作同步给其他用户（排除当前用户），并保存操作记录
     * @param pictureEditRequestMessage 编辑请求消息
     * @param session WebSocket会话
     * @param user 当前用户
     * @param pictureId 图片ID
     * @throws IOException IO异常
     */
    public void handleEditActionMessage(PictureEditRequestMessage pictureEditRequestMessage, WebSocketSession session, User user, Long pictureId) throws IOException {
        Long editingUserId = pictureEditingUsers.get(pictureId);
        String editAction = pictureEditRequestMessage.getEditAction();
        PictureEditActionEnum actionEnum = PictureEditActionEnum.getEnumByValue(editAction);
        if (actionEnum == null) {
            return;
        }
        // 确认是当前编辑者
        if (editingUserId != null && editingUserId.equals(user.getId())) {
            // 保存操作记录到 Redis
            saveOperationRecord(pictureId, editAction, user);
            
            PictureEditResponseMessage pictureEditResponseMessage = new PictureEditResponseMessage();
            pictureEditResponseMessage.setType(PictureEditMessageTypeEnum.EDIT_ACTION.getValue());
            String message = String.format("%s执行%s", user.getUserName(), actionEnum.getText());
            pictureEditResponseMessage.setMessage(message);
            pictureEditResponseMessage.setEditAction(editAction);
            pictureEditResponseMessage.setUser(userService.getUserVO(user));
            // 广播除了当前客户端之外的其他用户，否则会造成重复编辑
            broadcastToPicture(pictureId, pictureEditResponseMessage, session);
        }
    }

    /**
     * 保存操作记录到 Redis
     * @param pictureId 图片ID
     * @param editAction 编辑操作
     * @param user 用户
     */
    private void saveOperationRecord(Long pictureId, String editAction, User user) {
        // 创建操作记录对象
        PictureEditOperationRecord record = new PictureEditOperationRecord();
        record.setPictureId(pictureId);
        record.setOperationType(editAction);
        record.setOperationData(editAction); // 这里可以根据实际需要存储更多操作数据
        record.setOperationTime(LocalDateTime.now());
        record.setUserId(user.getId());
        record.setUserName(user.getUserName());
        // 保存到 Redis
        pictureEditOperationService.saveOperationRecord(record);
    }

    /**
     * 处理进入编辑消息
     * 作用：设置当前用户为编辑用户，并通知其他用户
     * @param pictureEditRequestMessage 编辑请求消息
     * @param session WebSocket会话
     * @param user 当前用户
     * @param pictureId 图片ID
     * @throws IOException IO异常
     */
    public void handleEnterEditMessage(PictureEditRequestMessage pictureEditRequestMessage, WebSocketSession session, User user, Long pictureId) throws IOException {
        // 没有用户正在编辑该图片，才能进入编辑
        if (!pictureEditingUsers.containsKey(pictureId)) {
            // 设置当前用户为编辑用户
            pictureEditingUsers.put(pictureId, user.getId());
            PictureEditResponseMessage pictureEditResponseMessage = new PictureEditResponseMessage();
            pictureEditResponseMessage.setType(PictureEditMessageTypeEnum.ENTER_EDIT.getValue());
            String message = String.format("%s开始编辑图片", user.getUserName());
            pictureEditResponseMessage.setMessage(message);
            pictureEditResponseMessage.setUser(userService.getUserVO(user));
            broadcastToPicture(pictureId, pictureEditResponseMessage);
        }
    }

    /**
     * 处理退出编辑消息
     * 作用：移除当前用户的编辑状态，并通知其他用户
     * @param pictureEditRequestMessage 编辑请求消息
     * @param session WebSocket会话
     * @param user 当前用户
     * @param pictureId 图片ID
     * @throws IOException IO异常
     */
    public void handleExitEditMessage(PictureEditRequestMessage pictureEditRequestMessage, WebSocketSession session, User user, Long pictureId) throws IOException {
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId != null && editingUserId.equals(user.getId())) {
            // 移除当前用户的编辑状态
            pictureEditingUsers.remove(pictureId);
            // 构造响应，发送退出编辑的消息通知
            PictureEditResponseMessage pictureEditResponseMessage = new PictureEditResponseMessage();
            pictureEditResponseMessage.setType(PictureEditMessageTypeEnum.EXIT_EDIT.getValue());
            String message = String.format("%s退出编辑图片", user.getUserName());
            pictureEditResponseMessage.setMessage(message);
            pictureEditResponseMessage.setUser(userService.getUserVO(user));
            broadcastToPicture(pictureId, pictureEditResponseMessage);
        }
    }



    /**
     * WebSocket连接关闭时调用
     * 作用：移除编辑状态，删除会话，通知其他用户
     * @param session WebSocket会话
     * @param status 关闭状态
     * @throws Exception 异常
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, @NotNull CloseStatus status) throws Exception {
        Map<String, Object> attributes = session.getAttributes();
        Long pictureId = (Long) attributes.get("pictureId");
        User user = (User) attributes.get("user");
        // 移除当前用户的编辑状态
        handleExitEditMessage(null, session, user, pictureId);

        // 删除会话
        Set<WebSocketSession> sessionSet = pictureSessions.get(pictureId);
        if (sessionSet != null) {
            sessionSet.remove(session);
            if (sessionSet.isEmpty()) {
                pictureSessions.remove(pictureId);
            }
        }

        // 响应
        PictureEditResponseMessage pictureEditResponseMessage = new PictureEditResponseMessage();
        pictureEditResponseMessage.setType(PictureEditMessageTypeEnum.INFO.getValue());
        String message = String.format("%s离开编辑", user.getUserName());
        pictureEditResponseMessage.setMessage(message);
    }


    /**
     * 广播消息给同一图片的所有用户
     * 作用：向所有会话发送响应消息，支持排除指定会话
     * @param pictureId 图片ID
     * @param pictureEditResponseMessage 响应消息
     * @param excludeSession 需要排除的会话（不发送）
     * @throws IOException IO异常
     */
    private void broadcastToPicture(Long pictureId, PictureEditResponseMessage pictureEditResponseMessage,WebSocketSession excludeSession) throws IOException {
        Set<WebSocketSession> sessionSet = pictureSessions.get(pictureId);
        if (CollUtil.isNotEmpty(sessionSet)) {
            // 序列化为JSON字符串
            String message = objectMapper.writeValueAsString(pictureEditResponseMessage);
            TextMessage textMessage = new TextMessage(message);
            for (WebSocketSession session : sessionSet) {
                // 排除掉的 session 不发送
                if (excludeSession != null && excludeSession.equals(session)) {
                    continue;
                }
                if (session.isOpen()) {
                    session.sendMessage(textMessage);
                }
            }
        }
    }

    /**
     * 广播消息给同一图片的所有用户
     * 作用：向所有会话发送响应消息
     * @param pictureId 图片ID
     * @param pictureEditResponseMessage 响应消息
     * @throws IOException IO异常
     */
    private void broadcastToPicture(Long pictureId, PictureEditResponseMessage pictureEditResponseMessage) throws IOException {
        broadcastToPicture(pictureId, pictureEditResponseMessage, null);
    }
}

