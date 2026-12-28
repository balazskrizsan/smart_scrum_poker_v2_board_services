package com.kbalazsworks.board_services.helpers

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestPropertySource

/**
 * Boots the full application in MOCK web environment against the real dev database
 * (localhost:4130, same pattern as backend_native e2e tests). The properties below
 * replace the env-var-only values so the tests run from the IDE without extra setup.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@TestPropertySource(
    properties = [
        "spring.application.env=TEST",
        "logback.logstash.full-host=localhost:5000",
        "spring.security.oauth2.resourceserver.opaque.introspection-uri=https://localhost:4040/connect/token/introspect",
        "spring.datasource.url=jdbc:postgresql://localhost:4130/app_db",
        "spring.datasource.username=admin",
        "spring.datasource.password=admin_pass",
        "server.ssl.enabled=false"
    ]
)
abstract class AbstractTest
