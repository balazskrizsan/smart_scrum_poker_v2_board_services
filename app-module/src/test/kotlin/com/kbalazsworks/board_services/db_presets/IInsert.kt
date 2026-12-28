package com.kbalazsworks.board_services.db_presets

import org.jooq.DSLContext

interface IInsert {
    fun runParent()

    fun run(dslContext: DSLContext)
}
