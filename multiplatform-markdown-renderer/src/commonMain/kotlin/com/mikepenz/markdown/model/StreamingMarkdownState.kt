package com.mikepenz.markdown.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import com.mikepenz.markdown.utils.lookupLinkDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.MarkdownFlavourDescriptor
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.EmptyStreamingMarkdownFile
import org.intellij.markdown.parser.StreamingMarkdownFile

@Composable
fun rememberStreamingMarkdownState(
    lookupLinks: Boolean = true,
    flavour: MarkdownFlavourDescriptor = remember { GFMFlavourDescriptor() },
    referenceLinkHandler: ReferenceLinkHandler = remember { ReferenceLinkHandlerImpl() },
): StreamingMarkdownState = remember(lookupLinks, flavour, referenceLinkHandler) {
    StreamingMarkdownStateImpl(
        lookupLinks = lookupLinks,
        flavour = flavour,
        referenceLinkHandler = referenceLinkHandler,
    )
}

/**
 * Collects append-only markdown chunks from this [Flow] into a remembered [StreamingMarkdownState].
 */
@Composable
fun Flow<String>.collectAsStreamingMarkdownState(
    lookupLinks: Boolean = true,
    flavour: MarkdownFlavourDescriptor = remember { GFMFlavourDescriptor() },
    referenceLinkHandler: ReferenceLinkHandler = remember { ReferenceLinkHandlerImpl() },
): StreamingMarkdownState {
    val markdownState = rememberStreamingMarkdownState(
        lookupLinks = lookupLinks,
        flavour = flavour,
        referenceLinkHandler = referenceLinkHandler,
    )

    LaunchedEffect(this, markdownState) {
        collect { chunk ->
            markdownState.append(chunk)
        }
    }

    return markdownState
}

/**
 * Like [collectAsStreamingMarkdownState], but [mergePendingChunks] can be turned on for flows that emit chunks faster
 * than they are parsed.
 *
 * Every append parses the whole unfinished block again, so the total cost of streaming one long list, table or code block
 * grows with the square of its length. With [mergePendingChunks], the chunks that arrive while one is being parsed are
 * joined and appended together, which parses the block less often. Blocks then also show up in larger steps.
 */
@Composable
fun Flow<String>.collectAsStreamingMarkdownState(
    lookupLinks: Boolean = true,
    flavour: MarkdownFlavourDescriptor = remember { GFMFlavourDescriptor() },
    referenceLinkHandler: ReferenceLinkHandler = remember { ReferenceLinkHandlerImpl() },
    mergePendingChunks: Boolean,
): StreamingMarkdownState {
    val markdownState = rememberStreamingMarkdownState(
        lookupLinks = lookupLinks,
        flavour = flavour,
        referenceLinkHandler = referenceLinkHandler,
    )

    LaunchedEffect(this, markdownState, mergePendingChunks) {
        if (mergePendingChunks) {
            appendMergingTo(markdownState)
        } else {
            collect { chunk -> markdownState.append(chunk) }
        }
    }

    return markdownState
}

/** Appends every chunk to [state], joining those that arrived while the previous append was running. */
internal suspend fun Flow<String>.appendMergingTo(state: StreamingMarkdownState) = coroutineScope {
    val chunks = buffer(Channel.UNLIMITED).produceIn(this)
    for (chunk in chunks) {
        val merged = StringBuilder(chunk)
        while (true) merged.append(chunks.tryReceive().getOrNull() ?: break)
        state.append(merged.toString())
    }
}

@Stable
interface StreamingMarkdownState {
    /**
     * The accumulated markdown content.
     */
    val content: CharSequence

    /** The current state of the markdown parsing */
    val snapshot: StateFlow<Snapshot>

    /** The links found in the markdown content */
    val links: StateFlow<Map<String, String?>>

    /** The [ReferenceLinkHandler] to store links in. */
    val referenceLinkHandler: ReferenceLinkHandler

    /**
     * The only way to update this [StreamingMarkdownState].
     *
     * This method is append-only. Callers should append chunks in source order.
     */
    suspend fun append(chunk: String): Snapshot

    @Immutable
    data class Snapshot(
        val stableAst: List<ASTNode>,
        val unstableAstTail: List<ASTNode>,
    )
}

@Stable
internal class StreamingMarkdownStateImpl(
    private val lookupLinks: Boolean,
    private val flavour: MarkdownFlavourDescriptor,
    override val referenceLinkHandler: ReferenceLinkHandler,
) : StreamingMarkdownState {
    internal constructor(input: Input) : this(
        lookupLinks = input.lookupLinks,
        flavour = input.flavour,
        referenceLinkHandler = input.referenceLinkHandler,
    )

    override val content: StringBuilder = StringBuilder()
    private val snapshotStateFlow: MutableStateFlow<StreamingMarkdownState.Snapshot> = MutableStateFlow(
        StreamingMarkdownState.Snapshot(emptyList(), emptyList()),
    )
    private val linkStateFlow: MutableStateFlow<Map<String, String?>> = MutableStateFlow(emptyMap())
    private val stableLinks = mutableMapOf<String, String?>()
    private var processedStableChildren = 0
    private val appendMutex = Mutex()
    private val streamingFile: StreamingMarkdownFile = EmptyStreamingMarkdownFile(flavour)

    // FIXME: use explicit backing fields with Kotlin 2.4
    override val snapshot: StateFlow<StreamingMarkdownState.Snapshot>
        get() = snapshotStateFlow.asStateFlow()
    // FIXME: use explicit backing fields with Kotlin 2.4
    override val links: StateFlow<Map<String, String?>>
        get() = linkStateFlow.asStateFlow()

    override suspend fun append(chunk: String): StreamingMarkdownState.Snapshot = appendMutex.withLock {
        // Not cancellable, so that the content, the parsed file and the published snapshot can't get out of step.
        withContext(NonCancellable) {
            content.append(chunk)

            // Every append parses the whole unstable tail again, which is slow for e.g. a long list, table or code
            // block. Keep that off the calling thread, which is the main thread when collecting in a composition.
            val links = withContext(Dispatchers.Default) {
                streamingFile.append(chunk)
                if (lookupLinks) lookupLinks(streamingFile.stableChildren, streamingFile.unstableTail) else null
            }

            if (links != null) {
                links.forEach { (key, value) -> referenceLinkHandler.store(key, value) }
                linkStateFlow.value = links
            }
            val nextSnapshot = StreamingMarkdownState.Snapshot(
                stableAst = streamingFile.stableChildren.toList(),
                unstableAstTail = streamingFile.unstableTail.toList(),
            )
            snapshotStateFlow.value = nextSnapshot
            snapshotStateFlow.value
        }
    }

    private fun lookupLinks(
        stableChildren: List<ASTNode>,
        unstableTail: List<ASTNode>,
    ): Map<String, String?> {
        while (processedStableChildren < stableChildren.size) {
            lookupLinkDefinition(stableLinks, stableChildren[processedStableChildren], content, recursive = true)
            processedStableChildren += 1
        }
        return stableLinks.toMutableMap().also { links ->
            unstableTail.forEach { node ->
                lookupLinkDefinition(links, node, content, recursive = true)
            }
        }
    }
}
