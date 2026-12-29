package dev.martinvergara.recetas.ai

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.core.ai.DoughAdvice
import dev.martinvergara.recetas.core.ai.HaikuAnswer
import dev.martinvergara.recetas.core.ai.HaikuClient
import dev.martinvergara.recetas.core.ai.HaikuException
import dev.martinvergara.recetas.core.ai.HaikuProblem
import dev.martinvergara.recetas.core.ai.HaikuRecipe
import dev.martinvergara.recetas.core.ai.HaikuRequests
import dev.martinvergara.recetas.core.ai.HaikuTask
import dev.martinvergara.recetas.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File
import java.security.KeyStore
import java.time.YearMonth
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Haiku, with the key of whoever uses the app. Off until there is one; every request starts with a tap.
 * The key is encrypted by the phone's keystore and kept out of every backup.
 */
object Assistant {
    private val on = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = on

    private val file get() = File(Graph.app.noBackupFilesDir, "assistant.key")
    private const val ALIAS = "assistant"

    fun init() {
        on.value = file.exists()
    }

    private fun secret(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build(),
            )
        }.generateKey()
    }

    /** Checks the key with a request that costs nothing, and only then keeps it. */
    suspend fun connect(key: String) = withContext(Dispatchers.IO) {
        HaikuClient(key).check()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, secret()) }
        file.writeBytes(cipher.iv + cipher.doFinal(key.toByteArray()))
        on.value = true
    }

    suspend fun check() = withContext(Dispatchers.IO) { client().check() }

    fun forget() {
        file.delete()
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) }
        on.value = false
    }

    private fun client(): HaikuClient {
        val key = runCatching {
            val bytes = file.readBytes()
            Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, bytes, 0, 12))
                String(doFinal(bytes, 12, bytes.size - 12))
            }
        }.getOrElse { throw HaikuException(HaikuProblem.BAD_KEY) }
        return HaikuClient(key)
    }

    suspend fun recipe(task: HaikuTask): HaikuAnswer<HaikuRecipe> = run(task) { it.recipe(task) }

    suspend fun dough(task: HaikuTask.Dough): HaikuAnswer<DoughAdvice> = run(task) { it.dough(task) }

    private suspend fun <T> run(task: HaikuTask, ask: (HaikuClient) -> HaikuAnswer<T>): HaikuAnswer<T> = withContext(Dispatchers.IO) {
        val s = Graph.settings.settings.first()
        if (spentThisMonth(s) + HaikuRequests.estimate(task) > s.aiCapCents * 10_000L) throw HaikuException(HaikuProblem.OVER_CAP)
        ask(client().apply { onSpent = { micros -> runBlocking { Graph.settings.update { it.copy(aiSpent = spentThisMonth(it) + micros, aiMonth = month()) } } } })
    }

    private fun month() = YearMonth.now().toString()

    fun spentThisMonth(s: AppSettings): Long = if (s.aiMonth == month()) s.aiSpent else 0
}
