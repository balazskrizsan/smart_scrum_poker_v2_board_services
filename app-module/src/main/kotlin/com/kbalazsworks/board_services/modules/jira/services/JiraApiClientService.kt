package com.kbalazsworks.board_services.modules.jira.services

import com.kbalazsworks.board_services.common.services.ApplicationPropertiesService
import com.kbalazsworks.board_services.modules.jira.value_objects.JiraIssueData
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import java.util.Base64
import kotlin.math.abs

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

        // application.properties falls back to this prefix when an env var is not set.
        private const val CONFIG_PLACEHOLDER_PREFIX = "please_set_env_var"

        // Heuristic only (warn, never fail): classic Atlassian API tokens are 192 chars,
        // anything dramatically shorter is almost certainly a password or a truncated paste.
        private const val MIN_PLAUSIBLE_API_TOKEN_LENGTH = 100
    }

    private val jsonMapper = JsonMapper.builder().build()

    private val restClient: RestClient by lazy {
        // trim: credentials pasted from a password manager often carry trailing whitespace/newlines,
        // which silently corrupts the basic auth header and surfaces as an opaque Jira-side 401.
        val siteBaseUrl = applicationPropertiesService.jiraSiteBaseUrl.trim()
        val authEmail = applicationPropertiesService.jiraAuthEmail.trim()
        val authApiToken = applicationPropertiesService.jiraAuthApiToken.trim()

        requireJiraConfigUsable(siteBaseUrl, authEmail, authApiToken)

        logger.info(
            "Jira client config: siteBaseUrl={}, authEmail={}, apiTokenLength={}",
            siteBaseUrl,
            maskEmail(authEmail),
            authApiToken.length
        )

        if (siteBaseUrl.contains("api.atlassian.com")) {
            logger.warn(
                "jira.site-base-url points to api.atlassian.com - basic auth API tokens are only " +
                    "accepted on the site domain itself (https://<site>.atlassian.net)"
            )
        }

        if (authApiToken.length < MIN_PLAUSIBLE_API_TOKEN_LENGTH) {
            logger.warn(
                "jira.auth.api-token is only {} characters - classic Atlassian API tokens are 192; " +
                    "verify an API token was pasted (id.atlassian.com/manage-profile/security/api-tokens), " +
                    "not a password",
                authApiToken.length
            )
        }

        val basicAuthCredentials = Base64.getEncoder().encodeToString(
            "$authEmail:$authApiToken".toByteArray(Charsets.UTF_8)
        )

        RestClient.builder()
            .baseUrl(siteBaseUrl)
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic $basicAuthCredentials")
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    /**
     * A missing Jira config reaches Atlassian as an invalid basic auth header and comes back as
     * 401 "Client must be authenticated to access this resource." with no hint about the real
     * cause. Failing fast here turns that into an actionable error.
     */
    private fun requireJiraConfigUsable(siteBaseUrl: String, authEmail: String, authApiToken: String) {
        val problems = buildList {
            if (siteBaseUrl.isConfigMissing()) add("jira.site-base-url (env JIRA_SITE_BASE_URL) is not set")
            if (authEmail.isConfigMissing()) add("jira.auth.email (env JIRA_AUTH_EMAIL) is not set")
            else if ('@' !in authEmail) {
                add("jira.auth.email (env JIRA_AUTH_EMAIL) is not an email address")
            }
            if (authApiToken.isConfigMissing()) add("jira.auth.api-token (env JIRA_AUTH_API_TOKEN) is not set")
        }

        require(problems.isEmpty()) {
            "Jira client misconfigured: ${problems.joinToString("; ")}. " +
                "Invalid or missing Jira auth surfaces as " +
                "401 'Client must be authenticated to access this resource.'"
        }
    }

    private fun String.isConfigMissing() = isBlank() || startsWith(CONFIG_PLACEHOLDER_PREFIX)

    private fun maskEmail(email: String): String {
        val atIndex = email.indexOf('@')
        return if (atIndex > 0) "${email.first()}***${email.substring(atIndex)}" else "***"
    }

    fun getIssuesJson(pathTemplate: String, vararg uriVariables: Any): String {
        val responseBody = restClient.get()
            .uri(pathTemplate, *uriVariables)
            .retrieve()
            .body(String::class.java)

        logger.info("Jira: GET {} -> {}", pathTemplate, responseBody)

        return responseBody ?: throw IllegalStateException("Empty response body from Jira: GET $pathTemplate")
    }

    /**
     * Writes the final poker score back into the issue's story points field:
     * PUT /rest/api/3/issue/{issueKey} {"fields":{"<storyPointsFieldId>":score}}
     * Any non-2xx Jira answer surfaces as an exception - the caller treats that as a failed write-back.
     */
    fun writeBackStoryPoint(issueKey: String, score: Double) {
        logger.info("Calling Jira: PUT /rest/api/3/issue/{} score={}", issueKey, score)

        val fieldId = applicationPropertiesService.jiraStoryPointsFieldId

        val putResponse = restClient.put()
            .uri("/rest/api/3/issue/{issueKey}", issueKey)
            .contentType(MediaType.APPLICATION_JSON)
            .body(mapOf("fields" to mapOf(fieldId to score)))
            .retrieve()
            .toBodilessEntity()

        logger.info(
            "Jira response: PUT /rest/api/3/issue/{} -> {} (write accepted, verifying read-back)",
            issueKey,
            putResponse.statusCode.value()
        )

        verifyStoryPointWritten(issueKey, fieldId, score)
    }

    /**
     * PUT /rest/api/3/issue silently ignores fields that do not exist on the instance or are
     * missing from the issue's edit screen - it still answers 204. Reading the field back is
     * the only way to tell a real write apart from a silently dropped one, which otherwise
     * surfaces as "success" while nothing changed in Jira.
     */
    private fun verifyStoryPointWritten(issueKey: String, fieldId: String, score: Double) {
        val issueJson = restClient.get()
            .uri("/rest/api/3/issue/{issueKey}?fields={fieldId}", issueKey, fieldId)
            .retrieve()
            .body(String::class.java)

        logger.info("Jira: GET /rest/api/3/issue/{}?fields={} -> {}", issueKey, fieldId, issueJson)

        if (issueJson == null) {
            throw IllegalStateException("Empty response body from Jira: GET /rest/api/3/issue/$issueKey")
        }

        val writtenValue = jsonMapper.readTree(issueJson).get("fields")?.get(fieldId)
            ?.takeUnless { it.isNull }?.asDouble()

        if (writtenValue == null || abs(writtenValue - score) > 0.0001) {
            throw IllegalStateException(
                "Story point write-back verification failed for $issueKey: field $fieldId reads back " +
                    "${writtenValue?.toString() ?: "null"} instead of $score. " +
                    "Check that jira.story-points-field-id (env JIRA_STORY_POINTS_FIELD_ID) matches the " +
                    "instance's story points field id and that the field is on the issue's edit screen."
            )
        }
    }

    /**
     * Enhanced Jira Software endpoints return the issues in an "issues" array where each
     * element carries the issue key plus the summary either directly or under "fields".
     * The title falls back to the key when no summary is present. Issues without a key are
     * dropped (they cannot be written back later anyway), duplicates are removed by key and
     * the result is truncated to [TICKET_NAMES_LIMIT].
     */
    fun extractTicketReferences(issuesJson: String): List<JiraIssueData> {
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
                val key = issue.get("key")?.asString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = issue.get("summary")?.asString()?.takeIf { it.isNotBlank() }
                    ?: issue.get("fields")?.get("summary")?.asString()?.takeIf { it.isNotBlank() }
                    ?: key

                JiraIssueData(key = key, title = title)
            }
            .distinctBy { it.key }
            .take(TICKET_NAMES_LIMIT)
    }
}
