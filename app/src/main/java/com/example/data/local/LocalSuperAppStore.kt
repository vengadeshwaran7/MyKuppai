package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AppRole(val id: String) {
    CITIZEN("CITIZEN"),
    WORKER("WORKER"),
    ADMIN("ADMIN");

    companion object {
        fun fromId(raw: String?): AppRole? = entries.firstOrNull { it.id == raw }
    }
}

enum class RouteProgressStatus(val id: String) {
    NOT_STARTED("NOT_STARTED"),
    IN_PROGRESS("IN_PROGRESS"),
    COMPLETED("COMPLETED");

    companion object {
        fun fromId(raw: String?): RouteProgressStatus =
            entries.firstOrNull { it.id == raw } ?: NOT_STARTED
    }
}

enum class WorkerTaskStatus(val id: String) {
    PENDING("PENDING"),
    IN_PROGRESS("IN_PROGRESS"),
    CLEARED("CLEARED");

    companion object {
        fun fromId(raw: String?): WorkerTaskStatus =
            entries.firstOrNull { it.id == raw } ?: PENDING
    }
}

enum class BinFieldStatus(val id: String) {
    EMPTIED("EMPTIED"),
    OVERFLOWING("OVERFLOWING"),
    DAMAGED("DAMAGED");

    companion object {
        fun fromId(raw: String?): BinFieldStatus =
            entries.firstOrNull { it.id == raw } ?: EMPTIED
    }
}

data class LocalWorkerProfile(
    val id: String,
    val workerCode: String,
    val pin: String,
    val name: String,
    val ward: String,
    val zoneId: String,
    val vehicle: String,
    val phone: String,
    val scheduledTime: String,
    val onDuty: Boolean = true,
    val routeStatus: String = RouteProgressStatus.NOT_STARTED.id,
    val pickupsCompletedToday: Int = 0,
    val praiseCount: Int = 0,
    val routeStops: List<String> = emptyList()
)

data class WorkerTaskItem(
    val id: String,
    val title: String,
    val location: String,
    val ward: String,
    val description: String,
    val severity: String = "HIGH",
    val sourceType: String = "DUMPING_REPORT", // DUMPING_REPORT, OVERFLOW_BIN, SCRAP_PICKUP
    val assignedWorkerId: String = "",
    val status: String = WorkerTaskStatus.PENDING.id,
    val latitude: Double = 13.0827,
    val longitude: Double = 80.2707,
    val afterPhotoUri: String = "",
    val voiceNoteText: String = "",
    val praisedByCitizen: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class DustbinFieldItem(
    val id: String,
    val label: String,
    val area: String,
    val ward: String,
    val latitude: Double,
    val longitude: Double,
    val status: String = BinFieldStatus.EMPTIED.id,
    val updatedByWorker: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class WalkieVoiceUpdate(
    val id: String,
    val workerId: String,
    val workerName: String,
    val ward: String,
    val message: String,
    val durationSec: Int,
    val timestampMillis: Long
)

data class SuperAppSnapshot(
    val selectedRole: AppRole? = null,
    val activeWorkerId: String = "",
    val workers: List<LocalWorkerProfile> = emptyList(),
    val tasks: List<WorkerTaskItem> = emptyList(),
    val bins: List<DustbinFieldItem> = emptyList(),
    val walkieUpdates: List<WalkieVoiceUpdate> = emptyList(),
    val bookmarkedSchemeIds: Set<String> = emptySet(),
    val bookmarkedScandIds: Set<String> = emptySet(),
    val bookmarkedWikiIds: Set<String> = emptySet()
)

/**
 * Local-first reactive store powering Namma Kuppai without mandatory Google Sign-In.
 * Persists roles, sanitation workers, route progress, dumping report assignments,
 * dustbin field statuses, walkie-talkie updates, citizen praise stars, and bookmarks.
 */
object LocalSuperAppStore {
    private const val PREFS_NAME = "nammakuppai_super_app_v1"
    private const val KEY_ROLE = "selected_role"
    private const val KEY_ACTIVE_WORKER = "active_worker_id"
    private const val KEY_WORKERS = "workers_json"
    private const val KEY_TASKS = "tasks_json"
    private const val KEY_BINS = "bins_json"
    private const val KEY_WALKIE = "walkie_json"
    private const val KEY_BOOKMARK_SCHEMES = "bookmark_schemes"
    private const val KEY_BOOKMARK_SCAND = "bookmark_scand"
    private const val KEY_BOOKMARK_WIKI = "bookmark_wiki"
    private const val KEY_DATE_RESET = "last_route_date"

    private var initialized = false
    private val _state = MutableStateFlow(SuperAppSnapshot())
    val state: StateFlow<SuperAppSnapshot> = _state.asStateFlow()

    fun ensureLoaded(context: Context): SuperAppSnapshot {
        if (initialized) return _state.value
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val lastDate = prefs.getString(KEY_DATE_RESET, "")

        val workersRaw = prefs.getString(KEY_WORKERS, null)
        var workers = if (workersRaw.isNullOrBlank()) seedWorkers() else parseWorkers(workersRaw)
        if (lastDate != today) {
            workers = workers.map {
                it.copy(routeStatus = RouteProgressStatus.NOT_STARTED.id, pickupsCompletedToday = 0)
            }
            prefs.edit()
                .putString(KEY_DATE_RESET, today)
                .putString(KEY_WORKERS, encodeWorkers(workers))
                .apply()
        }

        val tasksRaw = prefs.getString(KEY_TASKS, null)
        val tasks = if (tasksRaw.isNullOrBlank()) seedTasks() else parseTasks(tasksRaw)

        val binsRaw = prefs.getString(KEY_BINS, null)
        val bins = if (binsRaw.isNullOrBlank()) seedBins() else parseBins(binsRaw)

        val walkieRaw = prefs.getString(KEY_WALKIE, null)
        val walkie = if (walkieRaw.isNullOrBlank()) emptyList() else parseWalkie(walkieRaw)

        val role = AppRole.fromId(prefs.getString(KEY_ROLE, null))
        val activeWorkerId = prefs.getString(KEY_ACTIVE_WORKER, null)
            ?.takeIf { id -> workers.any { it.id == id } }
            ?: workers.firstOrNull()?.id.orEmpty()

        if (workersRaw.isNullOrBlank() || tasksRaw.isNullOrBlank() || binsRaw.isNullOrBlank()) {
            prefs.edit()
                .putString(KEY_WORKERS, encodeWorkers(workers))
                .putString(KEY_TASKS, encodeTasks(tasks))
                .putString(KEY_BINS, encodeBins(bins))
                .putString(KEY_DATE_RESET, today)
                .apply()
        }

        val snap = SuperAppSnapshot(
            selectedRole = role,
            activeWorkerId = activeWorkerId,
            workers = workers,
            tasks = tasks,
            bins = bins,
            walkieUpdates = walkie,
            bookmarkedSchemeIds = prefs.getStringSet(KEY_BOOKMARK_SCHEMES, emptySet())?.toSet().orEmpty(),
            bookmarkedScandIds = prefs.getStringSet(KEY_BOOKMARK_SCAND, emptySet())?.toSet().orEmpty(),
            bookmarkedWikiIds = prefs.getStringSet(KEY_BOOKMARK_WIKI, emptySet())?.toSet().orEmpty()
        )
        _state.value = snap
        initialized = true
        return snap
    }

    fun setRole(context: Context, role: AppRole?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (role == null) remove(KEY_ROLE) else putString(KEY_ROLE, role.id)
        }.apply()
        _state.value = _state.value.copy(selectedRole = role)
    }

    fun authenticateWorker(context: Context, code: String, pin: String): LocalWorkerProfile? {
        val snap = ensureLoaded(context)
        val normCode = code.trim().uppercase(Locale.US)
        val normPin = pin.trim()
        val match = snap.workers.firstOrNull {
            it.workerCode.uppercase(Locale.US) == normCode && it.pin == normPin
        } ?: return null
        setActiveWorker(context, match.id)
        setRole(context, AppRole.WORKER)
        return match
    }

    fun setActiveWorker(context: Context, workerId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ACTIVE_WORKER, workerId).apply()
        _state.value = _state.value.copy(activeWorkerId = workerId)
    }

    fun saveWorker(context: Context, profile: LocalWorkerProfile) {
        ensureLoaded(context)
        val current = _state.value.workers.toMutableList()
        val idx = current.indexOfFirst { it.id == profile.id }
        val saved = if (profile.id.isBlank()) {
            profile.copy(id = "wk_${UUID.randomUUID().toString().take(8)}")
        } else profile
        if (idx >= 0) current[idx] = saved else current.add(0, saved)
        persistWorkers(context, current)
    }

    fun deleteWorker(context: Context, workerId: String) {
        ensureLoaded(context)
        val updated = _state.value.workers.filterNot { it.id == workerId }
        persistWorkers(context, updated)
    }

    fun toggleWorkerDuty(context: Context, workerId: String, onDuty: Boolean) {
        ensureLoaded(context)
        val updated = _state.value.workers.map {
            if (it.id == workerId) it.copy(onDuty = onDuty) else it
        }
        persistWorkers(context, updated)
    }

    fun advanceWorkerRoute(context: Context, workerId: String, newStatus: RouteProgressStatus) {
        ensureLoaded(context)
        val updated = _state.value.workers.map { w ->
            if (w.id != workerId) w
            else {
                val bonusPickups = if (newStatus == RouteProgressStatus.COMPLETED && w.routeStatus != RouteProgressStatus.COMPLETED.id) {
                    maxOf(w.pickupsCompletedToday, w.routeStops.size.coerceAtLeast(1))
                } else w.pickupsCompletedToday
                w.copy(
                    routeStatus = newStatus.id,
                    pickupsCompletedToday = bonusPickups,
                    onDuty = if (newStatus == RouteProgressStatus.IN_PROGRESS) true else w.onDuty
                )
            }
        }
        persistWorkers(context, updated)
    }

    fun praiseWorker(context: Context, workerId: String, taskId: String? = null) {
        ensureLoaded(context)
        val workers = _state.value.workers.map { w ->
            if (w.id == workerId) w.copy(praiseCount = w.praiseCount + 1) else w
        }
        persistWorkers(context, workers)
        if (!taskId.isNullOrBlank()) {
            val tasks = _state.value.tasks.map { t ->
                if (t.id == taskId) t.copy(praisedByCitizen = true) else t
            }
            persistTasks(context, tasks)
        }
    }

    fun assignTaskToWorker(context: Context, taskId: String, workerId: String) {
        ensureLoaded(context)
        val updated = _state.value.tasks.map { t ->
            if (t.id == taskId) {
                t.copy(
                    assignedWorkerId = workerId,
                    status = if (t.status == WorkerTaskStatus.CLEARED.id) t.status else WorkerTaskStatus.IN_PROGRESS.id,
                    updatedAtMillis = System.currentTimeMillis()
                )
            } else t
        }
        persistTasks(context, updated)
    }

    fun markTaskCleared(context: Context, taskId: String, afterPhotoUri: String, clearedByWorkerId: String?) {
        ensureLoaded(context)
        val now = System.currentTimeMillis()
        val updatedTasks = _state.value.tasks.map { t ->
            if (t.id == taskId) {
                t.copy(
                    status = WorkerTaskStatus.CLEARED.id,
                    afterPhotoUri = afterPhotoUri.ifBlank { t.afterPhotoUri },
                    updatedAtMillis = now
                )
            } else t
        }
        persistTasks(context, updatedTasks)
        if (!clearedByWorkerId.isNullOrBlank()) {
            val updatedWorkers = _state.value.workers.map { w ->
                if (w.id == clearedByWorkerId) w.copy(pickupsCompletedToday = w.pickupsCompletedToday + 1) else w
            }
            persistWorkers(context, updatedWorkers)
        }
    }

    fun addCitizenTaskReport(
        context: Context,
        title: String,
        location: String,
        ward: String,
        description: String,
        sourceType: String = "DUMPING_REPORT"
    ) {
        ensureLoaded(context)
        val defaultWorker = _state.value.workers.firstOrNull {
            it.ward.contains(ward, ignoreCase = true)
        } ?: _state.value.workers.firstOrNull()
        val item = WorkerTaskItem(
            id = "task_${UUID.randomUUID().toString().take(8)}",
            title = title,
            location = location,
            ward = ward.ifBlank { defaultWorker?.ward ?: "Ward 102" },
            description = description,
            severity = "HIGH",
            sourceType = sourceType,
            assignedWorkerId = defaultWorker?.id.orEmpty(),
            status = WorkerTaskStatus.PENDING.id,
            updatedAtMillis = System.currentTimeMillis()
        )
        persistTasks(context, listOf(item) + _state.value.tasks)
    }

    fun updateBinStatus(context: Context, binId: String, status: BinFieldStatus, workerName: String) {
        ensureLoaded(context)
        val updated = _state.value.bins.map { b ->
            if (b.id == binId) {
                b.copy(
                    status = status.id,
                    updatedByWorker = workerName,
                    updatedAtMillis = System.currentTimeMillis()
                )
            } else b
        }
        persistBins(context, updated)
    }

    fun addWalkieUpdate(context: Context, worker: LocalWorkerProfile, message: String, durationSec: Int) {
        ensureLoaded(context)
        val entry = WalkieVoiceUpdate(
            id = "wk_msg_${UUID.randomUUID().toString().take(8)}",
            workerId = worker.id,
            workerName = worker.name,
            ward = worker.ward,
            message = message,
            durationSec = durationSec.coerceAtLeast(1),
            timestampMillis = System.currentTimeMillis()
        )
        val updated = (listOf(entry) + _state.value.walkieUpdates).take(40)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_WALKIE, encodeWalkie(updated)).apply()
        _state.value = _state.value.copy(walkieUpdates = updated)
    }

    fun toggleSchemeBookmark(context: Context, id: String) {
        ensureLoaded(context)
        val updated = toggleSet(_state.value.bookmarkedSchemeIds, id)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_BOOKMARK_SCHEMES, updated).apply()
        _state.value = _state.value.copy(bookmarkedSchemeIds = updated)
    }

    fun toggleScandBookmark(context: Context, id: String) {
        ensureLoaded(context)
        val updated = toggleSet(_state.value.bookmarkedScandIds, id)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_BOOKMARK_SCAND, updated).apply()
        _state.value = _state.value.copy(bookmarkedScandIds = updated)
    }

    fun toggleWikiBookmark(context: Context, id: String) {
        ensureLoaded(context)
        val updated = toggleSet(_state.value.bookmarkedWikiIds, id)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_BOOKMARK_WIKI, updated).apply()
        _state.value = _state.value.copy(bookmarkedWikiIds = updated)
    }

    private fun toggleSet(src: Set<String>, id: String): Set<String> =
        if (src.contains(id)) src - id else src + id

    private fun persistWorkers(context: Context, list: List<LocalWorkerProfile>) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_WORKERS, encodeWorkers(list)).apply()
        _state.value = _state.value.copy(workers = list)
    }

    private fun persistTasks(context: Context, list: List<WorkerTaskItem>) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_TASKS, encodeTasks(list)).apply()
        _state.value = _state.value.copy(tasks = list)
    }

    private fun persistBins(context: Context, list: List<DustbinFieldItem>) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_BINS, encodeBins(list)).apply()
        _state.value = _state.value.copy(bins = list)
    }

    private fun seedWorkers(): List<LocalWorkerProfile> = listOf(
        LocalWorkerProfile(
            id = "wk_101",
            workerCode = "NK-101",
            pin = "1234",
            name = "Murugan S",
            ward = "Ward 102 • Anna Nagar East",
            zoneId = "chennai_central",
            vehicle = "Kuppai Vandi E-Cart #14",
            phone = "+91 98401 22310",
            scheduledTime = "6:30 AM – 10:30 AM",
            onDuty = true,
            routeStatus = RouteProgressStatus.IN_PROGRESS.id,
            pickupsCompletedToday = 4,
            praiseCount = 18,
            routeStops = listOf(
                "2nd Avenue Main Road",
                "Blue Star Junction",
                "Chintamani Market Gate",
                "Shenoy Nagar Park Corner",
                "3rd Main Road Blocks A–C"
            )
        ),
        LocalWorkerProfile(
            id = "wk_102",
            workerCode = "NK-102",
            pin = "2345",
            name = "Selvi R",
            ward = "Ward 117 • T. Nagar",
            zoneId = "chennai_central",
            vehicle = "Battery Compactor #08",
            phone = "+91 98402 55891",
            scheduledTime = "7:00 AM – 11:00 AM",
            onDuty = true,
            routeStatus = RouteProgressStatus.NOT_STARTED.id,
            pickupsCompletedToday = 2,
            praiseCount = 24,
            routeStops = listOf(
                "Usman Road West",
                "Panagal Park South",
                "Burkit Road Market",
                "Mambalam Station Lane"
            )
        ),
        LocalWorkerProfile(
            id = "wk_103",
            workerCode = "NK-103",
            pin = "3456",
            name = "Karthik M",
            ward = "Ward 174 • Adyar",
            zoneId = "chennai_south",
            vehicle = "Mini Tipper Truck #21",
            phone = "+91 98405 77104",
            scheduledTime = "6:00 AM – 10:00 AM",
            onDuty = false,
            routeStatus = RouteProgressStatus.COMPLETED.id,
            pickupsCompletedToday = 6,
            praiseCount = 31,
            routeStops = listOf(
                "LB Road Bus Stop",
                "Indira Nagar 2nd Ave",
                "Besant Avenue Loop"
            )
        )
    )

    private fun seedTasks(): List<WorkerTaskItem> = listOf(
        WorkerTaskItem(
            id = "task_1",
            title = "Roadside Dumping Pile",
            location = "Chintamani Market West Gate",
            ward = "Ward 102 • Anna Nagar East",
            description = "Mixed plastic bags and vegetable waste dumped near corner drain.",
            severity = "HIGH",
            sourceType = "DUMPING_REPORT",
            assignedWorkerId = "wk_101",
            status = WorkerTaskStatus.IN_PROGRESS.id,
            latitude = 13.0846,
            longitude = 80.2191,
            voiceNoteText = "Please clear before morning school bus arrives."
        ),
        WorkerTaskItem(
            id = "task_2",
            title = "Overflowing Smart Bin",
            location = "2nd Avenue Bus Shelter",
            ward = "Ward 102 • Anna Nagar East",
            description = "Dry & wet bin full to brim, stray cattle nearby.",
            severity = "HIGH",
            sourceType = "OVERFLOW_BIN",
            assignedWorkerId = "wk_101",
            status = WorkerTaskStatus.PENDING.id,
            latitude = 13.0858,
            longitude = 80.2134
        ),
        WorkerTaskItem(
            id = "task_3",
            title = "Household Scrap Pickup",
            location = "Block B, 3rd Main Road",
            ward = "Ward 102 • Anna Nagar East",
            description = "12 kg cardboard cartons, glass bottles & old newspapers.",
            severity = "NORMAL",
            sourceType = "SCRAP_PICKUP",
            assignedWorkerId = "wk_101",
            status = WorkerTaskStatus.PENDING.id,
            latitude = 13.0872,
            longitude = 80.2108
        ),
        WorkerTaskItem(
            id = "task_4",
            title = "Market Cleanup Completed",
            location = "Panagal Park South Entry",
            ward = "Ward 117 • T. Nagar",
            description = "Cleared flower & fruit waste; area disinfected.",
            severity = "NORMAL",
            sourceType = "DUMPING_REPORT",
            assignedWorkerId = "wk_102",
            status = WorkerTaskStatus.CLEARED.id,
            latitude = 13.0418,
            longitude = 80.2341,
            praisedByCitizen = false
        ),
        WorkerTaskItem(
            id = "task_5",
            title = "Bulk E-Waste Collection",
            location = "Indira Nagar 2nd Avenue",
            ward = "Ward 174 • Adyar",
            description = "2 old monitors & small cables handed to authorized recycler.",
            severity = "NORMAL",
            sourceType = "SCRAP_PICKUP",
            assignedWorkerId = "wk_103",
            status = WorkerTaskStatus.CLEARED.id,
            latitude = 13.0067,
            longitude = 80.2572,
            praisedByCitizen = false
        )
    )

    private fun seedBins(): List<DustbinFieldItem> = listOf(
        DustbinFieldItem("bin_1", "Bin #A12 • Green & Blue", "2nd Avenue Main Rd", "Ward 102 • Anna Nagar East", 13.0858, 80.2134, BinFieldStatus.OVERFLOWING.id),
        DustbinFieldItem("bin_2", "Bin #A15 • Dry Waste", "Blue Star Junction", "Ward 102 • Anna Nagar East", 13.0851, 80.2172, BinFieldStatus.EMPTIED.id),
        DustbinFieldItem("bin_3", "Bin #A19 • Organic Pit", "Shenoy Nagar Park", "Ward 102 • Anna Nagar East", 13.0772, 80.2238, BinFieldStatus.DAMAGED.id),
        DustbinFieldItem("bin_4", "Bin #T04 • Market Bin", "Panagal Park South", "Ward 117 • T. Nagar", 13.0418, 80.2341, BinFieldStatus.EMPTIED.id)
    )

    private fun encodeWorkers(list: List<LocalWorkerProfile>): String {
        val arr = JSONArray()
        list.forEach { w ->
            val obj = JSONObject()
                .put("id", w.id)
                .put("workerCode", w.workerCode)
                .put("pin", w.pin)
                .put("name", w.name)
                .put("ward", w.ward)
                .put("zoneId", w.zoneId)
                .put("vehicle", w.vehicle)
                .put("phone", w.phone)
                .put("scheduledTime", w.scheduledTime)
                .put("onDuty", w.onDuty)
                .put("routeStatus", w.routeStatus)
                .put("pickupsCompletedToday", w.pickupsCompletedToday)
                .put("praiseCount", w.praiseCount)
                .put("routeStops", JSONArray(w.routeStops))
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseWorkers(raw: String): List<LocalWorkerProfile> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val stopsArr = o.optJSONArray("routeStops") ?: JSONArray()
            LocalWorkerProfile(
                id = o.optString("id"),
                workerCode = o.optString("workerCode"),
                pin = o.optString("pin", "1234"),
                name = o.optString("name"),
                ward = o.optString("ward"),
                zoneId = o.optString("zoneId", "chennai_central"),
                vehicle = o.optString("vehicle"),
                phone = o.optString("phone"),
                scheduledTime = o.optString("scheduledTime", "6:30 AM – 10:30 AM"),
                onDuty = o.optBoolean("onDuty", true),
                routeStatus = o.optString("routeStatus", RouteProgressStatus.NOT_STARTED.id),
                pickupsCompletedToday = o.optInt("pickupsCompletedToday", 0),
                praiseCount = o.optInt("praiseCount", 0),
                routeStops = List(stopsArr.length()) { j -> stopsArr.optString(j) }
            )
        }
    }.getOrDefault(seedWorkers())

    private fun encodeTasks(list: List<WorkerTaskItem>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("location", t.location)
                    .put("ward", t.ward)
                    .put("description", t.description)
                    .put("severity", t.severity)
                    .put("sourceType", t.sourceType)
                    .put("assignedWorkerId", t.assignedWorkerId)
                    .put("status", t.status)
                    .put("latitude", t.latitude)
                    .put("longitude", t.longitude)
                    .put("afterPhotoUri", t.afterPhotoUri)
                    .put("voiceNoteText", t.voiceNoteText)
                    .put("praisedByCitizen", t.praisedByCitizen)
                    .put("updatedAtMillis", t.updatedAtMillis)
            )
        }
        return arr.toString()
    }

    private fun parseTasks(raw: String): List<WorkerTaskItem> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            WorkerTaskItem(
                id = o.optString("id"),
                title = o.optString("title"),
                location = o.optString("location"),
                ward = o.optString("ward"),
                description = o.optString("description"),
                severity = o.optString("severity", "HIGH"),
                sourceType = o.optString("sourceType", "DUMPING_REPORT"),
                assignedWorkerId = o.optString("assignedWorkerId"),
                status = o.optString("status", WorkerTaskStatus.PENDING.id),
                latitude = o.optDouble("latitude", 13.0827),
                longitude = o.optDouble("longitude", 80.2707),
                afterPhotoUri = o.optString("afterPhotoUri"),
                voiceNoteText = o.optString("voiceNoteText"),
                praisedByCitizen = o.optBoolean("praisedByCitizen", false),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        }
    }.getOrDefault(seedTasks())

    private fun encodeBins(list: List<DustbinFieldItem>): String {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("label", b.label)
                    .put("area", b.area)
                    .put("ward", b.ward)
                    .put("latitude", b.latitude)
                    .put("longitude", b.longitude)
                    .put("status", b.status)
                    .put("updatedByWorker", b.updatedByWorker)
                    .put("updatedAtMillis", b.updatedAtMillis)
            )
        }
        return arr.toString()
    }

    private fun parseBins(raw: String): List<DustbinFieldItem> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DustbinFieldItem(
                id = o.optString("id"),
                label = o.optString("label"),
                area = o.optString("area"),
                ward = o.optString("ward"),
                latitude = o.optDouble("latitude", 13.0827),
                longitude = o.optDouble("longitude", 80.2707),
                status = o.optString("status", BinFieldStatus.EMPTIED.id),
                updatedByWorker = o.optString("updatedByWorker"),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        }
    }.getOrDefault(seedBins())

    private fun encodeWalkie(list: List<WalkieVoiceUpdate>): String {
        val arr = JSONArray()
        list.forEach { u ->
            arr.put(
                JSONObject()
                    .put("id", u.id)
                    .put("workerId", u.workerId)
                    .put("workerName", u.workerName)
                    .put("ward", u.ward)
                    .put("message", u.message)
                    .put("durationSec", u.durationSec)
                    .put("timestampMillis", u.timestampMillis)
            )
        }
        return arr.toString()
    }

    private fun parseWalkie(raw: String): List<WalkieVoiceUpdate> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            WalkieVoiceUpdate(
                id = o.optString("id"),
                workerId = o.optString("workerId"),
                workerName = o.optString("workerName"),
                ward = o.optString("ward"),
                message = o.optString("message"),
                durationSec = o.optInt("durationSec", 4),
                timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
            )
        }
    }.getOrDefault(emptyList())
}
