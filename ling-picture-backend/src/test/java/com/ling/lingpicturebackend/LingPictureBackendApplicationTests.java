package com.ling.lingpicturebackend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledForJreRange;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootTest
@MapperScan("com.ling.lingpicturebackend.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)  // ✅ 正确 - 用于 AOP
class LingPictureBackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
