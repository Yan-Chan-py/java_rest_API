package ua.university.sms;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiDocConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("University SMS API")
                                .version("v1")
                                .description(
                                        "REST backend for managing students, teachers, courses "
                                                + "and enrollments (final project blueprint).")
                                .contact(new Contact().name("ua.university.sms")))
                .servers(List.of(new Server().url("/").description("Application root")));
    }
}
