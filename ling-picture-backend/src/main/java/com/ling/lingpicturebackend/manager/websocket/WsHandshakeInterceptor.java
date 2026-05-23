package com.ling.lingpicturebackend.manager.websocket;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.ling.lingpicturebackend.manager.SpaceUserAuthManager;
import com.ling.lingpicturebackend.model.auth.SpaceUserPermissionConstant;
import com.ling.lingpicturebackend.model.entits.Picture;
import com.ling.lingpicturebackend.model.entits.Space;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.enums.SpaceTypeEnum;
import com.ling.lingpicturebackend.service.PictureService;
import com.ling.lingpicturebackend.service.SpaceService;
import com.ling.lingpicturebackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    @Resource
    private UserService userService;

    @Resource
    private PictureService pictureService;

    @Resource
    private SpaceService spaceService;

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    @Override
    public boolean beforeHandshake(@NotNull ServerHttpRequest request, @NotNull ServerHttpResponse response, @NotNull WebSocketHandler wsHandler, @NotNull Map<String, Object> attributes) throws Exception {
        // 转换request类型
        if (request instanceof ServletServerHttpRequest) {
            HttpServletRequest servletRequest = ((ServletServerHttpRequest) request).getServletRequest();
            // 获取请求参数
            String pictureId = servletRequest.getParameter("pictureId");
            if (StrUtil.isBlank(pictureId)) {
                log.info("缺少图片参数，拒绝握手");
                return false;
            }

            
            try {
                User loginUser = userService.getLoginUser(servletRequest);
                if (ObjUtil.isEmpty(loginUser)) {
                    log.info("用户未登录，拒绝握手");
                    return false;
                }
                // 校验用户是否有该图片的权限
                Picture picture = pictureService.getById(pictureId);
                if (picture == null) {
                    log.info("图片不存在，拒绝握手");
                    return false;
                }
                Long spaceId = picture.getSpaceId();
                Space space = null;
                if (spaceId != null) {
                    space = spaceService.getById(spaceId);
                    if (space == null) {
                        log.info("空间不存在，拒绝握手");
                        return false;
                    }
                    // 判断是否为团队空间
                    if (space.getSpaceType() != SpaceTypeEnum.TEAM.getValue()) {
                        log.info("非团队空间，拒绝握手");
                        return false;
                    }
                }
                List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
                if (!permissionList.contains(SpaceUserPermissionConstant.PICTURE_EDIT)) {
                    log.info("没有图片编辑权限，拒绝握手");
                    return false;
                }
                // 设置 attributes 至 WebSocketSession
                attributes.put("pictureId", Long.valueOf(pictureId));
                attributes.put("user", loginUser);
                attributes.put("userId", loginUser.getId());
            } catch (Exception e) {
                // 拦截异常，避免握手失败时抛出大量 ERROR 日志
                log.info("握手拦截：{}", e.getMessage());
                return false;
            }
        }
        return true;
    }


    @Override
    public void afterHandshake(@NotNull ServerHttpRequest request,@NotNull ServerHttpResponse response,@NotNull WebSocketHandler wsHandler, Exception exception) {

    }
}
