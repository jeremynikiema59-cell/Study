package com.example

import com.example.data.local.CardType
import com.example.data.local.Converters
import com.example.data.local.MasteryStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    private val converters = Converters()

    @Test
    fun `card type converters roundtrip all 7 types`() {
        CardType.entries.forEach { type ->
            val encoded = converters.fromCardType(type)
            val decoded = converters.toCardType(encoded)
            assertEquals(type, decoded)
        }
        assertEquals(CardType.SUMMARY, converters.toCardType("UNKNOWN_TYPE"))
    }

    @Test
    fun `mastery status converters roundtrip all states`() {
        MasteryStatus.entries.forEach { status ->
            val encoded = converters.fromMasteryStatus(status)
            val decoded = converters.toMasteryStatus(encoded)
            assertEquals(status, decoded)
        }
        assertEquals(MasteryStatus.NEW, converters.toMasteryStatus("INVALID"))
    }
}
