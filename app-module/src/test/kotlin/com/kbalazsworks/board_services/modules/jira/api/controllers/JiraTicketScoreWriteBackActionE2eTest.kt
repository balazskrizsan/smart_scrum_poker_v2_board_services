package com.kbalazsworks.board_services.modules.jira.api.controllers

import com.kbalazsworks.board_services.db_presets.Insert1JiraTicket
import com.kbalazsworks.board_services.helpers.AbstractE2eMockMvcTest
import com.kbalazsworks.board_services.helpers.jira_module.fake_builders.JiraTicketFakeBuilder
import com.kbalazsworks.board_services.test_aspects.SqlPreset
import io.mockk.every
import io.mockk.just
import io.mockk.Runs
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.opaqueToken
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class JiraTicketScoreWriteBackActionE2eTest : AbstractE2eMockMvcTest() {

    /**
     * Happy path: the preset uuid resolves to SSP-101 in the mapping table and the
     * outbound Jira PUT succeeds - the api answers with data=true. The jira issue key
     * never appears in the request or the response.
     */
    @Test
    @SqlPreset(presets = [Insert1JiraTicket::class])
    fun `ticket score write-back - known uuid writes the score back to jira`() {
        // Arrange
        every { jiraApiClientService.writeBackStoryPoint(any(), any()) } just Runs

        // Act & assert
        mockMvc.perform(
            post("/api/v1/jira/ticket-scores")
                .with(opaqueToken().authorities(SimpleGrantedAuthority("board.jira")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"uuid":"${JiraTicketFakeBuilder.defaultUuid1}","score":5.0}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data").value(true))

        verify(exactly = 1) {
            jiraApiClientService.writeBackStoryPoint(JiraTicketFakeBuilder.defaultJiraIssueKey1, 5.0)
        }
    }

    /**
     * Unknown uuid: nothing in the mapping table matches - the write-back is rejected
     * (data=false) and Jira is never called.
     */
    @Test
    fun `ticket score write-back - unknown uuid is rejected without calling jira`() {
        mockMvc.perform(
            post("/api/v1/jira/ticket-scores")
                .with(opaqueToken().authorities(SimpleGrantedAuthority("board.jira")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"uuid":"99999999-9999-9999-9999-999999999999","score":5.0}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data").value(false))

        verify(exactly = 0) { jiraApiClientService.writeBackStoryPoint(any(), any()) }
    }

    /**
     * Jira-side failure: the outbound PUT throws - the caller gets 502 with errorCode=1,
     * matching the ticket-names endpoints' failure contract.
     */
    @Test
    @SqlPreset(presets = [Insert1JiraTicket::class])
    fun `ticket score write-back - jira failure surfaces as bad gateway`() {
        every { jiraApiClientService.writeBackStoryPoint(any(), any()) } throws RuntimeException("jira down")

        mockMvc.perform(
            post("/api/v1/jira/ticket-scores")
                .with(opaqueToken().authorities(SimpleGrantedAuthority("board.jira")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"uuid":"${JiraTicketFakeBuilder.defaultUuid1}","score":5.0}""")
        )
            .andExpect(status().isBadGateway)
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.errorCode").value(1))
    }

    @Test
    fun `ticket score write-back - unauthenticated request is rejected`() {
        mockMvc.perform(
            post("/api/v1/jira/ticket-scores")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"uuid":"${JiraTicketFakeBuilder.defaultUuid1}","score":5.0}""")
        )
            .andExpect(status().isUnauthorized)
    }
}
