package com.kbalazsworks.board_services.db_migrations

import org.flywaydb.core.api.migration.Context
import org.jooq.impl.DSL.constraint
import org.jooq.impl.SQLDataType.TIMESTAMP
import org.jooq.impl.SQLDataType.UUID
import org.jooq.impl.SQLDataType.VARCHAR

/**
 * Jira issue identity mapping: the jira issue key and title never leave this service,
 * consumers (backend/frontend) only ever see the generated uuid and the title.
 *
 * The uuid is stable per jira issue key: re-fetching the same issue keeps the original
 * uuid so backend tickets can reference it for the jira write-back.
 */
class V000001__jira_ticket : AbstractBaseJooqMigration() {
    override fun migrate(context: Context) {
        val dslContext = getDslContext(context)

        dslContext.createTable("jira_ticket")
            .column("uuid", UUID.nullable(false))
            .column("jira_issue_key", VARCHAR.nullable(false))
            .column("title", VARCHAR.nullable(false))
            .column("created_at", TIMESTAMP.nullable(false))
            .column("updated_at", TIMESTAMP.nullable(false))
            .constraints(
                constraint("jira_ticket__pk___uuid").primaryKey("uuid"),
                constraint("jira_ticket__unique___jira_issue_key").unique("jira_issue_key")
            )
            .execute()
    }
}
