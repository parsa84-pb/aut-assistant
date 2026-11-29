package ir.aut.foodnotifier.desktop

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.StandardOpenOption
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * Ensures only a single Desktop instance of AUT Assistant runs per user session.
 * Secondary launches signal the active instance via loopback socket to surface its window, then exit cleanly.
 */
class SingleInstanceManager private constructor(
    private val lockChannel: FileChannel,
    private val fileLock: FileLock,
    private val serverSocket: ServerSocket,
    private val portFile: File
) {
    private val activationCallback = AtomicReference<(() -> Unit)?>(null)
    private val pendingActivation = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    init {
        Runtime.getRuntime().addShutdownHook(Thread { close() })
        thread(isDaemon = true, name = "aut-assistant-single-instance") {
            while (!closed.get() && !serverSocket.isClosed) {
                runCatching {
                    serverSocket.accept().use { client ->
                        client.soTimeout = 1000
                        val line = BufferedReader(InputStreamReader(client.getInputStream())).readLine()
                        if (line == SHOW_COMMAND) {
                            val callback = activationCallback.get()
                            if (callback != null) {
                                callback()
                            } else {
                                pendingActivation.set(true)
                            }
                        }
                    }
                }
            }
        }
    }

    fun setActivationCallback(callback: () -> Unit) {
        activationCallback.set(callback)
        if (pendingActivation.getAndSet(false)) {
            callback()
        }
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return
        runCatching { portFile.delete() }
        runCatching { serverSocket.close() }
        runCatching {
            if (fileLock.isValid) fileLock.release()
        }
        runCatching { lockChannel.close() }
    }

    companion object {
        private const val SHOW_COMMAND = "SHOW"

        fun acquireOrSignalExisting(): SingleInstanceManager? {
            val baseDir = File(System.getProperty("user.home"), ".aut-assistant").apply { mkdirs() }
            val lockFile = File(baseDir, "instance.lock")
            val portFile = File(baseDir, "instance.port")

            val channel = runCatching {
                FileChannel.open(
                    lockFile.toPath(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE
                )
            }.getOrNull() ?: return null

            val lock = runCatching { channel.tryLock() }.getOrNull()
            if (lock != null) {
                val server = ServerSocket(0, 8, InetAddress.getLoopbackAddress())
                portFile.writeText(server.localPort.toString())
                return SingleInstanceManager(channel, lock, server, portFile)
            }

            runCatching { channel.close() }
            signalExistingInstance(portFile)
            return null
        }

        private fun signalExistingInstance(portFile: File) {
            repeat(8) { attempt ->
                val port = runCatching { portFile.readText().trim().toIntOrNull() }.getOrNull()
                if (port != null && port in 1..65535) {
                    val sent = runCatching {
                        Socket(InetAddress.getLoopbackAddress(), port).use { socket ->
                            socket.soTimeout = 1000
                            socket.getOutputStream().write("$SHOW_COMMAND\n".toByteArray(Charsets.UTF_8))
                            socket.getOutputStream().flush()
                        }
                        true
                    }.getOrDefault(false)
                    if (sent) return
                }
                if (attempt < 7) {
                    runCatching { Thread.sleep(60) }
                }
            }
        }
    }
}
