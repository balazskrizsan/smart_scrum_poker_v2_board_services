package com.kbalazsworks.board_services.test_aspects

import com.kbalazsworks.board_services.db_presets.IInsert
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.reflect.KClass

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@ExtendWith(SqlPresetExtension::class)
annotation class SqlPreset(
    val presets: Array<KClass<out IInsert>> = [],
    val truncate: Boolean = true,
    val truncateAfter: Boolean = true
)
