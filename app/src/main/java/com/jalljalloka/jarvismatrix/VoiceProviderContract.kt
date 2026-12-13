package com.jalljalloka.jarvismatrix

/**
 * Implement these contracts with a Sorani-capable provider when one is selected.
 * Keep provider API keys on a secure backend; never hard-code secrets in the APK.
 */
interface SpeechProvider {
    suspend fun transcribe(audioBytes: ByteArray, languageTag: String): String
}

interface SpeechOutputProvider {
    suspend fun synthesize(text: String, languageTag: String): ByteArray
}
