package com.corepay.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.lifecycle.Startables;

import java.util.Locale;
import java.util.stream.Stream;

@SpringBootTest(properties = {
        "spring.task.scheduling.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Testcontainers
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:15-alpine");

    static final GenericContainer<?> REDIS =
            new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

        static {
                String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
                if (osName.contains("win")) {
                        String dockerHost = System.getenv("DOCKER_HOST");
                        if (dockerHost == null || dockerHost.isBlank()) {
                                dockerHost = System.getProperty("docker.host");
                        }
                        if (dockerHost == null || dockerHost.isBlank()) {
                                dockerHost = "npipe:////./pipe/dockerDesktopLinuxEngine";
                        }

                        System.setProperty("docker.client.strategy",
                                        System.getProperty("docker.client.strategy",
                                                        "org.testcontainers.dockerclient.NpipeSocketClientProviderStrategy"));
                        System.setProperty("docker.host", dockerHost);
                        System.setProperty("api.version", System.getProperty("api.version", "1.53"));
                } else {
                        String dockerHost = System.getenv("DOCKER_HOST");
                        if (dockerHost != null && !dockerHost.isBlank()) {
                                System.setProperty("docker.host", dockerHost);
                        }
                }

                Startables.deepStart(Stream.of(POSTGRES, REDIS)).join();
        }

        @DynamicPropertySource
        static void configureProperties(DynamicPropertyRegistry registry) {
                registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
                registry.add("spring.datasource.username", POSTGRES::getUsername);
                registry.add("spring.datasource.password", POSTGRES::getPassword);

                registry.add("spring.data.redis.host", REDIS::getHost);
                registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        }
}
