package com.kbalazsworks.board_services.modules.jira.services

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * Resolves the ticket names of a Jira sprint via the enhanced Jira Software endpoint:
 * GET /rest/software/1.0/sprint/{sprintId}/issue
 * (the legacy /rest/agile/1.0 endpoints shut down on 2027-01-30, CHANGE-3193).
 */
@Service
class JiraSprintTicketNamesService(
    private val jiraApiClientService: JiraApiClientService
) {
    companion object {
        private val logger = LoggerFactory.getLogger(JiraSprintTicketNamesService::class.java)
    }

    fun ticketNames(cloudId: String, boardId: String, sprintId: String): List<String> {
        logger.info(
            "Resolving sprint ticket names: cloudId={}, boardId={}, sprintId={}",
            cloudId,
            boardId,
            sprintId
        )

        val issuesJson = jiraApiClientService.getIssuesJson(
            "/rest/software/1.0/sprint/{sprintId}/issue",
            sprintId
        )

        return jiraApiClientService.extractTicketNames(issuesJson)
    }
}
