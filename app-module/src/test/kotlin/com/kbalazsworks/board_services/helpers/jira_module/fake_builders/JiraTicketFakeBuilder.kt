package com.kbalazsworks.board_services.helpers.jira_module.fake_builders

import java.time.LocalDateTime
import java.util.UUID

class JiraTicketFakeBuilder {
    companion object {
        val defaultUuid1: UUID = UUID.fromString("10000000-0000-0000-0000-000000001001")
        val defaultUuid2: UUID = UUID.fromString("10000000-0000-0000-0000-000000001002")
        const val defaultJiraIssueKey1 = "SSP-101"
        const val defaultJiraIssueKey2 = "SSP-102"
        const val defaultTitle1 = "preset ticket #1"
        const val defaultTitle2 = "preset ticket #2"
    }

    var uuid: UUID = defaultUuid1
    var jiraIssueKey: String = defaultJiraIssueKey1
    var title: String = defaultTitle1
    var createdAt: LocalDateTime = LocalDateTime.now().minusDays(1)
    var updatedAt: LocalDateTime = LocalDateTime.now().minusDays(1)

    fun build() = JiraTicketTestData(uuid, jiraIssueKey, title, createdAt, updatedAt)

    fun build2() = JiraTicketTestData(
        defaultUuid2,
        defaultJiraIssueKey2,
        defaultTitle2,
        createdAt,
        updatedAt
    )

    data class JiraTicketTestData(
        val uuid: UUID,
        val jiraIssueKey: String,
        val title: String,
        val createdAt: LocalDateTime,
        val updatedAt: LocalDateTime
    )
}
