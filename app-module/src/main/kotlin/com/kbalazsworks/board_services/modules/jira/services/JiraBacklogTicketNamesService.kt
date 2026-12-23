package com.kbalazsworks.board_services.modules.jira.services

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * Resolves the ticket names of a Jira board backlog via the enhanced Jira Software endpoint:
 * GET /rest/software/1.0/board/{boardId}/backlog
 * (the legacy /rest/agile/1.0 endpoints shut down on 2027-01-30, CHANGE-3193).
 */
@Service
class JiraBacklogTicketNamesService(
    private val jiraApiClientService: JiraApiClientService
) {
    companion object {
        private val logger = LoggerFactory.getLogger(JiraBacklogTicketNamesService::class.java)
    }

    fun ticketNames(cloudId: String, boardId: String): List<String> {
        logger.info("Resolving backlog ticket names: cloudId={}, boardId={}", cloudId, boardId)

        val issuesJson = jiraApiClientService.getIssuesJson(
            "/rest/software/1.0/board/{boardId}/backlog",
            boardId
        )

        return jiraApiClientService.extractTicketNames(issuesJson)
    }
}
