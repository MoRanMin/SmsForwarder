package com.idormy.sms.forwarder.entity

import com.google.gson.annotations.SerializedName

/**
 * FRPC配置文件数据类
 * 支持JSON格式的配置文件，用于自动启动FRPC服务
 */
data class FrpcConfig(
    @SerializedName("server_addr")
    val serverAddr: String = "",
    
    @SerializedName("server_port")
    val serverPort: Int = 7000,
    
    @SerializedName("token")
    val token: String = "",
    
    @SerializedName("tls_enable")
    val tlsEnable: Boolean = false,
    
    @SerializedName("pool_count")
    val poolCount: Int = 1,
    
    @SerializedName("dial_server_timeout")
    val dialServerTimeout: Int = 60,
    
    @SerializedName("login_fail_exit")
    val loginFailExit: Boolean = false,
    
    @SerializedName("user")
    val user: String = "",
    
    @SerializedName("protocol")
    val protocol: String = "tcp",
    
    @SerializedName("local_ip")
    val localIp: String = "127.0.0.1",
    
    @SerializedName("local_port")
    val localPort: Int = 5000,
    
    @SerializedName("remote_port")
    val remotePort: Int = 0,
    
    @SerializedName("custom_domains")
    val customDomains: List<String> = emptyList(),
    
    @SerializedName("subdomain")
    val subdomain: String = "",
    
    @SerializedName("http_user")
    val httpUser: String = "",
    
    @SerializedName("http_password")
    val httpPassword: String = "",
    
    @SerializedName("host_header_rewrite")
    val hostHeaderRewrite: String = "",
    
    @SerializedName("request_headers")
    val requestHeaders: Map<String, String> = emptyMap(),
    
    @SerializedName("name")
    val name: String = "SmsForwarder-Config",
    
    @SerializedName("enable")
    val enable: Boolean = true
) {
    
    /**
     * 转换为TOML格式的配置字符串
     * 兼容现有的FRPC库格式
     */
    fun toTomlConfig(): String {
        val tomlBuilder = StringBuilder()
        
        // 基本服务器配置
        tomlBuilder.appendLine("serverAddr = \"$serverAddr\"")
        tomlBuilder.appendLine("serverPort = $serverPort")
        tomlBuilder.appendLine("transport.dialServerTimeout = $dialServerTimeout")
        tomlBuilder.appendLine("loginFailExit = $loginFailExit")
        
        // 认证配置
        if (token.isNotEmpty()) {
            tomlBuilder.appendLine("auth.method = \"token\"")
            tomlBuilder.appendLine("auth.token = \"$token\"")
        }
        
        if (user.isNotEmpty()) {
            tomlBuilder.appendLine("user = \"$user\"")
        }
        
        // TLS配置
        if (tlsEnable) {
            tomlBuilder.appendLine("transport.tls.enable = true")
        }
        
        // 代理配置
        tomlBuilder.appendLine()
        tomlBuilder.appendLine("[[proxies]]")
        tomlBuilder.appendLine("name = \"$name\"")
        tomlBuilder.appendLine("type = \"$protocol\"")
        tomlBuilder.appendLine("localIP = \"$localIp\"")
        tomlBuilder.appendLine("localPort = $localPort")
        
        // 根据协议类型添加特定配置
        when (protocol.lowercase()) {
            "tcp", "udp" -> {
                if (remotePort > 0) {
                    tomlBuilder.appendLine("remotePort = $remotePort")
                }
            }
            "http", "https" -> {
                if (customDomains.isNotEmpty()) {
                    tomlBuilder.appendLine("customDomains = ${customDomains.joinToString(", ") { "\"$it\"" }}")
                }
                if (subdomain.isNotEmpty()) {
                    tomlBuilder.appendLine("subdomain = \"$subdomain\"")
                }
                if (httpUser.isNotEmpty()) {
                    tomlBuilder.appendLine("httpUser = \"$httpUser\"")
                }
                if (httpPassword.isNotEmpty()) {
                    tomlBuilder.appendLine("httpPassword = \"$httpPassword\"")
                }
                if (hostHeaderRewrite.isNotEmpty()) {
                    tomlBuilder.appendLine("hostHeaderRewrite = \"$hostHeaderRewrite\"")
                }
                if (requestHeaders.isNotEmpty()) {
                    tomlBuilder.appendLine("requestHeaders = {")
                    requestHeaders.forEach { (key, value) ->
                        tomlBuilder.appendLine("  \"$key\" = \"$value\"")
                    }
                    tomlBuilder.appendLine("}")
                }
            }
        }
        
        return tomlBuilder.toString()
    }
    
    /**
     * 验证配置是否有效
     */
    fun isValid(): Boolean {
        return serverAddr.isNotEmpty() && 
               serverPort > 0 && 
               localPort > 0 &&
               (protocol.lowercase() in listOf("tcp", "udp", "http", "https")) &&
               ((protocol.lowercase() in listOf("tcp", "udp") && remotePort > 0) ||
                (protocol.lowercase() in listOf("http", "https") && 
                 (customDomains.isNotEmpty() || subdomain.isNotEmpty())))
    }
}