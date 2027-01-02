package com.kbalazsworks.board_services.modules.jira.repositories

import com.kbalazsworks.board_services.db.tables.JiraTicket.Companion.JIRA_TICKET
import com.kbalazsworks.board_services.modules.jira.value_objects.JiraIssueData
import com.kbalazsworks.board_services.modules.jira.value_objects.JiraTicketReference
import org.jooq.DSLContext
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.UUID

@Repository
class JiraTicketRepository(
    private val dslContext: DSLContext
) {
    /**
     * Resolves an opaque consumer-facing uuid back to the internal jira issue key.
     * Returns null for unknown uuids - the caller treats that as a rejected write-back.
     */
    fun getJiraIssueKeyByUuid(uuid: UUID): String? =
        dslContext.select(JIRA_TICKET.JIRA_ISSUE_KEY)
            .from(JIRA_TICKET)
            .where(JIRA_TICKET.UUID.eq(uuid))
            .fetchOne(JIRA_TICKET.JIRA_ISSUE_KEY)
    /**
     * Upserts the freshly fetched jira issues (title refresh included) and returns the
     * stable uuid + title pairs in the original input order. The uuid of an already known
     * jira issue key never changes, so backend tickets keep pointing to the same jira issue.
     */
    @Transactional
    fun upsertAllAndSelectReferences(issues: List<JiraIssueData>): List<JiraTicketReference> {
        if (issues.isEmpty()) {
            return emptyList()
        }

        val now = LocalDateTime.now()

        issues.forEach { issue ->
            dslContext.insertInto(JIRA_TICKET)
                .set(JIRA_TICKET.UUID, UUID.randomUUID())
                .set(JIRA_TICKET.JIRA_ISSUE_KEY, issue.key)
                .set(JIRA_TICKET.TITLE, issue.title)
                .set(JIRA_TICKET.CREATED_AT, now)
                .set(JIRA_TICKET.UPDATED_AT, now)
                .onConflict(JIRA_TICKET.JIRA_ISSUE_KEY)
                .doUpdate()
                .set(JIRA_TICKET.TITLE, issue.title)
                .set(JIRA_TICKET.UPDATED_AT, now)
                .execute()
        }

        val rowsByKey = dslContext
            .select(JIRA_TICKET.UUID, JIRA_TICKET.TITLE, JIRA_TICKET.JIRA_ISSUE_KEY)
            .from(JIRA_TICKET)
            .where(JIRA_TICKET.JIRA_ISSUE_KEY.`in`(issues.map { it.key }))
            .fetch()
            .associateBy { it.get(JIRA_TICKET.JIRA_ISSUE_KEY) }

        return issues.mapNotNull { issue ->
            rowsByKey[issue.key]?.let { row ->
                JiraTicketReference(
                    uuid = checkNotNull(row.get(JIRA_TICKET.UUID)),
                    name = checkNotNull(row.get(JIRA_TICKET.TITLE))
                )
            }
        }
    }
}
