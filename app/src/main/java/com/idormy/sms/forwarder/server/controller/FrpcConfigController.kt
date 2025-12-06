package com.idormy.sms.forwarder.server.controller

import com.idormy.sms.forwarder.utils.Log
import com.idormy.sms.forwarder.App
import com.idormy.sms.forwarder.server.model.BaseRequest
import com.idormy.sms.forwarder.server.model.BaseResponse
import com.idormy.sms.forwarder.utils.FrpcConfigManager
import com.yanzhenjie.andserver.annotation.*
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.schedulers.Schedulers

@Suppress("PrivatePropertyName")
@RestController
@RequestMapping(path = ["/frpcconfig"])
class FrpcConfigController {

    private val TAG: String = FrpcConfigController::class.java.simpleName

    /**
     * 查询FRPC配置状态
     */
    @CrossOrigin(methods = [RequestMethod.POST])
    @PostMapping("/status")
    fun getStatus(@RequestBody bean: BaseRequest<*>): BaseResponse<Map<String, Any>> {
        Log.d(TAG, "查询FRPC配置状态")
        
        return try {
            val configInfo = FrpcConfigManager.getConfigInfo()
            BaseResponse.success(configInfo)
        } catch (e: Exception) {
            Log.e(TAG, "查询FRPC配置状态失败: ${e.message}")
            BaseResponse.error("查询失败: ${e.message}")
        }
    }

    /**
     * 启动FRPC配置
     */
    @CrossOrigin(methods = [RequestMethod.POST])
    @PostMapping("/start")
    fun startFrpcConfig(@RequestBody bean: BaseRequest<*>): BaseResponse<String> {
        Log.d(TAG, "启动FRPC配置")
        
        return try {
            if (!App.FrpclibInited) {
                return BaseResponse.error("FRPC库未初始化")
            }
            
            var result = ""
            var error = ""
            
            FrpcConfigManager.startFromConfig()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe({ 
                    result = it
                    Log.i(TAG, "FRPC配置启动成功: $it")
                }, { e ->
                    error = "启动失败"
                    Log.e(TAG, "FRPC配置启动失败: $error", e)
                })
                
            if (error.isNotEmpty()) {
                BaseResponse.error(error)
            } else {
                BaseResponse.success("FRPC配置启动成功")
            }
        } catch (e: Exception) {
            Log.e(TAG, "启动FRPC配置异常: ${e.message}")
            BaseResponse.error("启动异常: ${e.message}")
        }
    }

    /**
     * 停止FRPC配置
     */
    @CrossOrigin(methods = [RequestMethod.POST])
    @PostMapping("/stop")
    fun stopFrpcConfig(@RequestBody bean: BaseRequest<*>): BaseResponse<String> {
        Log.d(TAG, "停止FRPC配置")
        
        return try {
            if (!App.FrpclibInited) {
                return BaseResponse.error("FRPC库未初始化")
            }
            
            var result = ""
            var error = ""
            
            FrpcConfigManager.stopFromConfig()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe({ 
                    result = it
                    Log.i(TAG, "FRPC配置停止成功: $it")
                }, { e ->
                    error = "停止失败"
                    Log.e(TAG, "FRPC配置停止失败: $error", e)
                })
                
            if (error.isNotEmpty()) {
                BaseResponse.error(error)
            } else {
                BaseResponse.success("FRPC配置停止成功")
            }
        } catch (e: Exception) {
            Log.e(TAG, "停止FRPC配置异常: ${e.message}")
            BaseResponse.error("停止异常: ${e.message}")
        }
    }

    /**
     * 重启FRPC配置
     */
    @CrossOrigin(methods = [RequestMethod.POST])
    @PostMapping("/restart")
    fun restartFrpcConfig(@RequestBody bean: BaseRequest<*>): BaseResponse<String> {
        Log.d(TAG, "重启FRPC配置")
        
        return try {
            if (!App.FrpclibInited) {
                return BaseResponse.error("FRPC库未初始化")
            }
            
            var result = ""
            var error = ""
            
            FrpcConfigManager.restartFromConfig()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe({ 
                    result = it
                    Log.i(TAG, "FRPC配置重启成功: $it")
                }, { e ->
                    error = "重启失败"
                    Log.e(TAG, "FRPC配置重启失败: $error", e)
                })
                
            if (error.isNotEmpty()) {
                BaseResponse.error(error)
            } else {
                BaseResponse.success("FRPC配置重启成功")
            }
        } catch (e: Exception) {
            Log.e(TAG, "重启FRPC配置异常: ${e.message}")
            BaseResponse.error("重启异常: ${e.message}")
        }
    }

    /**
     * 检查配置文件是否存在
     */
    @CrossOrigin(methods = [RequestMethod.POST])
    @PostMapping("/exists")
    fun checkConfigExists(@RequestBody bean: BaseRequest<*>): BaseResponse<Boolean> {
        Log.d(TAG, "检查FRPC配置文件是否存在")
        
        return try {
            val exists = FrpcConfigManager.configExists()
            BaseResponse.success(exists)
        } catch (e: Exception) {
            Log.e(TAG, "检查FRPC配置文件失败: ${e.message}")
            BaseResponse.error("检查失败: ${e.message}")
        }
    }

    /**
     * 删除配置文件
     */
    @CrossOrigin(methods = [RequestMethod.POST])
    @PostMapping("/delete")
    fun deleteConfig(@RequestBody bean: BaseRequest<*>): BaseResponse<String> {
        Log.d(TAG, "删除FRPC配置文件")
        
        return try {
            val success = FrpcConfigManager.deleteConfig()
            if (success) {
                BaseResponse.success("配置文件删除成功")
            } else {
                BaseResponse.error("配置文件删除失败")
            }
        } catch (e: Exception) {
            Log.e(TAG, "删除FRPC配置文件异常: ${e.message}")
            BaseResponse.error("删除异常: ${e.message}")
        }
    }

}