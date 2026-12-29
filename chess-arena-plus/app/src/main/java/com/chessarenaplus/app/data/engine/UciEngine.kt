package com.chessarenaplus.app.data.engine

import com.chessarenaplus.app.domain.engine.EngineException
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.Writer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/** Motorun bir aramada önerdiği hamle; [score] sırası gelen taraf için yüzde piyon cinsindendir. */
data class Candidate(val uci: String, val score: Int)

/** [candidates] iyiden kötüye sıralıdır ve yalnızca istenen sayıda varyant içerir. */
data class SearchResult(val bestMove: String, val candidates: List<Candidate>)

/** Ayrı süreç olarak çalışan bir UCI motoruyla konuşur. Aynı anda tek arama yapar. */
class UciEngine(private val executable: File, private val startupOptions: Map<String, String>) {

    private class Connection(val process: Process) {
        val input: BufferedReader = process.inputStream.bufferedReader()
        val output: Writer = process.outputStream.writer()

        fun send(command: String) {
            output.write(command + "\n")
            output.flush()
        }

        /** Süreç kapanırsa IOException fırlatır. */
        fun readLine(): String = input.readLine() ?: throw IOException("Motor kapandı")

        fun awaitLine(expected: String) {
            while (true) if (readLine() == expected) return
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    @Volatile
    private var connection: Connection? = null

    /**
     * [moves] başlangıç konumundan itibaren oynanan UCI hamleleridir. İptal veya zaman aşımında süreç
     * kapatılır; bloklayan okuma ancak böyle biter ve sonraki arama eski yanıtla karışmaz.
     */
    suspend fun search(
        moves: List<String>,
        options: Map<String, String>,
        limit: String,
        timeoutMillis: Long,
    ): SearchResult = mutex.withLock {
        val search = scope.async {
            val engine = connection?.takeIf { it.process.isAlive } ?: start()
            options.forEach { (name, value) -> engine.send("setoption name $name value $value") }
            engine.send("isready")
            engine.awaitLine("readyok")
            engine.send("position startpos" + if (moves.isEmpty()) "" else moves.joinToString(" ", " moves "))
            engine.send("go $limit")
            readResult(engine)
        }
        var finished = false
        try {
            withTimeout(timeoutMillis) { search.await() }.also { finished = true }
        } catch (e: TimeoutCancellationException) {
            throw EngineException("Motor zamanında yanıt vermedi", e)
        } catch (e: IOException) {
            throw EngineException("Motorla iletişim kurulamadı", e)
        } finally {
            if (!finished) {
                // Süreç tam o sırada başlıyor olabilir; arama gerçekten bitene kadar kapatılır.
                withContext(NonCancellable) {
                    search.cancel()
                    do close() while (withTimeoutOrNull(CLOSE_RETRY_MILLIS) { search.join() } == null)
                }
            }
        }
    }

    /** Motor boştaysa kapatır. Süren arama varsa dokunmaz; iptal edilen arama kendini kapatır. */
    fun release() {
        if (!mutex.tryLock()) return
        try {
            close()
        } finally {
            mutex.unlock()
        }
    }

    private fun close() {
        connection?.process?.destroy()
        connection = null
    }

    private fun start(): Connection {
        val process = ProcessBuilder(executable.path).redirectErrorStream(true).start()
        return Connection(process).also { engine ->
            connection = engine
            engine.send("uci")
            engine.awaitLine("uciok")
            startupOptions.forEach { (name, value) -> engine.send("setoption name $name value $value") }
        }
    }

    private fun readResult(engine: Connection): SearchResult {
        val candidates = sortedMapOf<Int, Candidate>()
        while (true) {
            val line = engine.readLine()
            if (line.startsWith("bestmove ")) {
                return SearchResult(line.split(' ')[1], candidates.values.toList())
            }
            UciInfo.parse(line)?.let { candidates[it.rank] = it.candidate }
        }
    }

    private companion object {
        const val CLOSE_RETRY_MILLIS = 50L
    }
}

/** "info ... multipv 2 score cp 31 ... pv e2e4 ..." satırının gereken bölümü. */
internal data class UciInfo(val rank: Int, val candidate: Candidate) {
    companion object {
        private const val MATE_SCORE = 10_000

        fun parse(line: String): UciInfo? {
            val words = line.split(' ')
            if (words.first() != "info") return null
            val scoreIndex = words.indexOf("score")
            val pvIndex = words.indexOf("pv")
            if (scoreIndex < 0 || pvIndex < 0) return null

            val value = words.getOrNull(scoreIndex + 2)?.toIntOrNull() ?: return null
            val score = when (words[scoreIndex + 1]) {
                "cp" -> value
                "mate" -> if (value > 0) MATE_SCORE - value else -MATE_SCORE - value
                else -> return null
            }
            val move = words.getOrNull(pvIndex + 1) ?: return null
            val rank = words.getOrNull(words.indexOf("multipv") + 1)?.toIntOrNull() ?: 1
            return UciInfo(rank, Candidate(move, score))
        }
    }
}
