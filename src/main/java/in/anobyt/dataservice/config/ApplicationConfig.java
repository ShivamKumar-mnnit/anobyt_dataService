package in.anobyt.dataservice.config;

import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.security.AuthUserArgumentResolver;
import in.anobyt.dataservice.audit.AdminAuditInterceptor;
import in.anobyt.dataservice.batches.BatchInviteInterceptor;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
@EnableMongoAuditing
@EnableScheduling
@EnableAsync
@RequiredArgsConstructor
public class ApplicationConfig implements WebMvcConfigurer {

    static {
        // AuthUser is resolved from the token, so it must not show up as a request parameter in Swagger.
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(AuthUser.class);
    }

    private final AdminAuditInterceptor adminAuditInterceptor;
    private final BatchInviteInterceptor batchInviteInterceptor;

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new AuthUserArgumentResolver());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAuditInterceptor).addPathPatterns("/api/v1/admin/**");
        registry.addInterceptor(batchInviteInterceptor).addPathPatterns("/api/v1/batches/**", "/api/v1/problems/**", "/api/v1/announcements",
                "/api/v1/students/me/**", "/api/v1/admin/**");
    }

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("Anobyt Data Service").version("v1")
                        .description("Website content, plans, subscriptions and learning services. "
                                + "Sign in through the Machine Token Service and send its access token."))
                .components(new Components().addSecuritySchemes("accessToken",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("accessToken"));
    }
}
