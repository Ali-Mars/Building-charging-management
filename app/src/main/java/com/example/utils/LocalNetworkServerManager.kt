package com.example.utils

import android.content.Context
import android.net.wifi.WifiManager
import com.example.data.repository.BuildingRepository
import com.example.utils.BackupRestoreManager.BackupData
import com.example.utils.BackupRestoreManager.BackupOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.Locale

object LocalNetworkServerManager {

    private const val DEFAULT_PORT = 8080

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _serverIp = MutableStateFlow<String?>(null)
    val serverIp: StateFlow<String?> = _serverIp.asStateFlow()

    private val _activePort = MutableStateFlow(DEFAULT_PORT)
    val activePort: StateFlow<Int> = _activePort.asStateFlow()

    private val _serverOptions = MutableStateFlow(BackupOptions())
    val serverOptions: StateFlow<BackupOptions> = _serverOptions.asStateFlow()

    private val _lastTransferStatus = MutableStateFlow<String?>(null)
    val lastTransferStatus: StateFlow<String?> = _lastTransferStatus.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun updateServerOptions(options: BackupOptions) {
        _serverOptions.value = options
    }

    /**
     * Gets current local Wi-Fi / LAN IP address
     */
    fun getLocalIpAddress(context: Context): String? {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val ipInt = wifiManager?.connectionInfo?.ipAddress ?: 0
            if (ipInt != 0) {
                val ip = String.format(
                    Locale.US,
                    "%d.%d.%d.%d",
                    ipInt and 0xff,
                    ipInt shr 8 and 0xff,
                    ipInt shr 16 and 0xff,
                    ipInt shr 24 and 0xff
                )
                if (ip != "0.0.0.0") return ip
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val host = addr.hostAddress
                        if (host != null && !host.startsWith("127.")) {
                            return host
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * Starts the local HTTP Server on local Wi-Fi port 8080
     */
    fun startServer(context: Context, repository: BuildingRepository) {
        if (_isRunning.value) return

        val ip = getLocalIpAddress(context) ?: "127.0.0.1"
        _serverIp.value = ip

        serverJob = scope.launch {
            try {
                serverSocket = ServerSocket(DEFAULT_PORT)
                _activePort.value = DEFAULT_PORT
                _isRunning.value = true
                _lastTransferStatus.value = "سرور شبکه محلی فعال شد روی http://$ip:$DEFAULT_PORT"

                while (_isRunning.value) {
                    val clientSocket = serverSocket?.accept() ?: break
                    scope.launch {
                        handleClientRequest(clientSocket, repository)
                    }
                }
            } catch (e: Exception) {
                if (_isRunning.value) {
                    _lastTransferStatus.value = "خطا در اشتراک‌گذاری شبکه: ${e.message}"
                }
            } finally {
                _isRunning.value = false
            }
        }
    }

    /**
     * Stops the server
     */
    fun stopServer() {
        _isRunning.value = false
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        serverSocket = null
        serverJob?.cancel()
        serverJob = null
        _lastTransferStatus.value = "اشتراک‌گذاری شبکه محلی متوقف شد"
    }

    private suspend fun handleClientRequest(socket: Socket, repository: BuildingRepository) = withContext(Dispatchers.IO) {
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val out = socket.getOutputStream()

            val requestLine = reader.readLine() ?: return@withContext
            val tokens = requestLine.split(" ")
            val method = tokens.getOrNull(0) ?: "GET"
            val path = tokens.getOrNull(1) ?: "/"

            when {
                path.startsWith("/api/data") -> {
                    val data = repository.getAllDataForBackup()
                    val json = BackupRestoreManager.createBackupJson(data, _serverOptions.value)
                    val bytes = json.toByteArray(Charsets.UTF_8)

                    val header = "HTTP/1.1 200 OK\r\n" +
                            "Content-Type: application/json; charset=utf-8\r\n" +
                            "Access-Control-Allow-Origin: *\r\n" +
                            "Content-Length: ${bytes.size}\r\n\r\n"

                    out.write(header.toByteArray(Charsets.UTF_8))
                    out.write(bytes)
                    out.flush()
                    _lastTransferStatus.value = "ارسال موفق اطلاعات به دستگاه متصل در شبکه محلی"
                }

                path.startsWith("/api/sync") && method == "POST" -> {
                    // Receive incoming payload
                    var contentLength = 0
                    var line: String?
                    while (reader.readLine().also { line = it } != null && !line.isNullOrEmpty()) {
                        if (line!!.lowercase().startsWith("content-length:")) {
                            contentLength = line!!.substring(15).trim().toIntOrNull() ?: 0
                        }
                    }

                    val charArray = CharArray(contentLength)
                    var read = 0
                    while (read < contentLength) {
                        val count = reader.read(charArray, read, contentLength - read)
                        if (count == -1) break
                        read += count
                    }
                    val body = String(charArray)

                    val backupData = BackupRestoreManager.parseBackupJson(body)
                    repository.restoreSelectedData(backupData, _serverOptions.value, replaceMode = false)

                    val resp = "{\"status\":\"ok\",\"message\":\"اطلاعات با موفقیت دریافت شد\"}"
                    val bytes = resp.toByteArray(Charsets.UTF_8)
                    val header = "HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${bytes.size}\r\n\r\n"
                    out.write(header.toByteArray(Charsets.UTF_8))
                    out.write(bytes)
                    out.flush()
                    _lastTransferStatus.value = "دریافت و ادغام موفق اطلاعات از دستگاه شبکه"
                }

                else -> {
                    // Serve Web Dashboard Page for browser view/download
                    val data = repository.getAllDataForBackup()
                    val html = generateWebPageHtml(data, _serverIp.value ?: "127.0.0.1", _activePort.value)
                    val bytes = html.toByteArray(Charsets.UTF_8)

                    val header = "HTTP/1.1 200 OK\r\n" +
                            "Content-Type: text/html; charset=utf-8\r\n" +
                            "Content-Length: ${bytes.size}\r\n\r\n"

                    out.write(header.toByteArray(Charsets.UTF_8))
                    out.write(bytes)
                    out.flush()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                socket.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun generateWebPageHtml(data: BackupData, ip: String, port: Int): String {
        val s = data.settings
        val unitsCount = data.units.size
        val paidCount = data.units.count { it.isPaid }
        val expensesCount = data.expenses.size
        val totalExpenses = data.expenses.sumOf { it.amount }

        return """
            <!DOCTYPE html>
            <html lang="fa" dir="rtl">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>${s.buildingName} - اشتراک‌گذاری شبکه محلی</title>
                <style>
                    body { font-family: Tahoma, Vazir, sans-serif; background-color: #0f172a; color: #f8fafc; margin: 0; padding: 20px; text-align: right; }
                    .card { background-color: #1e293b; border-radius: 16px; padding: 20px; margin-bottom: 20px; box-shadow: 0 4px 12px rgba(0,0,0,0.3); border: 1px solid #334155; }
                    h1 { color: #38bdf8; font-size: 22px; margin-top: 0; }
                    .badge { background-color: #0369a1; color: white; padding: 4px 12px; border-radius: 20px; font-size: 14px; display: inline-block; }
                    .btn { background: linear-gradient(135deg, #0284c7, #2563eb); color: white; padding: 12px 24px; text-decoration: none; border-radius: 12px; display: inline-block; font-weight: bold; margin-top: 10px; }
                    .btn:hover { background: #0369a1; }
                    table { width: 100%; border-collapse: collapse; margin-top: 15px; }
                    th, td { border: 1px solid #334155; padding: 10px; text-align: center; }
                    th { background-color: #0f172a; color: #94a3b8; }
                    .status-paid { color: #4ade80; font-weight: bold; }
                    .status-unpaid { color: #f87171; font-weight: bold; }
                </style>
            </head>
            <body>
                <div class="card">
                    <h1>🏢 ${s.buildingName}</h1>
                    <p>مدیریت: <strong>${s.managerName}</strong> | دوره جاری: <span class="badge">${s.billingPeriod}</span></p>
                    <p>اتصال شبکه محلی Wi-Fi: <code>http://$ip:$port</code></p>
                    <a href="/api/data" class="btn">📥 دریافت فایل JSON اطلاعات انتخاب‌شده</a>
                </div>

                <div class="card">
                    <h3>📊 خلاصه وضعیت ساختمان</h3>
                    <p>• تعداد کل واحدها: <strong>$unitsCount واحد</strong></p>
                    <p>• واحدهای تسویه‌شده: <strong style="color: #4ade80;">$paidCount واحد</strong></p>
                    <p>• تعداد هزینه‌های دوره: <strong>$expensesCount مورد</strong></p>
                    <p>• مجموع هزینه‌ها: <strong>${String.format("%,d", totalExpenses)} تومان</strong></p>
                </div>

                <div class="card">
                    <h3>🏢 وضعیت واحدها</h3>
                    <table>
                        <thead>
                            <tr>
                                <th>شماره واحد</th>
                                <th>نام ساکن</th>
                                <th>تعداد نفرات</th>
                                <th>متراژ (مترمربع)</th>
                                <th>وضعیت پرداخت</th>
                            </tr>
                        </thead>
                        <tbody>
                            ${data.units.joinToString("") { u ->
                                """
                                <tr>
                                    <td>واحد ${u.unitNumber}</td>
                                    <td>${u.residentName.ifEmpty { "نامشخص" }}</td>
                                    <td>${u.residentCount} نفر</td>
                                    <td>${u.areaM2} مترمربع</td>
                                    <td>${if (u.isPaid) "<span class='status-paid'>تسویه شده</span>" else "<span class='status-unpaid'>بدهکار</span>"}</td>
                                </tr>
                                """
                            }}
                        </tbody>
                    </table>
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    /**
     * Connects to host phone on local Wi-Fi and fetches data
     */
    suspend fun fetchFromHost(hostIp: String, port: Int = DEFAULT_PORT): Result<BackupData> = withContext(Dispatchers.IO) {
        try {
            val url = URL("http://$hostIp:$port/api/data")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 5000
            conn.readTimeout = 10000

            val responseCode = conn.responseCode
            if (responseCode == 200) {
                val jsonString = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val backupData = BackupRestoreManager.parseBackupJson(jsonString)
                Result.success(backupData)
            } else {
                Result.failure(Exception("پاسخ سرور شبکه ناموفق بود: کد $responseCode"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("امکان اتصال به دستگاه $hostIp وجود ندارد: ${e.localizedMessage}"))
        }
    }

    /**
     * Sends current data directly to host receiver phone
     */
    suspend fun sendToHost(
        hostIp: String,
        data: BackupData,
        options: BackupOptions,
        port: Int = DEFAULT_PORT
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val json = BackupRestoreManager.createBackupJson(data, options)
            val url = URL("http://$hostIp:$port/api/sync")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.connectTimeout = 5000
            conn.readTimeout = 10000

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(json)
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode == 200) {
                Result.success("اطلاعات با موفقیت ارسال و در دستگاه مقصد ذخیره شد.")
            } else {
                Result.failure(Exception("پاسخ خطا از دستگاه مقصد دریافت شد: کد $responseCode"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("خطا در ارسال به دستگاه مقصد: ${e.localizedMessage}"))
        }
    }
}
