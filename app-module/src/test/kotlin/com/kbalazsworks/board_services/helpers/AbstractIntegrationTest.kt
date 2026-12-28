package com.kbalazsworks.board_services.helpers

import org.jooq.DSLContext
import org.springframework.beans.factory.annotation.Autowired

abstract class AbstractIntegrationTest : AbstractTest() {
    @field:Autowired
    protected lateinit var dslContext: DSLContext
}
