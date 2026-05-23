package com.ling.lingpicturebackend.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuthCheck {

    /*
     * 必须具备某个角色
     * 作用：自动检查用户权限，避免在每个接口写重复的权限检查代码
     * 注解 + AOP 切面，在方法执行前自动拦截并检查权限
     * */

    String mustRole() default "";
}
