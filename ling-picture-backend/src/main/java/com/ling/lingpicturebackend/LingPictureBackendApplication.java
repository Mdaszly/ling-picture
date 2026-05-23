package com.ling.lingpicturebackend;

//import org.apache.shardingsphere.infra.config.algorithm.ShardingSphereAlgorithm;
//import org.apache.shardingsphere.spring.boot.ShardingSphereAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
// 分表功能已关闭：经评估，图片库单表百万级数据时，合理索引+缓存即可满足性能需求
// 分表代码保留供学习参考，实际通过索引优化：CREATE INDEX idx_spaceId ON picture(spaceId);

@SpringBootApplication
public class LingPictureBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(LingPictureBackendApplication.class, args);
    }

}
