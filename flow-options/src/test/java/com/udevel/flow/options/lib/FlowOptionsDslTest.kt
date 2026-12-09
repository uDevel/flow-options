package com.udevel.flow.options.lib

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FlowOptionsDslTest {

    @Test
    fun duplicateItemKeyAcrossSectionsReportsBothSections() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            buildFlowOptionSections {
                section(key = "appearance") { item(key = "theme") {} }
                section(key = "accessibility") { item(key = "theme") {} }
            }
        }

        assertEquals(
            "Duplicate FlowOptions item key 'theme' in sections 'appearance' and 'accessibility'.",
            error.message,
        )
    }

    @Test
    fun duplicateSectionKeyReportsTheKey() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            buildFlowOptionSections {
                section(key = "appearance") {}
                section(key = "appearance") {}
            }
        }

        assertEquals("Duplicate FlowOptions section key 'appearance'.", error.message)
    }

    @Test
    fun sectionAndItemKeysCanMatchAndBeReusedByAnotherContainer() {
        val content: FlowOptionsScope.() -> Unit = {
            section(key = "appearance") { item(key = "appearance") {} }
        }

        repeat(2) {
            val section = buildFlowOptionSections(content).single()
            assertEquals("appearance", section.key)
            assertEquals(section.key, section.items.single().key)
        }
    }
}
