package com.kbalazsworks.board_services.modules.jira.value_objects

import java.util.UUID

/**
 * The only ticket representation allowed to leave this service towards backend/frontend:
 * our own generated uuid plus the ticket title. The jira issue key never crosses the boundary.
 */
data class JiraTicketReference(
    val uuid: UUID,
    val name: String
)

/**
 * Internal extraction result of a jira issue payload: the jira-side key and the title.
 * Never exposed on any API response.
 */
data class JiraIssueData(
    val key: String,
    val title: String
)
