package com.ling.lingpicturebackend.aop;

import com.ling.lingpicturebackend.annotation.AuthCheck;
import com.ling.lingpicturebackend.exception.BusinessException;
import com.ling.lingpicturebackend.exception.ErrorCode;
import com.ling.lingpicturebackend.model.entits.User;
import com.ling.lingpicturebackend.model.enums.UserRoleEnum;
import com.ling.lingpicturebackend.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
public class AuthInterceptor {

    @Resource
    private UserService userService;

    @Around("@annotation(authCheck)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {

        // ========== 第一步：获取接口要求的角色 ==========
        // 例如：@AuthCheck(mustRole = "admin") → mustRole = "admin"
        String mustRole = authCheck.mustRole();  // 字符串："admin"

        // ========== 第二步：获取 HTTP 请求 ==========
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();

        // ========== 第三步：获取当前登录用户 ==========
        User loginUser = userService.getLoginUser(request);
        // loginUser.userRole = "admin"（从数据库读取的字符串）

        // ========== 第四步：将接口要求的角色转换为枚举 ==========
        // "admin" → UserRoleEnum.ADMIN
        UserRoleEnum mustRoleEnum = UserRoleEnum.getEnumByValue(mustRole);
        // 如果 mustRole = ""（空字符串），mustRoleEnum = null

        // ========== 第五步：判断是否需要角色检查 ==========
        if (mustRoleEnum == null) {
            // 没有指定角色要求，只要登录就能访问
            return joinPoint.proceed();
        }

        // ========== 第六步：将用户的角色转换为枚举 ==========
        String userRoleValue = loginUser.getUserRole();  // "admin"
        UserRoleEnum userRoleEnum = UserRoleEnum.getEnumByValue(userRoleValue);
        // "admin" → UserRoleEnum.USER 或 UserRoleEnum.ADMIN

        // ========== 第七步：检查用户角色是否合法 ==========
        if (userRoleEnum == null) {
            // 用户的角色不是枚举中的值（比如数据库被篡改了）
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        // ========== 第八步：核心权限检查 ==========
        // 要求：用户角色必须匹配要求的角色
        // 例如：要求 ADMIN，用户是 USER → 拒绝
        //      要求 ADMIN，用户是 ADMIN → 放行
        if (!mustRoleEnum.equals(userRoleEnum)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        // ========== 第九步：权限检查通过，执行目标方法 ==========
        return joinPoint.proceed();
    }

}
