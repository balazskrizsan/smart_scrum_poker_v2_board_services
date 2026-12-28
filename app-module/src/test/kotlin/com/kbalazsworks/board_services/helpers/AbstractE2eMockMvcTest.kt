package com.kbalazsworks.board_services.helpers

import com.kbalazsworks.board_services.modules.jira.services.JiraApiClientService
import com.ninjasquad.springmockk.SpykBean
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc

/**
 * MockMvc based e2e base: the real filter chain + controllers + services + jOOQ repository
 * run against the dev database, only the outbound Jira HTTP call is cut off by spying
 * [JiraApiClientService] (getIssuesJson is stubbed per test, extractTicketReferences stays real).
 */
@AutoConfigureMockMvc
abstract class AbstractE2eMockMvcTest : AbstractIntegrationTest() {
    @field:Autowired
    protected lateinit var mockMvc: MockMvc

    @field:SpykBean
    protected lateinit var jiraApiClientService: JiraApiClientService
}
