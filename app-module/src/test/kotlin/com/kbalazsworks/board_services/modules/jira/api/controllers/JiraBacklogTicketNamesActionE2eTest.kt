package com.kbalazsworks.board_services.modules.jira.api.controllers

import com.kbalazsworks.board_services.db.tables.JiraTicket.Companion.JIRA_TICKET
import com.kbalazsworks.board_services.helpers.AbstractE2eMockMvcTest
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

class JiraBacklogTicketNamesActionE2eTest : AbstractE2eMockMvcTest() {

    /**
     * Empty database (bare @SqlPreset only truncates): every fetched issue is inserted
     * with a freshly generated uuid. Keyless issues are dropped, duplicates collapse to
     * the first occurrence and a missing summary falls back to the issue key as title.
     */
    @Test
    @SqlPreset
    fun `backlog ticket references - keyless and duplicate issues are dropped, key is title fallback`() {
        // Arrange
        every { jiraApiClientService.getIssuesJson(any(), *anyVararg()) } returns """
            {"issues":[
                {"key":"SSP-201","fields":{"summary":"Backlog ticket one"}},
                {"fields":{"summary":"Keyless ticket"}},
                {"key":"SSP-201","fields":{"summary":"Backlog ticket one duplicate"}},
                {"key":"SSP-202"}
            ]}
        """.trimIndent()

        // Act & assert: api response
        mockMvc.perform(
            post("/api/v1/jira/backlog/ticket-names")
                .with(opaqueToken().authorities(SimpleGrantedAuthority("board.jira")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"cloudId":"cloud-1","boardId":"2"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].uuid").exists())
            .andExpect(jsonPath("$.data[0].name").value("Backlog ticket one"))
            .andExpect(jsonPath("$.data[0].key").doesNotExist())
            .andExpect(jsonPath("$.data[1].uuid").exists())
            .andExpect(jsonPath("$.data[1].name").value("SSP-202"))
            .andExpect(jsonPath("$.data[1].key").doesNotExist())

        // Assert: both unique issues were persisted with generated uuids
        assertThat(dslContext.fetchCount(JIRA_TICKET)).isEqualTo(2)
        val firstPersisted = dslContext.fetchOne(JIRA_TICKET, JIRA_TICKET.JIRA_ISSUE_KEY.eq("SSP-201"))
        assertThat(firstPersisted).isNotNull
        assertThat(firstPersisted!![JIRA_TICKET.TITLE]).isEqualTo("Backlog ticket one")
        assertThat(firstPersisted[JIRA_TICKET.UUID]).isNotNull
    }

    @Test
    @SqlPreset
    fun `backlog ticket references - jira failure returns bad gateway`() {
        // Arrange
        every { jiraApiClientService.getIssuesJson(any(), *anyVararg()) } throws
            IllegalStateException("jira is down")

        // Act & assert
        mockMvc.perform(
            post("/api/v1/jira/backlog/ticket-names")
                .with(opaqueToken().authorities(SimpleGrantedAuthority("board.jira")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"cloudId":"cloud-1","boardId":"2"}""")
        )
            .andExpect(status().isBadGateway)
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.errorCode").value(1))
    }
}
