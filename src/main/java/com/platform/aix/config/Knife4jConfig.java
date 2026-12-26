package com.platform.aix.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI3 接口文档配置。
 * <p>启动后访问 http://localhost:{server.port}/doc.html</p>
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI platformAixOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("platform-aix-framework 接口文档")
                        .description("platform-aix-framework 的 Spring MVC 接口。"
                                + " cmd_xxx 自定义协议接口不在 Knife4j 中展示，见 api-docs/API_OVERVIEW.md。")
                        .version("1.0.0"));
    }

    @Bean
    public GroupedOpenApi platformAixRestApi() {
        return GroupedOpenApi.builder()
                .group("platform-aix")
                .packagesToScan("com.platform.aix")
                .pathsToMatch("/**")
                .build();
    }
}

