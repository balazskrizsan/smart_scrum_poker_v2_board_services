package com.kbalazsworks.board_services.modules.jira.api.controllers

import com.kbalazsworks.board_services.modules.api_common.api.builders.ResponseEntityBuilder
import com.kbalazsworks.board_services.modules.api_common.api.value_objects.ResponseData
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/jira/ticket-names")
@Tag(name = "Jira", description = "Jira ticket data access - this service is the only one allowed to touch Jira data")
class JiraTicketNamesAction {

    companion object {
        private val logger = LoggerFactory.getLogger(JiraTicketNamesAction::class.java)

        // Static mock until the real Jira Software endpoint calls are implemented.
        val MOCK_TICKET_NAMES: List<String> = listOf(
            "Login page redesign",
            "Payment integration timeout fix",
            "API rate limiting for public endpoints",
            "User profile caching layer"
        )
    }

    @PostMapping
    @PreAuthorize("hasAuthority(\"board.jira\")")
    @Operation(
        summary = "Resolve ticket names of a Jira sprint/backlog section",
        description = "Currently only logs the incoming Jira identifiers. Later it calls the enhanced Jira Software endpoints and returns the ticket names (max 20).",
        security = [SecurityRequirement(name = "oauth2", scopes = ["board.jira"])]
    )
    fun jiraTicketNames(@RequestBody request: JiraTicketNamesRequest): ResponseEntity<ResponseData<List<String>>> {
        val mode = if (request.sprintId == null) "backlog" else "sprint"

        logger.info(
            "Jira ticket names requested: cloudId={}, boardId={}, sprintId={} ({} mode)",
            request.cloudId,
            request.boardId,
            request.sprintId,
            mode
        )

        // @todo: call the enhanced Jira Software endpoints with the caller's Atlassian OAuth session:
        // sprint:  GET /rest/software/1.0/sprint/{sprintId}/issue
        // backlog: GET /rest/software/1.0/board/{boardId}/backlog
        // and return the real ticket names, max 20.

        return ResponseEntityBuilder<List<String>>().apply {
            data = MOCK_TICKET_NAMES
        }.build()
    }

    data class JiraTicketNamesRequest(
        val cloudId: String,
        val boardId: String,
        // null means backlog mode
        val sprintId: String? = null
    )
}
