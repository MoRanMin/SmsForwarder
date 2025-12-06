package com.idormy.sms.forwarder.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonSyntaxException
import com.idormy.sms.forwarder.App
import com.idormy.sms.forwarder.entity.FrpcConfig
import com.idormy.sms.forwarder.database.entity.Frpc
import frpclib.Frpclib
import io.reactivex.Observable
import io.reactivex.ObservableOnSubscribe
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.schedulers.Schedulers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

/**
 * FRPC配置文件管理工具
 * 负责读取、写入和管理FRPC配置文件
 */
object FrpcConfigManager {
    
    private const val CONFIG_DIR = "config"
    private const val CONFIG_FILE = "frpc.json"
    private const val CONFIG_BACKUP_DIR = "config/backup"
    
    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .setDateFormat("yyyy-MM-dd HH:mm:ss")
        .create()
    
    private val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    
    /**
     * 获取配置文件路径
     */
    private fun getConfigFile(): File {
        val configDir = File(App.context.filesDir, CONFIG_DIR)
        if (!configDir.exists()) {
            configDir.mkdirs()
        }
        return File(configDir, CONFIG_FILE)
    }
    
    /**
     * 获取备份目录
     */
    private fun getBackupDir(): File {
        val backupDir = File(App.context.filesDir, CONFIG_BACKUP_DIR)
        if (!backupDir.exists()) {
            backupDir.mkdirs()
        }
        return backupDir
    }
    
    /**
     * 读取FRPC配置文件
     */
    fun loadConfig(): FrpcConfig? {
        return try {
            val configFile = getConfigFile()
            if (!configFile.exists()) {
                Log.i(TAG, "FRPC配置文件不存在: ${configFile.absolutePath}")
                return null
            }
            
            val reader = FileReader(configFile)
            val config = gson.fromJson(reader, FrpcConfig::class.java)
            reader.close()
            
            if (config == null) {
                Log.e(TAG, "FRPC配置文件解析失败")
                return null
            }
            
            if (!config.isValid()) {
                Log.e(TAG, "FRPC配置文件验证失败")
                return null
            }
            
            Log.i(TAG, "成功读取FRPC配置文件")
            config
            
        } catch (e: JsonSyntaxException) {
            Log.e(TAG, "FRPC配置文件JSON格式错误: ${e.message}")
            null
        } catch (e: IOException) {
            Log.e(TAG, "读取FRPC配置文件失败: ${e.message}")
            null
        } catch (e: Exception) {
            Log.e(TAG, "读取FRPC配置文件时发生未知错误: ${e.message}")
            null
        }
    }
    
    /**
     * 保存FRPC配置文件
     */
    fun saveConfig(config: FrpcConfig): Boolean {
        return try {
            val configFile = getConfigFile()
            
            // 如果文件已存在，先备份
            if (configFile.exists()) {
                backupConfig()
            }
            
            val writer = FileWriter(configFile)
            gson.toJson(config, writer)
            writer.close()
            
            Log.i(TAG, "成功保存FRPC配置文件")
            true
            
        } catch (e: IOException) {
            Log.e(TAG, "保存FRPC配置文件失败: ${e.message}")
            false
        } catch (e: Exception) {
            Log.e(TAG, "保存FRPC配置文件时发生未知错误: ${e.message}")
            false
        }
    }
    
    /**
     * 备份当前配置文件
     */
    private fun backupConfig(): Boolean {
        return try {
            val configFile = getConfigFile()
            val backupDir = getBackupDir()
            val timestamp = dateFormat.format(Date())
            val backupFile = File(backupDir, "frpc_backup_$timestamp.json")
            
            configFile.copyTo(backupFile, overwrite = true)
            Log.i(TAG, "成功备份FRPC配置文件到: ${backupFile.absolutePath}")
            true
            
        } catch (e: Exception) {
            Log.e(TAG, "备份FRPC配置文件失败: ${e.message}")
            false
        }
    }
    
    /**
     * 删除配置文件
     */
    fun deleteConfig(): Boolean {
        return try {
            val configFile = getConfigFile()
            if (configFile.exists()) {
                backupConfig()
                configFile.delete()
                Log.i(TAG, "成功删除FRPC配置文件")
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "删除FRPC配置文件失败: ${e.message}")
            false
        }
    }
    
    /**
     * 检查配置文件是否存在
     */
    fun configExists(): Boolean {
        return getConfigFile().exists()
    }
    
    /**
     * 获取配置文件信息
     */
    fun getConfigInfo(): Map<String, Any> {
        val configFile = getConfigFile()
        val info = mutableMapOf<String, Any>()
        
        info["exists"] = configFile.exists()
        info["path"] = configFile.absolutePath
        
        if (configFile.exists()) {
            info["size"] = configFile.length()
            info["lastModified"] = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(Date(configFile.lastModified()))
        }
        
        return info
    }
    
    /**
     * 从配置文件启动FRPC服务
     */
    fun startFromConfig(): Observable<String> {
        return Observable.create { emitter ->
            try {
                val config = loadConfig()
                if (config == null) {
                    emitter.onError(Exception("FRPC配置文件不存在或无效"))
                    return@create
                }
                
                if (!config.enable) {
                    emitter.onNext("FRPC配置已禁用")
                    emitter.onComplete()
                    return@create
                }
                
                if (!App.FrpclibInited) {
                    emitter.onError(Exception("FRPC库未初始化"))
                    return@create
                }
                
                // 生成唯一UID
                val uid = "config_${System.currentTimeMillis()}"
                
                // 转换为TOML格式
                val tomlConfig = config.toTomlConfig()
                Log.d(TAG, "生成的TOML配置:\n$tomlConfig")
                
                // 创建Frpc实体（不保存到数据库，仅用于启动）
                val frpcEntity = Frpc(
                    uid = uid,
                    name = config.name,
                    config = tomlConfig,
                    autorun = 1
                )
                
                // 启动FRPC服务
                val error = Frpclib.runContent(uid, tomlConfig)
                
                if (error.isNotEmpty()) {
                    emitter.onError(Exception("启动FRPC失败: $error"))
                } else {
                    // 保存配置到数据库以便管理
                    GlobalScope.launch(Dispatchers.IO) {
                        try {
                            // 检查是否已存在相同配置的记录
                            val existingFrpc = Core.frpc.get(uid)
                            if (existingFrpc == null) {
                                Core.frpc.insert(frpcEntity)
                                Log.i(TAG, "已将配置文件FRPC保存到数据库: $uid")
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "保存配置文件FRPC到数据库失败: ${e.message}")
                        }
                    }
                    
                    emitter.onNext("FRPC服务启动成功: $uid")
                    emitter.onComplete()
                }
                
            } catch (e: Exception) {
                emitter.onError(e)
            }
        }.subscribeOn(Schedulers.io())
          .observeOn(AndroidSchedulers.mainThread())
    }
    
    /**
     * 停止配置文件启动的FRPC服务
     */
    fun stopFromConfig(): Observable<String> {
        return Observable.create { emitter ->
            try {
                if (!App.FrpclibInited) {
                    emitter.onError(Exception("FRPC库未初始化"))
                    return@create
                }
                
                // 查找所有配置文件启动的FRPC实例
                val frpcList = Core.frpc.getAllNonCache().filter { it.uid.startsWith("config_") }
                
                if (frpcList.isEmpty()) {
                    emitter.onNext("没有找到配置文件启动的FRPC服务")
                    emitter.onComplete()
                    return@create
                }
                
                var stoppedCount = 0
                frpcList.forEach { frpc ->
                    if (Frpclib.isRunning(frpc.uid)) {
                        Frpclib.close(frpc.uid)
                        stoppedCount++
                        Log.i(TAG, "已停止FRPC服务: ${frpc.uid}")
                    }
                }
                
                emitter.onNext("已停止 $stoppedCount 个FRPC服务")
                emitter.onComplete()
                
            } catch (e: Exception) {
                emitter.onError(e)
            }
        }.subscribeOn(Schedulers.io())
          .observeOn(AndroidSchedulers.mainThread())
    }
    
    /**
     * 重启FRPC服务（重新加载配置并启动）
     */
    fun restartFromConfig(): Observable<String> {
        return Observable.create { emitter ->
            try {
                // 先停止现有服务
                stopFromConfig().subscribe({ stopResult ->
                    Log.d(TAG, "停止FRPC服务结果: $stopResult")
                    
                    // 等待一小段时间确保完全停止
                    Thread.sleep(1000)
                    
                    // 重新启动服务
                    startFromConfig().subscribe({ startResult ->
                        emitter.onNext(startResult)
                        emitter.onComplete()
                    }, { error ->
                        emitter.onError(error)
                    })
                    
                }, { error ->
                    emitter.onError(error)
                })
                
            } catch (e: Exception) {
                emitter.onError(e)
            }
        }.subscribeOn(Schedulers.io())
          .observeOn(AndroidSchedulers.mainThread())
    }
    
    private const val TAG = "FrpcConfigManager"
}