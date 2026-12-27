package com.mikepenz.markdown.model

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AppendMergingTest {
    private val state = StreamingMarkdownStateImpl(
        lookupLinks = true,
        flavour = org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor(),
        referenceLinkHandler = ReferenceLinkHandlerImpl(),
    )

    @Test
    fun chunksArrivingDuringAnAppendAreAppendedTogether() = runTest {
        val appended = mutableListOf<String>()
        val firstStarted = CompletableDeferred<Unit>()
        val restEmitted = CompletableDeferred<Unit>()
        val slow = object : StreamingMarkdownState by state {
            override suspend fun append(chunk: String): StreamingMarkdownState.Snapshot {
                appended += chunk
                firstStarted.complete(Unit)
                restEmitted.await()
                return state.append(chunk)
            }
        }

        flow {
            emit("- one\n")
            firstStarted.await()
            emit("- two\n")
            emit("- three\n")
            restEmitted.complete(Unit)
        }.appendMergingTo(slow)

        assertEquals(listOf("- one\n", "- two\n- three\n"), appended)
        assertEquals("- one\n- two\n- three\n", state.content.toString())
    }
}
