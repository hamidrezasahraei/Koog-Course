package com.devhelper.rag

import ai.koog.embeddings.base.Embedder
import ai.koog.rag.base.files.JVMDocumentProvider
import ai.koog.rag.base.storage.search.SimilaritySearchRequest
import ai.koog.rag.vector.storage.InMemoryTextDocumentEmbeddingStorage
import java.io.File
import java.nio.file.Path

/**
 * Section 6 — RAG backed by Koog's vector storage (the `rag-vector` beta module).
 *
 * Instead of hand-rolling cosine similarity, we use Koog's `InMemoryTextDocumentEmbeddingStorage`:
 * documents are file paths, the storage reads + embeds their text on `add`, and `search` runs a
 * similarity query and returns ranked results. Swap to `JVMFileDocumentEmbeddingStorage` to make
 * the index persist on disk.
 */
class InMemoryRag(embedder: Embedder) {

    // Documents are JVM file paths; JVMDocumentProvider reads their text for embedding.
    private val storage =
        InMemoryTextDocumentEmbeddingStorage<Path, Path>(embedder, JVMDocumentProvider)

    /** Read every *.md file in [dir] and index it. */
    suspend fun indexMarkdownFolder(dir: File) {
        dir.listFiles { f -> f.extension == "md" }?.sortedBy { it.name }?.forEach { file ->
            storage.add(listOf(file.toPath()))
        }
    }

    /** Return the [topK] most relevant chunks for [query], best first. */
    suspend fun search(query: String, topK: Int = 2): List<String> {
        val results = storage.search(SimilaritySearchRequest(queryText = query, limit = topK))
        return results.map { result ->
            val path = result.document
            "(${path.fileName}) ${path.toFile().readText().trim()}"
        }
    }
}
