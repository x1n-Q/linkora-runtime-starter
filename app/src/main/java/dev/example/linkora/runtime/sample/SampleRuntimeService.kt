package dev.example.linkora.runtime.sample

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread
import top.linkora.module.contract.ILinkoraRuntime
import top.linkora.module.contract.LinkoraPreviewContract
import top.linkora.module.contract.LinkoraWire

class SampleRuntimeService : Service() {
    private val sessions = ConcurrentHashMap<String, RuntimeSession>()

    private val binder = object : ILinkoraRuntime.Stub() {
        override fun protocolVersion(): Int = LinkoraPreviewContract.PROTOCOL_VERSION

        override fun descriptor(): String {
            LinkoraHostVerifier.enforce(this@SampleRuntimeService)
            return LinkoraWire.encode(descriptorFields)
        }

        override fun execute(request: String): String {
            LinkoraHostVerifier.enforce(this@SampleRuntimeService)
            val fields = LinkoraWire.decode(request)
            require(fields["requiredCapability"] == CAPABILITY) { "Unsupported capability." }
            val project = persistentProject()
            val server = ServerSocket(0, 16, loopback)
            val id = UUID.randomUUID().toString()
            val session = RuntimeSession(server)
            sessions[id] = session
            session.worker = thread(name = "sample-runtime-$id", isDaemon = true) {
                while (!server.isClosed) {
                    runCatching { server.accept() }.onSuccess { serve(it, project.readText()) }
                }
            }
            return LinkoraWire.encode(
                linkedMapOf(
                    "sessionId" to id,
                    "url" to "http://${loopback.hostAddress}:${server.localPort}/",
                    "runtimeUid" to Process.myUid().toString(),
                    "projectStorage" to "runtime-private",
                    "projectBytes" to project.length().toString(),
                ),
            )
        }

        override fun status(sessionId: String): String {
            LinkoraHostVerifier.enforce(this@SampleRuntimeService)
            val session = sessions[sessionId] ?: error("Unknown session.")
            return LinkoraWire.encode(mapOf("sessionId" to sessionId, "running" to (!session.server.isClosed).toString()))
        }

        override fun stop(sessionId: String): String {
            LinkoraHostVerifier.enforce(this@SampleRuntimeService)
            val stopped = sessions.remove(sessionId)?.also { it.server.close() } != null
            return LinkoraWire.encode(mapOf("sessionId" to sessionId, "stopped" to stopped.toString()))
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        sessions.values.forEach { runCatching { it.server.close() } }
        sessions.clear()
        super.onDestroy()
    }

    private fun persistentProject(): File {
        val directory = File(filesDir, "projects/sample-owned-project").apply {
            check(mkdirs() || isDirectory) { "Could not create project storage." }
        }
        return File(directory, "content.txt").also {
            if (!it.exists()) it.writeText("Hello from an isolated Linkora runtime.\n")
        }
    }

    private fun serve(socket: Socket, body: String) {
        socket.use { client ->
            client.getInputStream().bufferedReader().readLine()
            val bytes = body.toByteArray(StandardCharsets.UTF_8)
            client.getOutputStream().buffered().use { output ->
                output.write(
                    ("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\n" +
                        "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n")
                        .toByteArray(StandardCharsets.US_ASCII),
                )
                output.write(bytes)
            }
        }
    }

    private data class RuntimeSession(val server: ServerSocket, var worker: Thread? = null)

    private companion object {
        const val CAPABILITY = "sample.http.execute"
        val loopback: InetAddress = InetAddress.getByName("127.0.0.1")
        val descriptorFields = linkedMapOf(
            "id" to "community.sample.http-runtime",
            "name" to "Sample HTTP Runtime",
            "version" to "0.1.0",
            "protocol.min" to "2",
            "protocol.max" to "2",
            "provides" to CAPABILITY,
            "requires" to "",
        )
    }
}
