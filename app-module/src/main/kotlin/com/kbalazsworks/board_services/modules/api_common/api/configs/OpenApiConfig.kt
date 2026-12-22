package com.kbalazsworks.board_services.modules.api_common.api.configs

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.security.OAuthFlow
import io.swagger.v3.oas.annotations.security.OAuthFlows
import io.swagger.v3.oas.annotations.security.SecurityScheme
import org.springframework.context.annotation.Configuration

@Configuration
@SecurityScheme(
    name = "oauth2",
    type = SecuritySchemeType.OAUTH2,
    flows = OAuthFlows(
        clientCredentials = OAuthFlow(
            // identity service (Duende) token endpoint - local default, override per env in the yaml sync step
            tokenUrl = "https://localhost.balazskrizsan.com:4040/connect/token",
            scopes = []
        )
    )
)
class OpenApiConfig
