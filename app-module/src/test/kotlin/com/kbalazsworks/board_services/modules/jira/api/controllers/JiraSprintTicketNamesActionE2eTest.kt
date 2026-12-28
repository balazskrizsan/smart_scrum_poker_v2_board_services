package com.kbalazsworks.board_services.modules.jira.api.controllers

import com.kbalazsworks.board_services.db.tables.JiraTicket.Companion.JIRA_TICKET
import com.kbalazsworks.board_services.db_presets.Insert1JiraTicket
import com.kbalazsworks.board_services.helpers.AbstractE2eMockMvcTest
import com.kbalazsworks.board_services.helpers.jira_module.fake_builders.JiraTicketFakeBuilder
import com.kbalazsworks.board_services.test_aspects.SqlPreset
import io.mockk.every
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.opaqueToken
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class JiraSprintTicketNamesActionE2eTest : AbstractE2eMockMvcTest() {

    /**
     * The core mapping guarantee: the preset sql row already binds SSP-101 to a fixed uuid.
     * Jira "answers" with a renamed SSP-101 plus a brand new SSP-102 - the response must
     * keep the preset uuid for SSP-101 (never a new one), carry the refreshed title and
     * never leak the jira issue key. The persisted row is re-read and validated as well.
     */
    @Test
    @SqlPreset(presets = [Insert1JiraTicket::class])
    fun `sprint ticket references - existing jira key keeps preset uuid and refreshes title`() {
        // Arrange
        every { jiraApiClientService.getIssuesJson(any(), *anyVararg()) } returns """
            {"issues":[
                {"key":"SSP-101","fields":{"summary":"Renamed ticket title"}},
                {"key":"SSP-102","fields":{"summary":"Brand new ticket"}}
            ]}
        """.trimIndent()

        // Act & assert: api response
        mockMvc.perform(
            post("/api/v1/jira/sprint/ticket-names")
                .with(opaqueToken().authorities(SimpleGrantedAuthority("board.jira")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"cloudId":"cloud-1","boardId":"2","sprintId":"7"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].uuid").value(JiraTicketFakeBuilder.defaultUuid1.toString()))
            .andExpect(jsonPath("$.data[0].name").value("Renamed ticket title"))
            .andExpect(jsonPath("$.data[0].key").doesNotExist())
            .andExpect(jsonPath("$.data[1].uuid").exists())
            .andExpect(jsonPath("$.data[1].name").value("Brand new ticket"))
            .andExpect(jsonPath("$.data[1].key").doesNotExist())

        // Assert: the database state behind the response
        val persisted = dslContext.fetchOne(JIRA_TICKET, JIRA_TICKET.JIRA_ISSUE_KEY.eq("SSP-101"))
        assertThat(persisted).isNotNull
        assertThat(persisted!![JIRA_TICKET.UUID]).isEqualTo(JiraTicketFakeBuilder.defaultUuid1)
        assertThat(persisted[JIRA_TICKET.TITLE]).isEqualTo("Renamed ticket title")
    }

    @Test
    fun `sprint ticket references - unauthenticated request is rejected`() {
        mockMvc.perform(
            post("/api/v1/jira/sprint/ticket-names")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"cloudId":"cloud-1","boardId":"2","sprintId":"7"}""")
        )
            .andExpect(status().isUnauthorized)
    }
}
