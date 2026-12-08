package com.example.data.repository

import com.example.data.model.AssistantActivity
import com.example.data.model.DeviceCategory
import com.example.data.model.SmartDevice
import com.example.data.model.SmartScene
import com.example.data.model.TuyaCloudConfig
import com.example.data.model.TuyaRegion
import com.example.data.tuya.TuyaCloudClient
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SmartHomeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val tuyaClient: TuyaCloudClient = TuyaCloudClient()
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeTuyaConfig(userId: String): Flow<TuyaCloudConfig?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/tuyaConfig/default"
        emitAll(
            db.collection("users").document(uid)
                .collection("tuyaConfig").document("default")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        TuyaCloudConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeDevices(userId: String): Flow<List<SmartDevice>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/devices"
        emitAll(
            db.collection("users").document(uid)
                .collection("devices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SmartDevice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeScenes(userId: String): Flow<List<SmartScene>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/scenes"
        emitAll(
            db.collection("users").document(uid)
                .collection("scenes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SmartScene::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeActivities(userId: String): Flow<List<AssistantActivity>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/activities"
        emitAll(
            db.collection("users").document(uid)
                .collection("activities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssistantActivity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureWorkspaceInitialized(userId: String): Result<Unit> {
        val path = "users/$userId/tuyaConfig/default"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }

            val configRef = db.collection("users").document(uid)
                .collection("tuyaConfig").document("default")
            val existingConfig = configRef.get().await()

            if (!existingConfig.exists()) {
                configRef.set(
                    mapOf(
                        "userId" to uid,
                        "regionName" to TuyaRegion.SINGAPORE.displayName,
                        "baseUrl" to TuyaRegion.SINGAPORE.baseUrl,
                        "accessId" to "",
                        "accessSecret" to "",
                        "tuyaUid" to "",
                        "connectionMode" to "quick_sandbox",
                        "homeName" to "My Smart Home",
                        "city" to "Jakarta, Indonesia",
                        "linked" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val scenesCol = db.collection("users").document(uid).collection("scenes")
            val existingScenes = scenesCol.limit(1).get().await()
            if (existingScenes.isEmpty) {
                val starterScenes = listOf(
                    StarterSceneSeed("scene_good_night", "Good night", "Turn off lights & prepare quiet climate", "10:30 PM", "night", false),
                    StarterSceneSeed("scene_good_morning", "Good morning", "Power on lights & refresh air", "07:00 AM", "morning", false)
                )
                for (seed in starterScenes) {
                    scenesCol.document(seed.id).set(
                        mapOf(
                            "userId" to uid,
                            "title" to seed.title,
                            "subtitle" to seed.subtitle,
                            "scheduleTime" to seed.scheduleTime,
                            "iconType" to seed.iconType,
                            "active" to seed.active,
                            "tuyaSceneId" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAndSyncTuyaConfig(
        region: TuyaRegion,
        accessId: String,
        accessSecret: String,
        tuyaUid: String,
        homeName: String,
        city: String,
        connectLiveTuya: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/tuyaConfig/default"
        return try {
            val activeUid = requireUserId()
            val cleanHome = homeName.trim().ifBlank { "My Smart Home" }.take(60)
            val cleanCity = city.trim().ifBlank { "Jakarta, Indonesia" }.take(80)
            val cleanId = accessId.trim().take(128)
            val cleanSecret = accessSecret.trim().take(256)
            val cleanTuyaUid = tuyaUid.trim().take(128)

            val config = TuyaCloudConfig(
                id = "default",
                userId = activeUid,
                regionName = region.displayName,
                baseUrl = region.baseUrl,
                accessId = cleanId,
                accessSecret = cleanSecret,
                tuyaUid = cleanTuyaUid,
                connectionMode = if (connectLiveTuya) "tuya_cloud" else "quick_sandbox",
                homeName = cleanHome,
                city = cleanCity,
                linked = connectLiveTuya
            )

            var statusText = "Home profile updated for $cleanHome ($cleanCity)"
            var resolvedTuyaUid = cleanTuyaUid

            if (connectLiveTuya) {
                val syncResult = tuyaClient.quickConnectAndSync(config, activeUid).getOrThrow()
                resolvedTuyaUid = syncResult.tokenResult.tuyaUid
                statusText = syncResult.statusMessage

                if (syncResult.devices.isNotEmpty()) {
                    val devicesCol = db.collection("users").document(activeUid).collection("devices")
                    for (device in syncResult.devices) {
                        val safeDocId = "tuya_" + device.tuyaDeviceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(90)
                        val existingDoc = devicesCol.document(safeDocId).get().await()
                        if (existingDoc.exists()) {
                            devicesCol.document(safeDocId).update(
                                mapOf(
                                    "name" to device.name,
                                    "powerOn" to device.powerOn,
                                    "online" to device.online,
                                    "brightness" to device.brightness,
                                    "targetTemp" to device.targetTemp,
                                    "powerWatts" to device.powerWatts,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        } else {
                            devicesCol.document(safeDocId).set(
                                mapOf(
                                    "userId" to activeUid,
                                    "name" to device.name,
                                    "category" to device.category,
                                    "room" to device.room,
                                    "deviceCountLabel" to device.deviceCountLabel,
                                    "tuyaDeviceId" to device.tuyaDeviceId,
                                    "powerOn" to device.powerOn,
                                    "favorite" to device.favorite,
                                    "brightness" to device.brightness,
                                    "targetTemp" to device.targetTemp,
                                    "powerWatts" to device.powerWatts,
                                    "online" to device.online,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }

            val configRef = db.collection("users").document(activeUid)
                .collection("tuyaConfig").document("default")
            val exists = configRef.get().await().exists()
            if (exists) {
                configRef.update(
                    mapOf(
                        "regionName" to region.displayName,
                        "baseUrl" to region.baseUrl,
                        "accessId" to cleanId,
                        "accessSecret" to cleanSecret,
                        "tuyaUid" to resolvedTuyaUid,
                        "connectionMode" to if (connectLiveTuya) "tuya_cloud" else "quick_sandbox",
                        "homeName" to cleanHome,
                        "city" to cleanCity,
                        "linked" to connectLiveTuya,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                configRef.set(
                    mapOf(
                        "userId" to activeUid,
                        "regionName" to region.displayName,
                        "baseUrl" to region.baseUrl,
                        "accessId" to cleanId,
                        "accessSecret" to cleanSecret,
                        "tuyaUid" to resolvedTuyaUid,
                        "connectionMode" to if (connectLiveTuya) "tuya_cloud" else "quick_sandbox",
                        "homeName" to cleanHome,
                        "city" to cleanCity,
                        "linked" to connectLiveTuya,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(statusText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun refreshTuyaLiveStates(
        config: TuyaCloudConfig,
        devices: List<SmartDevice>
    ): Result<Int> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/devices"
        return try {
            val activeUid = requireUserId()
            if (!config.linked || config.accessId.isBlank() || config.accessSecret.isBlank()) {
                return Result.success(0)
            }
            val syncResult = tuyaClient.quickConnectAndSync(config, activeUid).getOrThrow()
            val devicesCol = db.collection("users").document(activeUid).collection("devices")
            var updatedCount = 0

            for (live in syncResult.devices) {
                val safeDocId = "tuya_" + live.tuyaDeviceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(90)
                val existingDoc = devicesCol.document(safeDocId).get().await()
                if (existingDoc.exists()) {
                    devicesCol.document(safeDocId).update(
                        mapOf(
                            "name" to live.name,
                            "powerOn" to live.powerOn,
                            "online" to live.online,
                            "brightness" to live.brightness,
                            "targetTemp" to live.targetTemp,
                            "powerWatts" to live.powerWatts,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    devicesCol.document(safeDocId).set(
                        mapOf(
                            "userId" to activeUid,
                            "name" to live.name,
                            "category" to live.category,
                            "room" to live.room,
                            "deviceCountLabel" to live.deviceCountLabel,
                            "tuyaDeviceId" to live.tuyaDeviceId,
                            "powerOn" to live.powerOn,
                            "favorite" to live.favorite,
                            "brightness" to live.brightness,
                            "targetTemp" to live.targetTemp,
                            "powerWatts" to live.powerWatts,
                            "online" to live.online,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                updatedCount++
            }

            // Also refresh any manually linked device with a tuyaDeviceId not returned by user list
            val syncedIds = syncResult.devices.map { it.tuyaDeviceId }.toSet()
            for (localDev in devices) {
                if (localDev.tuyaDeviceId.isNotBlank() && localDev.tuyaDeviceId !in syncedIds) {
                    tuyaClient.fetchLiveDeviceStatus(config, localDev).onSuccess { refreshed ->
                        devicesCol.document(localDev.id).update(
                            mapOf(
                                "powerOn" to refreshed.powerOn,
                                "brightness" to refreshed.brightness,
                                "targetTemp" to refreshed.targetTemp,
                                "powerWatts" to refreshed.powerWatts,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        updatedCount++
                    }
                }
            }

            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDevice(
        device: SmartDevice,
        tuyaConfig: TuyaCloudConfig?,
        newPowerState: Boolean = !device.powerOn
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/devices/${device.id}"
        return try {
            val activeUid = requireUserId()
            require(device.id.isNotBlank()) { "Device ID missing" }

            if (tuyaConfig != null && tuyaConfig.linked && device.tuyaDeviceId.isNotBlank()) {
                tuyaClient.sendDevicePowerCommand(
                    config = tuyaConfig,
                    tuyaDeviceId = device.tuyaDeviceId,
                    category = device.category,
                    powerOn = newPowerState,
                    brightness = device.brightness.toInt()
                ).getOrThrow()
            }

            db.collection("users").document(activeUid)
                .collection("devices").document(device.id)
                .update(
                    mapOf(
                        "powerOn" to newPowerState,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDeviceControls(
        device: SmartDevice,
        tuyaConfig: TuyaCloudConfig?,
        powerOn: Boolean,
        brightness: Int,
        targetTemp: Int,
        favorite: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/devices/${device.id}"
        return try {
            val activeUid = requireUserId()
            require(device.id.isNotBlank()) { "Device ID missing" }
            val clampedBrightness = brightness.coerceIn(0, 100)
            val clampedTemp = targetTemp.coerceIn(16, 32)

            if (tuyaConfig != null && tuyaConfig.linked && device.tuyaDeviceId.isNotBlank()) {
                tuyaClient.sendDevicePowerCommand(
                    config = tuyaConfig,
                    tuyaDeviceId = device.tuyaDeviceId,
                    category = device.category,
                    powerOn = powerOn,
                    brightness = clampedBrightness,
                    targetTemp = clampedTemp
                ).getOrThrow()
            }

            db.collection("users").document(activeUid)
                .collection("devices").document(device.id)
                .update(
                    mapOf(
                        "powerOn" to powerOn,
                        "brightness" to clampedBrightness.toLong(),
                        "targetTemp" to clampedTemp.toLong(),
                        "favorite" to favorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addDevice(
        name: String,
        category: DeviceCategory,
        room: String,
        tuyaDeviceId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/devices"
        return try {
            val activeUid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotBlank()) { "Device name is required" }
            val cleanRoom = room.trim().ifBlank { "Living Room" }.take(40)
            val docRef = db.collection("users").document(activeUid).collection("devices").document()
            val estimatedWatts = when (category) {
                DeviceCategory.LAMP -> 14L
                DeviceCategory.VACUUM -> 42L
                DeviceCategory.CCTV -> 8L
                DeviceCategory.SPEAKER -> 12L
                DeviceCategory.LIGHT -> 18L
                DeviceCategory.AIR_PURIFIER -> 38L
                DeviceCategory.THERMOSTAT -> 120L
            }

            docRef.set(
                mapOf(
                    "userId" to activeUid,
                    "name" to cleanName,
                    "category" to category.key,
                    "room" to cleanRoom,
                    "deviceCountLabel" to "$cleanRoom | ${category.displayLabel}",
                    "tuyaDeviceId" to tuyaDeviceId.trim().take(128),
                    "powerOn" to true,
                    "favorite" to true,
                    "brightness" to 85L,
                    "targetTemp" to 24L,
                    "powerWatts" to estimatedWatts,
                    "online" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDevice(deviceId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/devices/$deviceId"
        return try {
            val activeUid = requireUserId()
            require(deviceId.isNotBlank()) { "Device ID missing" }
            db.collection("users").document(activeUid)
                .collection("devices").document(deviceId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun triggerScene(
        scene: SmartScene,
        devices: List<SmartDevice>,
        tuyaConfig: TuyaCloudConfig?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/scenes/${scene.id}"
        return try {
            val activeUid = requireUserId()
            require(scene.id.isNotBlank()) { "Scene ID missing" }
            val nextActive = !scene.active

            db.collection("users").document(activeUid)
                .collection("scenes").document(scene.id)
                .update(
                    mapOf(
                        "active" to nextActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            val targetPower = when {
                scene.iconType == "night" && nextActive -> false
                scene.iconType == "morning" && nextActive -> true
                else -> null
            }

            if (targetPower != null) {
                for (device in devices) {
                    if (device.category == DeviceCategory.LAMP.key || device.category == DeviceCategory.LIGHT.key) {
                        toggleDevice(device, tuyaConfig, targetPower)
                    }
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logAssistantActivity(
        prompt: String,
        response: String,
        source: String,
        executedAction: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/activities"
        return try {
            val activeUid = requireUserId()
            val cleanPrompt = prompt.trim().ifBlank { "Voice command" }.take(1000)
            val docRef = db.collection("users").document(activeUid).collection("activities").document()
            docRef.set(
                mapOf(
                    "userId" to activeUid,
                    "prompt" to cleanPrompt,
                    "response" to response.trim().take(4000),
                    "source" to source,
                    "executedAction" to executedAction.trim().take(200),
                    "dayTag" to "Today",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private data class StarterSceneSeed(
        val id: String,
        val title: String,
        val subtitle: String,
        val scheduleTime: String,
        val iconType: String,
        val active: Boolean
    )
}
