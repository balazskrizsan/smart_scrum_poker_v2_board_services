package com.kbalazsworks.board_services.modules.jira.services

import com.kbalazsworks.board_services.common.services.ApplicationPropertiesService
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/**
 * Regression guard for the opaque Jira-side 401 "Client must be authenticated to access this
 * resource." that missing JIRA_* env vars used to cause: the client must fail fast with the
 * exact configuration keys instead of sending an invalid basic auth header to Atlassian.
 */
class JiraApiClientServiceTest {

    private fun serviceWith(siteBaseUrl: String, email: String, apiToken: String): JiraApiClientService {
        val properties = ApplicationPropertiesService().apply {
            jiraSiteBaseUrl = siteBaseUrl
            jiraAuthEmail = email
            jiraAuthApiToken = apiToken
            jiraStoryPointsFieldId = "customfield_10016"
        }
        return JiraApiClientService(properties)
    }

    @Test
    fun `placeholder jira config fails fast naming every missing env var`() {
        val service = serviceWith(
            "please_set_env_var/jira.site-base-url",
            "please_set_env_var/jira.auth.email",
            "please_set_env_var/jira.auth.api-token"
        )

        assertThatThrownBy { service.getIssuesJson("/rest/software/1.0/sprint/{sprintId}/issue", "3") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("JIRA_SITE_BASE_URL")
            .hasMessageContaining("JIRA_AUTH_EMAIL")
            .hasMessageContaining("JIRA_AUTH_API_TOKEN")
    }

    @Test
    fun `blank jira auth email fails fast naming only the email config`() {
        val service = serviceWith("https://example.atlassian.net", "  \n", "token")

        assertThatThrownBy { service.getIssuesJson("/rest/software/1.0/sprint/{sprintId}/issue", "3") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage(
                "Jira client misconfigured: jira.auth.email (env JIRA_AUTH_EMAIL) is not set. " +
                    "Invalid or missing Jira auth surfaces as " +
                    "401 'Client must be authenticated to access this resource.'"
            )
    }

    @Test
    fun `non-email jira auth email fails fast with an explicit reason`() {
        // the live 401 root cause: a plain username instead of the Atlassian account email
        val service = serviceWith("https://example.atlassian.net", "not-an-email", "token")

        assertThatThrownBy { service.getIssuesJson("/rest/software/1.0/sprint/{sprintId}/issue", "3") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage(
                "Jira client misconfigured: jira.auth.email (env JIRA_AUTH_EMAIL) is not an email address. " +
                    "Invalid or missing Jira auth surfaces as " +
                    "401 'Client must be authenticated to access this resource.'"
            )
    }
}
