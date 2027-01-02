package com.kbalazsworks.board_services.modules.jira.api.controllers

import com.kbalazsworks.board_services.modules.api_common.api.builders.ResponseEntityBuilder
import com.kbalazsworks.board_services.modules.api_common.api.value_objects.ResponseData
import com.kbalazsworks.board_services.modules.jira.services.JiraTicketScoreWriteBackService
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
import java.util.UUID

@RestController
@RequestMapping("/api/v1/jira/ticket-scores")
@Tag(name = "Jira", description = "Jira ticket data access - this service is the only one allowed to touch Jira data")
class JiraTicketScoreWriteBackAction(
    private val jiraTicketScoreWriteBackService: JiraTicketScoreWriteBackService
) {
    companion object {
        private val logger = LoggerFactory.getLogger(JiraTicketScoreWriteBackAction::class.java)
    }

    @PostMapping
    @PreAuthorize("hasAuthority(\"board.jira\")")
    @Operation(
        summary = "Write back a finished poker score to the Jira ticket",
        description = "Resolves the opaque ticket uuid to the internal Jira issue and writes the final story point score back to Jira. The caller never sees or sends Jira keys.",
        security = [SecurityRequirement(name = "oauth2", scopes = ["board.jira"])]
    )
    fun jiraTicketScoreWriteBack(
        @RequestBody request: JiraTicketScoreWriteBackRequest
    ): ResponseEntity<ResponseData<Boolean>> {
        logger.info("Jira ticket score write-back requested: uuid={}, score={}", request.uuid, request.score)

        return try {
            ResponseEntityBuilder<Boolean>().apply {
                data = jiraTicketScoreWriteBackService.writeBack(request.uuid, request.score)
            }.build()
        } catch (e: Exception) {
            logger.error("Jira ticket score write-back failed: {}", e.message, e)
            ResponseEntityBuilder<Boolean>().apply {
                errorCode = 1
                statusCode = HttpStatus.BAD_GATEWAY
            }.build()
        }
    }

    data class JiraTicketScoreWriteBackRequest(
        val uuid: UUID,
        val score: Double
    )
}
