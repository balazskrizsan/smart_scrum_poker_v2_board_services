package com.kbalazsworks.board_services.modules.jira.api.controllers

import com.kbalazsworks.board_services.modules.api_common.api.builders.ResponseEntityBuilder
import com.kbalazsworks.board_services.modules.api_common.api.value_objects.ResponseData
import com.kbalazsworks.board_services.modules.jira.services.JiraSprintTicketNamesService
import com.kbalazsworks.board_services.modules.jira.value_objects.JiraTicketReference
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/jira/sprint/ticket-names")
@Tag(name = "Jira", description = "Jira ticket data access - this service is the only one allowed to touch Jira data")
class JiraSprintTicketNamesAction(
    private val jiraSprintTicketNamesService: JiraSprintTicketNamesService
) {
    companion object {
        private val logger = LoggerFactory.getLogger(JiraSprintTicketNamesAction::class.java)
    }

    @PostMapping
    @PreAuthorize("hasAuthority(\"board.jira\")")
    @Operation(
        summary = "Resolve ticket names of a Jira sprint",
        description = "Calls the enhanced Jira Software sprint endpoint (GET /rest/software/1.0/sprint/{sprintId}/issue) and returns the ticket names (max 20).",
        security = [SecurityRequirement(name = "oauth2", scopes = ["board.jira"])]
    )
    fun jiraSprintTicketNames(
        @RequestBody request: JiraSprintTicketNamesRequest
    ): ResponseEntity<ResponseData<List<JiraTicketReference>>> {
        logger.info(
            "Jira sprint ticket names requested: cloudId={}, boardId={}, sprintId={}",
            request.cloudId,
            request.boardId,
            request.sprintId
        )

        return try {
            ResponseEntityBuilder<List<JiraTicketReference>>().apply {
                data = jiraSprintTicketNamesService.ticketReferences(
                    request.cloudId,
                    request.boardId,
                    request.sprintId
                )
            }.build()
        } catch (e: Exception) {
            logger.error("Jira sprint ticket names resolution failed: {}", e.message, e)
            ResponseEntityBuilder<List<JiraTicketReference>>().apply {
                errorCode = 1
                statusCode = HttpStatus.BAD_GATEWAY
            }.build()
        }
    }

    data class JiraSprintTicketNamesRequest(
        val cloudId: String,
        val boardId: String,
        val sprintId: String
    )
}
