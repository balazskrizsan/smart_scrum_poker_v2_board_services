package com.kbalazsworks.board_services.modules.api_common.api.configs

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import kotlin.jvm.java

@Configuration
class SpringWebSecurityConfig {
    @Value("\${spring.security.oauth2.resourceserver.opaque.introspection-uri}")
    var introspectionUri: String? = null

    @Value("\${spring.security.oauth2.resourceserver.opaque.introspection-client-id}")
    var clientId: String? = null

    @Value("\${spring.security.oauth2.resourceserver.opaque.introspection-client-secret}")
    var clientSecret: String? = null

    companion object {
        private val logger = LoggerFactory.getLogger(SpringWebSecurityConfig::class.java)
    }

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        return http
            // stateless bearer-token API: no cookie-based auth exists, so csrf protection is unnecessary
            .csrf { csrf -> csrf.disable() }
            .authorizeHttpRequests { authz ->
                authz
                    // swagger / OpenAPI documentation is public
                    .requestMatchers(
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/v3/api-docs",
                        "/v3/api-docs.yaml",
                        "/v3/api-docs/**"
                    ).permitAll()
                    .anyRequest().authenticated()
            }
            .exceptionHandling { e -> e.authenticationEntryPoint(loggingAuthenticationEntry401Point()) }
            .oauth2ResourceServer { oauth2 ->
                oauth2
                    .opaqueToken { token ->
                        token
                            .introspectionUri(introspectionUri)
                            .introspectionClientCredentials(clientId, clientSecret)
                    }
            }
            .build()
    }

    private fun loggingAuthenticationEntry401Point(): AuthenticationEntryPoint {
        return AuthenticationEntryPoint { request: HttpServletRequest,
                                          response: HttpServletResponse,
                                          ex: AuthenticationException ->
            logger.warn(
                "401 Unauthorized – endpoint [{} {}], reason: {}",
                request.method,
                request.requestURI,
                ex.message
            )

            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized")
        }
    }

//    private fun loggingAccessDenied403Handler(): AccessDeniedHandler {
//        return AccessDeniedHandler { request: HttpServletRequest, response: HttpServletResponse, accessDeniedException: AccessDeniedException ->
////            log.warn(
////                "Access denied for request [{} {}], reason: {}, user: {}",
////                request.getMethod(),
////                request.getRequestURI(),
////                accessDeniedException.getMessage(),
////                if (request.getUserPrincipal() != null) request.getUserPrincipal().getName() else "anonymous"
////            )
//            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden")
//        }
}
