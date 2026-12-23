package com.kbalazsworks.board_services.modules.jira.services

import com.kbalazsworks.board_services.common.services.ApplicationPropertiesService
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import java.util.Base64

/**
 * Common Jira Software Cloud HTTP access: authentication, request execution and
 * ticket name extraction shared by the sprint and backlog services.
 *
 * Current auth mode: Atlassian API token basic auth (email + api token) against the
 * configured site base url. The cloudId is only logged; with basic auth the enhanced
 * endpoints must be called on the site domain itself. Per-user Atlassian OAuth (3LO)
 * bearer tokens routed via /ex/jira/{cloudId} are the planned next iteration.
 */
@Service
class JiraApiClientService(
    private val applicationPropertiesService: ApplicationPropertiesService
) {
    companion object {
        private val logger = LoggerFactory.getLogger(JiraApiClientService::class.java)

        // Company policy: never return more than this many ticket names.
        const val TICKET_NAMES_LIMIT = 20
    }

    private val jsonMapper = JsonMapper.builder().build()

    private val restClient: RestClient by lazy {
        val basicAuthCredentials = Base64.getEncoder().encodeToString(
            "${applicationPropertiesService.jiraAuthEmail}:${applicationPropertiesService.jiraAuthApiToken}"
                .toByteArray(Charsets.UTF_8)
        )

        RestClient.builder()
            .baseUrl(applicationPropertiesService.jiraSiteBaseUrl)
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic $basicAuthCredentials")
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    fun getIssuesJson(pathTemplate: String, vararg uriVariables: Any): String {
        logger.info("Calling Jira: GET {}", pathTemplate)

        return restClient.get()
            .uri(pathTemplate, *uriVariables)
            .retrieve()
            .body(String::class.java)
            ?: throw IllegalStateException("Empty response body from Jira: GET $pathTemplate")
    }

    /**
     * Enhanced Jira Software endpoints return the issues in an "issues" array where each
     * element carries the summary either directly or under "fields"; the issue key is the
     * fallback when no summary is present. Truncated to [TICKET_NAMES_LIMIT].
     */
    fun extractTicketNames(issuesJson: String): List<String> {
        val root = jsonMapper.readTree(issuesJson)

        val issuesNode = when {
            root.isArray -> root
            root.isObject && root.get("issues")?.isArray == true -> root.get("issues")
            else -> null
        }

        if (issuesNode == null) {
            logger.warn("Unexpected Jira response shape: no issues array found")
            return emptyList()
        }

        return issuesNode
            .mapNotNull { issue ->
                issue.get("summary")?.asString()?.takeIf { it.isNotBlank() }
                    ?: issue.get("fields")?.get("summary")?.asString()?.takeIf { it.isNotBlank() }
                    ?: issue.get("key")?.asString()
            }
            .take(TICKET_NAMES_LIMIT)
    }
}
