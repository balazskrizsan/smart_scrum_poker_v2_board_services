# SSP.v2 / Board Services

The **only** service allowed to access, store or log Jira data (company data policy).
Every other service may load data from here for one-time display only - no caching, no persistence.

## Modules

- `app-module` - the Spring Boot (Kotlin) application: OIDC-secured REST API.
- `db-module` - placeholder for the future database layer (flyway + JOOQ), no content yet.

## Security

- OIDC opaque tokens, introspected against the identity service
  (`OIDC_INTROSPECTION_URI`, client `smart_scrum_poker_board`).
- `POST /api/v1/jira/ticket-names` requires the `board.jira` scope.
  Currently it only logs `cloudId` / `boardId` / `sprintId`; the real Jira calls come later.

## Swagger / OpenAPI

- JSON: `/v3/api-docs`
- YAML: `/v3/api-docs.yaml`
- UI: `/swagger-ui.html`
- These endpoints are public; all other endpoints require a token.

# IDEA Run envs
Pass manager - SSP:  ENV Vars / IDEA Local run
