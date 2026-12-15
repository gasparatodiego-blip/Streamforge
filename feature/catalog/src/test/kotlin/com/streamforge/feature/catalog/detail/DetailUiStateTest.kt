package com.streamforge.feature.catalog.detail

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailUiStateTest {

    @Test
    fun `film usa la chiave 0,0`() {
        val state = DetailUiState(links = setOf(Pair(0, 0)))
        assertTrue(state.hasLink(null, null))
        assertFalse(state.hasLink(1, 1))
    }

    @Test
    fun `episodi distinti non collidono e non si scambiano stagione ed episodio`() {
        val state = DetailUiState(links = setOf(Pair(1, 2), Pair(2, 1)))
        assertTrue(state.hasLink(1, 2))
        assertTrue(state.hasLink(2, 1))
        assertFalse(state.hasLink(1, 1))
        assertFalse(state.hasLink(2, 2))
        assertFalse(state.hasLink(null, null))
    }

    @Test
    fun `nessun link`() {
        val state = DetailUiState()
        assertFalse(state.hasLink(null, null))
        assertFalse(state.hasLink(1, 1))
    }
}
