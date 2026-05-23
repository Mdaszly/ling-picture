package com.ling.lingpicturebackend.model.auth.annotation;

import cn.dev33.satoken.annotation.SaMode;
import com.ling.lingpicturebackend.model.auth.StpKit;
import org.springframework.core.annotation.AliasFor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Sa-Token 权限校验注解（支持 orRole 备用角色校验）
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@cn.dev33.satoken.annotation.SaCheckPermission(type= StpKit.SPACE_TYPE)
public @interface SaCheckPermission {

    /**
     * 需要校验的权限码
     */
    @AliasFor(annotation = cn.dev33.satoken.annotation.SaCheckPermission.class)
    String[] value() default {};

    /**
     * 验证模式：AND | OR，默认 AND
     */
    @AliasFor(annotation = cn.dev33.satoken.annotation.SaCheckPermission.class)
    SaMode mode() default SaMode.AND;

    /**
     * 在权限校验不通过时的次要选择，两者只要其一校验成功即可通过校验
     * <p>
     * 例1: @SaCheckPermissionOrRole(value="user-add", orRole="admin")
     * 代表本次请求只要具有 user-add权限 或 admin角色 其一即可通过校验。
     * <p>
     * 例2: orRole = {"admin", "manager", "staff"}，具有三个角色其一即可。
     * 例3: orRole = {"admin, manager, staff"}，必须三个角色同时具备。
     */
    @AliasFor(annotation = cn.dev33.satoken.annotation.SaCheckPermission.class)
    String[] orRole() default {};
}
