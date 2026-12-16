package com.example.engines.upstream

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.MessageDigest

@Serializable
data class ProvenanceFileEntry(
    val repository: String,
    val commitSha: String,
    val originalPath: String,
    val assetPath: String,
    val sha256: String,
    val bytes: Int
)

@Serializable
data class BaselineVerificationInfo(
    val generativeAddressBranch: String,
    val commandsVerified: List<String>
)

@Serializable
data class ProvenanceManifest(
    val baselineVerification: BaselineVerificationInfo,
    val files: List<ProvenanceFileEntry>
)

data class ProvenanceVerificationResult(
    val entry: ProvenanceFileEntry,
    val actualSha256: String,
    val verified: Boolean
)

object ProvenanceRegistry {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadManifest(context: Context): ProvenanceManifest {
        val raw = context.assets.open("upstream/PROVENANCE_MANIFEST.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(raw)
    }

    fun verifyAllPreservedFiles(context: Context): List<ProvenanceVerificationResult> {
        val manifest = loadManifest(context)
        return manifest.files.map { entry ->
            val bytes = context.assets.open(entry.assetPath).use { it.readBytes() }
            val actual = sha256Hex(bytes)
            ProvenanceVerificationResult(
                entry = entry,
                actualSha256 = actual,
                verified = actual.equals(entry.sha256, ignoreCase = true)
            )
        }
    }

    fun readPreservedSource(context: Context, assetPath: String): String {
        return context.assets.open(assetPath).bufferedReader().use { it.readText() }
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
