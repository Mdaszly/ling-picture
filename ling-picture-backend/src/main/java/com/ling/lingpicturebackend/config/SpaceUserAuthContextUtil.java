package com.ling.lingpicturebackend.config;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.json.JSONUtil;
import com.ling.lingpicturebackend.model.auth.SpaceUserAuthContext;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 空间用户权限校验上下文工具类
 */
@Component
public class SpaceUserAuthContextUtil {

    @Value("${server.servlet.context-path}")
    private String contextPath;

    /**
     * 从请求中获取上下文对象
     *
     * @return 权限校验上下文
     */
    public SpaceUserAuthContext getAuthContextByRequest() throws IOException {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        String contentType = request.getHeader(Header.CONTENT_TYPE.getValue());
        SpaceUserAuthContext authRequest;

        // 兼容 GET 和 POST 操作
        if (ContentType.JSON.getValue().equals(contentType)) {
            // 优先从 RequestWrapper 中读取缓存的 body，避免重复读流
            String body;
            if (request instanceof RequestWrapper) {
                body = ((RequestWrapper) request).getBody();
            } else {
                body = IoUtil.read(request.getInputStream(), StandardCharsets.UTF_8);
            }
            // 修复：Hutool 解析空字符串会报错，需先判空
            if (StrUtil.isNotBlank(body)) {
                authRequest = JSONUtil.toBean(body, SpaceUserAuthContext.class);
            } else {
                authRequest = new SpaceUserAuthContext();
            }
        } else {
            // 使用 Jakarta EE 兼容的方式获取参数
            Map<String, String> paramMap = new java.util.HashMap<>();
            java.util.Enumeration<String> parameterNames = request.getParameterNames();
            while (parameterNames.hasMoreElements()) {
                String name = parameterNames.nextElement();
                paramMap.put(name, request.getParameter(name));
            }
            authRequest = BeanUtil.toBean(paramMap, SpaceUserAuthContext.class);
        }

        // 根据请求路径区分 id 字段的含义
        Long id = authRequest.getId();
        if (ObjUtil.isNotNull(id)) {
            String requestUri = request.getRequestURI();
            String partUri = requestUri.replace(contextPath + "/", "");
            String moduleName = StrUtil.subBefore(partUri, "/", false);
            switch (moduleName) {
                case "picture":
                    authRequest.setPictureId(id);
                    break;
                case "spaceUser":
                    authRequest.setSpaceUserId(id);
                    break;
                case "space":
                    authRequest.setSpaceId(id);
                    break;
                default:
                    break;
            }
        }

        // 如果 spaceId 仍为空，尝试从 URL 参数直接获取（兼容 GET 请求）
        if (authRequest.getSpaceId() == null) {
            String spaceIdParam = request.getParameter("spaceId");
            if (StrUtil.isNotBlank(spaceIdParam)) {
                authRequest.setSpaceId(Long.parseLong(spaceIdParam));
            }
        }
        return authRequest;
    }
}
