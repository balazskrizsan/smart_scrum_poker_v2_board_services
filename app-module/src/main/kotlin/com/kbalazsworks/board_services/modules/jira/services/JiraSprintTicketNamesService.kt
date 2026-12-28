package com.kbalazsworks.board_services.modules.jira.services

import com.kbalazsworks.board_services.modules.jira.repositories.JiraTicketRepository
import com.kbalazsworks.board_services.modules.jira.value_objects.JiraTicketReference
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * Resolves the ticket references (our own uuid + title) of a Jira sprint via the enhanced
 * Jira Software endpoint:
 * GET /rest/software/1.0/sprint/{sprintId}/issue
 * (the legacy /rest/agile/1.0 endpoints shut down on 2027-01-30, CHANGE-3193).
 *
 * The jira issue keys are upserted into the jira_ticket mapping table before responding;
 * only the generated uuid and the title leave this service.
 */
@Service
class JiraSprintTicketNamesService(
    private val jiraApiClientService: JiraApiClientService,
    private val jiraTicketRepository: JiraTicketRepository
) {
    companion object {
        private val logger = LoggerFactory.getLogger(JiraSprintTicketNamesService::class.java)
    }

    fun ticketReferences(cloudId: String, boardId: String, sprintId: String): List<JiraTicketReference> {
        logger.info(
            "Resolving sprint ticket references: cloudId={}, boardId={}, sprintId={}",
            cloudId,
            boardId,
            sprintId
        )

        val issuesJson = jiraApiClientService.getIssuesJson(
            "/rest/software/1.0/sprint/{sprintId}/issue",
            sprintId
        )

        return jiraTicketRepository.upsertAllAndSelectReferences(
            jiraApiClientService.extractTicketReferences(issuesJson)
        )
    }
}
