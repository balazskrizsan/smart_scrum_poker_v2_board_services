package com.kbalazsworks.board_services.db_presets

import com.kbalazsworks.board_services.db.tables.JiraTicket.Companion.JIRA_TICKET
import com.kbalazsworks.board_services.helpers.jira_module.fake_builders.JiraTicketFakeBuilder
import org.jooq.DSLContext

class Insert1JiraTicket : IInsert {
    override fun runParent() {
    }

    override fun run(dslContext: DSLContext) {
        val ticket = JiraTicketFakeBuilder().build()
        dslContext.insertInto(JIRA_TICKET)
            .set(JIRA_TICKET.UUID, ticket.uuid)
            .set(JIRA_TICKET.JIRA_ISSUE_KEY, ticket.jiraIssueKey)
            .set(JIRA_TICKET.TITLE, ticket.title)
            .set(JIRA_TICKET.CREATED_AT, ticket.createdAt)
            .set(JIRA_TICKET.UPDATED_AT, ticket.updatedAt)
            .execute()
    }
}
