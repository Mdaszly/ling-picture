package com.ling.lingpicturebackend.config;




import cn.dev33.satoken.stp.StpInterface;
import com.ling.lingpicturebackend.manager.SpaceUserAuthManager;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

/**
 * Sa-Token 权限认证接口实现
 * 将 SpaceUserAuthManager 的权限列表注册到 Sa-Token
 */
@Component
public class SaTokenPermissionImpl implements StpInterface {

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    /**
     * 返回指定账号 id 所拥有的权限码集合
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        try {
            return spaceUserAuthManager.getPermissionList(loginId, loginType);
        } catch (IOException e) {
            throw new RuntimeException("获取权限列表失败", e);
        }
    }

    /**
     * 返回指定账号 id 所拥有的角色标识集合
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return null;
    }
}
