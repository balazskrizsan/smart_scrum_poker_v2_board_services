package com.kbalazsworks.board_services.test_aspects

import com.kbalazsworks.board_services.db.Public.Companion.PUBLIC
import org.jooq.DSLContext
import org.jooq.Record
import org.jooq.Table
import org.junit.jupiter.api.extension.AfterAllCallback
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeAllCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.lang.reflect.Method

/**
 * Executes the jOOQ based sql presets of the backend_native-style @SqlPreset annotation:
 * truncates every non-flyway table before the test (and after it by default), then runs
 * the listed insert presets against the real database.
 */
class SqlPresetExtension : BeforeAllCallback, BeforeEachCallback, AfterAllCallback, AfterEachCallback {

    override fun beforeAll(context: ExtensionContext) {
        handleSqlPreset(context, context.requiredTestClass)
    }

    override fun beforeEach(context: ExtensionContext) {
        handleSqlPreset(context, context.requiredTestMethod)
    }

    override fun afterAll(context: ExtensionContext) {
        handleSqlPresetAfter(context, context.requiredTestClass)
    }

    override fun afterEach(context: ExtensionContext) {
        handleSqlPresetAfter(context, context.requiredTestMethod)
    }

    private fun handleSqlPreset(context: ExtensionContext, annotatedClass: Class<*>) {
        annotatedClass.getAnnotation(SqlPreset::class.java)?.let { executePresets(context, it) }
    }

    private fun handleSqlPreset(context: ExtensionContext, annotatedMethod: Method) {
        annotatedMethod.getAnnotation(SqlPreset::class.java)?.let { executePresets(context, it) }
    }

    private fun handleSqlPresetAfter(context: ExtensionContext, annotatedClass: Class<*>) {
        annotatedClass.getAnnotation(SqlPreset::class.java)
            ?.takeIf { it.truncateAfter }
            ?.let { executeTruncate(context) }
    }

    private fun handleSqlPresetAfter(context: ExtensionContext, annotatedMethod: Method) {
        annotatedMethod.getAnnotation(SqlPreset::class.java)
            ?.takeIf { it.truncateAfter }
            ?.let { executeTruncate(context) }
    }

    private fun executePresets(context: ExtensionContext, annotation: SqlPreset) {
        val dslContext = getDslContext(context)

        if (annotation.truncate) {
            truncateDb(dslContext)
        }

        annotation.presets.forEach { presetClass ->
            presetClass.java.getDeclaredConstructor().newInstance().run(dslContext)
        }
    }

    private fun executeTruncate(context: ExtensionContext) {
        truncateDb(getDslContext(context))
    }

    @Suppress("UNCHECKED_CAST")
    private fun truncateDb(dslContext: DSLContext) {
        PUBLIC.tables
            .filter { !it.name.contains("flyway_schema_history") }
            .forEach { table ->
                dslContext.truncate(table as Table<Record>).restartIdentity().cascade().execute()
            }
    }

    private fun getDslContext(context: ExtensionContext): DSLContext =
        SpringExtension.getApplicationContext(context).getBean(DSLContext::class.java)
}
