package vn.edu.uit.loyalty.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * OpenAPI / SpringDoc configuration active when the {@code api-docs} profile is enabled.
 */
@Configuration
@Profile(Constants.SPRING_PROFILE_API_DOCS)
public class OpenApiConfiguration {

    @Bean
    public OpenAPI customOpenAPI(ApplicationProperties properties) {
        var apiDocs = properties.getApiDocs();
        return new OpenAPI().info(
            new Info()
                .title(apiDocs.getTitle())
                .description(apiDocs.getDescription())
                .version(apiDocs.getVersion())
                .license(new License().name(apiDocs.getLicense()))
        );
    }

    @Bean
    public GroupedOpenApi defaultOpenApi() {
        return GroupedOpenApi.builder().group("default").pathsToMatch("/api/**").build();
    }

    @Bean
    public GroupedOpenApi managementOpenApi() {
        return GroupedOpenApi.builder().group("management").pathsToMatch("/management/**").build();
    }
}
