package com.example.service_comunicate_http_pc

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var hostInput: EditText
    private lateinit var portInput: EditText
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        hostInput = findViewById(R.id.hostInput)
        portInput = findViewById(R.id.portInput)
        messageInput = findViewById(R.id.messageInput)
        sendButton = findViewById(R.id.sendButton)
        statusView = findViewById(R.id.statusView)

        sendButton.setOnClickListener { onSendClicked() }


        handleIntent(intent = intent)
    }

    private fun onSendClicked() {
        val message = messageInput.text.toString().trim()
        if (message.isBlank()) {
            statusView.text = getString(R.string.empty_message)
            return
        }
        sendMessage(message)
    }

    private fun sendMessage(message: String) {
        val host = hostInput.text.toString().trim().ifEmpty { "127.0.0.1" }
        val port = portInput.text.toString().trim().toIntOrNull() ?: 8080

        sendButton.isEnabled = false
        statusView.text = getString(R.string.status_sending)

        executor.execute {
            try {
                // Corpo JSON, com a mensagem escapada corretamente
                val bodyBytes = JSONObject()
                    .put("message", message)
                    .toString()
                    .toByteArray(Charsets.UTF_8)

                // Requisicao HTTP montada na mao, igual ao curl que ja funciona
                val requestHead = buildString {
                    append("GET / HTTP/1.1\r\n")
                    append("Host: ").append(host).append(":").append(port).append("\r\n")
                    append("Content-Type: application/json\r\n")
                    append("Content-Length: ").append(bodyBytes.size).append("\r\n")
                    append("Connection: close\r\n")
                    append("\r\n")
                }.toByteArray(Charsets.US_ASCII)

                val response = Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), 3000)
                    socket.soTimeout = 5000
                    socket.getOutputStream().apply {
                        write(requestHead)
                        write(bodyBytes)
                        flush()
                    }
                    socket.getInputStream().bufferedReader(Charsets.UTF_8).readText()
                }

                val statusLine = response.lineSequence().firstOrNull()?.trim().orEmpty()
                val statusCode = statusLine.split(" ").getOrNull(1)?.toIntOrNull()
                val responseBody = response.substringAfter("\r\n\r\n", "").trim()

                mainHandler.post {
                    if (statusCode != null && statusCode in 200..299) {
                        statusView.text = "OK ${statusCode}: $responseBody"
                        messageInput.text.clear()
                    } else {
                        statusView.text = getString(
                            R.string.status_error,
                            statusLine.ifEmpty { "sem resposta HTTP" }
                        )
                    }
                    sendButton.isEnabled = true
                }
            } catch (e: Exception) {
                val detail = "${e.javaClass.simpleName}: ${e.message ?: ""}".trim()
                mainHandler.post {
                    statusView.text = getString(R.string.status_error, detail)
                    sendButton.isEnabled = true
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == "com.example.service_comunicate_http_pc.ACTION_TESTE") {
            val mensagem = intent.getStringExtra("mensagem") ?: "Intent recebido!"
            AlertDialog.Builder(this)
                .setTitle("Intent via ADB")
                .setMessage(mensagem)
                .setPositiveButton("OK") { dialog, _ ->
                    sendMessage(mensagem)
                    dialog.dismiss()
                }
                .show()
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
