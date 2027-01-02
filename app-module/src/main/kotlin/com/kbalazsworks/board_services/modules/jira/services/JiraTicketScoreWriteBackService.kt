package com.kbalazsworks.board_services.modules.jira.services

import com.kbalazsworks.board_services.modules.jira.repositories.JiraTicketRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.UUID

/**
 * Writes a finished poker score back to the Jira ticket behind an opaque uuid.
 *
 * Flow: uuid -> jira issue key (jira_ticket mapping table) -> PUT /rest/api/3/issue/{key}
 * with the configured story points field. Unknown uuids are rejected without touching Jira;
 * a failing Jira call throws and the controller reports it as a bad gateway.
 */
@Service
class JiraTicketScoreWriteBackService(
    private val jiraApiClientService: JiraApiClientService,
    private val jiraTicketRepository: JiraTicketRepository
) {
    companion object {
        private val logger = LoggerFactory.getLogger(JiraTicketScoreWriteBackService::class.java)
    }

    fun writeBack(uuid: UUID, score: Double): Boolean {
        logger.info("Ticket score write-back requested: uuid={}, score={}", uuid, score)

        val issueKey = jiraTicketRepository.getJiraIssueKeyByUuid(uuid)
        if (issueKey == null) {
            logger.warn("Ticket score write-back rejected: unknown uuid={}", uuid)
            return false
        }

        jiraApiClientService.writeBackStoryPoint(issueKey, score)

        return true
    }
}
