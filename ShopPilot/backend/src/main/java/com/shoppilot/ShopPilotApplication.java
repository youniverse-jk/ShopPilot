package com.shoppilot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ShopPilot 后端应用启动入口。
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@SpringBootApplication
public class ShopPilotApplication {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：启动 ShopPilot Spring Boot 应用并加载 Controller、应用 Facade 和基础设施配置。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param args 应用启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(ShopPilotApplication.class, args);
    }
}
