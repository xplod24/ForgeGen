@file:Suppress("unused")
package com.example.forgegen

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import com.google.gson.annotations.SerializedName
import java.util.Locale
import kotlin.math.roundToInt

/* ============================================================================
 * 1. DOMAIN MODELS (UI & BUSINESS LOGIC)
 * Pure business models, separated from API implementation details.
 * ============================================================================ */

data class ServerProfile(
    val name: String,
    val url: String,
)

data class GenerationPreset(
    val name: String,
    val state: AppState,
    val includePrompts: Boolean = true,
)

data class AppConfig(
    var apiUrl: String = "http://192.168.1.90:7860",
    // Both read from the server's gallery extension when it is found (ForgeGalleryManager.detectExtension, 2.1.0):
    // Forge's working folder, and the folder its txt2img images are saved to (the gallery's top folder).
    var serverBasePath: String = "",
    var galleryPath: String = "",
    // THEME_SYSTEM, THEME_LIGHT or THEME_DARK (was the switch "isDarkMode" up to 1.1.4-1).
    var themeMode: String = THEME_SYSTEM,
    // The theme (3.13.0): a ThemeStyle name, and what its style offers (ThemeElement, ThemeHero). The user's own picture
    // is a file on the phone (ThemePicture); its colour is kept here (0: none), so the first frame has it.
    var themeStyle: String = ThemeStyle.FORGE.name,
    var themeElement: String = ThemeElement.FIRE.name,
    var themeHero: String = ThemeHero.RONIN.name,
    var themePictureDim: Int = ThemePictureDim.DEFAULT,
    var themePictureColor: Int = 0,
    var themeColorsFromPicture: Boolean = true,
    var themeMotion: Boolean = true,
    var timeout: Int = 10,
    var notifOnBatchFinish: Boolean = false,
    var notifOnQueueFinish: Boolean = true,
    var notificationMode: String = "Simple",
    var keepScreenOn: Boolean = false,
    var swipeToBrowseGallery: Boolean = true,
    var serverProfiles: List<ServerProfile> = listOf(ServerProfile("Default Local", "http://192.168.1.90:7860")),
    var useNativeSecurity: Boolean = false,
    var useBiometricLock: Boolean = false,
    var overnightMode: Boolean = false,
    var showGridAfterGeneration: Boolean = true,
    var showActiveTagsUI: Boolean = true,
    var enableLogging: Boolean = false,
    var lastUpdateCheckDate: String = "",
    var defaultState: AppState = AppState(),
    var presets: List<GenerationPreset> = emptyList(),
    // The rows of the main screen's cards left open (3.0.0): MainRows.NEGATIVE, SAMPLING, SIZE.
    var mainOpenRows: List<String> = emptyList(),
    // Gallery images saved to the phone on their own: AUTO_SAVE_OFF, AUTO_SAVE_FAVORITES or AUTO_SAVE_ALL.
    var autoSaveMode: String = AUTO_SAVE_OFF,
    // With AUTO_SAVE_ALL only images newer than this (the server's "yyyy-MM-dd HH:mm:ss" format) are saved,
    // so switching it on does not download the whole existing gallery.
    var autoSaveSince: String = "",
    // The user's consent to write a report with the app's log to Downloads when the app or the server runs out of memory.
    var saveOomLogs: Boolean = false,
    // Samsung One UI 8+: the generation progress as a Live Update in the Now Bar of the lock screen (opt-in).
    var nowBarProgress: Boolean = false,
    // Privacy (1.3.0).
    var hidePromptsInNotifications: Boolean = true,
    var hideInRecents: Boolean = false,
    var blockScreenshots: Boolean = false,
    // Images saved to the phone go to the app's own folder instead of the phone's gallery (and its cloud backup).
    var savePrivately: Boolean = false,
    // Shared images leave without their generation data (prompt, seed, model).
    var shareWithoutMetadata: Boolean = false,
    // A short vibration when a batch finishes while the app is on screen (2.0.0).
    var vibrateOnFinish: Boolean = true,
    // New releases are downloaded and installed in the background (SelfUpdate, 2.0.2); off: only a notification.
    // Off by default since 3.6.1 (the owner's request); a setting saved before keeps its value.
    var autoInstallUpdates: Boolean = false,
    // Full-screen images zoom with a pinch or a double tap (2.1.0).
    var pinchToZoom: Boolean = true,
    // The gallery's layout, a GalleryView name (2.1.0).
    var galleryView: String = GalleryView.GRID_3.name,
    // The gallery tab used last, a GalleryTab name; the gallery opens on it (2.2.0).
    var galleryTab: String = GalleryTab.GALLERY.name,
    // Tags, wildcards and LoRAs suggested above the keyboard while a prompt is typed (2.4.2).
    var tagSuggestions: Boolean = true,
    // The styles saved on the server under the prompt (3.1.0); off unless turned on (the owner's decision).
    var serverStyles: Boolean = false,
    // Features that can be switched off in Settings > Features (3.4.0); on unless switched off. Off, a feature leaves
    // the screen and the app no longer asks the server for its data.
    var embeddings: Boolean = true,
    var loraDetails: Boolean = true,
    var resourcePictures: Boolean = true,
    var livePreview: Boolean = true,
    var memoryMeters: Boolean = true,
    var folderCovers: Boolean = true,
    var favoritesCheck: Boolean = true,
    var imageJobs: Boolean = true,
    var serverQueue: Boolean = true,
    // 3.6.0: each job's phases are recorded for the statistics, the queue's estimate and Group by Model (JobRecorder).
    var generationHistory: Boolean = true,
    // 3.6.0: the server's model leaves VRAM when the queue is done (AutoUnload: OFF, AT_ONCE or minutes); off by default.
    var unloadAfterQueue: Int = AutoUnload.OFF,
    // The image cache's size on the phone in MB (ImageCache.SIZES_MB, 3.4.0); used from the next start.
    var imageCacheMb: Int = ImageCache.DEFAULT_MB,
    // The gallery key's fingerprint for each server that asks for one (GalleryKey, 3.5.0): server address -> hash.
    // Never the key itself, and left out of Backup exports.
    var galleryKeys: Map<String, String> = emptyMap(),
    // What each checkpoint is and needs, and its own defaults (3.0.0), under ModelSettingsRules.key of the model.
    var modelSettings: Map<String, ModelSettings> = emptyMap(),
)

/** The switches of Settings > Features (3.4.0), for the line under the page's name on the main settings page. */
object FeatureSwitches {
    fun of(config: AppConfig): List<Boolean> =
        with(config) {
            listOf(
                tagSuggestions,
                serverStyles,
                embeddings,
                loraDetails,
                resourcePictures,
                livePreview,
                memoryMeters,
                folderCovers,
                favoritesCheck,
                imageJobs,
                serverQueue,
                generationHistory,
            )
        }

    /** "10 of 12 on". */
    fun summary(config: AppConfig): String {
        val switches = of(config)
        return "${switches.count { it }} of ${switches.size} on"
    }
}

/** The rows of the main screen's cards that open (AppConfig.mainOpenRows, 3.0.0). */
object MainRows {
    const val NEGATIVE = "negative"
    const val SAMPLING = "sampling"
    const val SIZE = "size"
}

/** The gallery's tabs: the folders of the server's gallery, the favorites, and every image newest first. */
enum class GalleryTab {
    GALLERY,
    FAVORITES,
    ALL_IMAGES,
    ;

    companion object {
        /** The saved tab; an unknown name is the folders. */
        fun of(name: String?): GalleryTab = entries.firstOrNull { it.name == name } ?: GALLERY
    }
}

/** Where a gallery tab (or a folder of the Gallery tab) was scrolled to: its first visible item and the offset. */
data class GalleryScrollPosition(
    val index: Int,
    val offset: Int,
)

/** The gallery's layouts: a grid of 2 to 5 columns, or a list with small, medium or large thumbnails. */
enum class GalleryView(
    val label: String,
    val columns: Int,
) {
    GRID_2("2 Columns", 2),
    GRID_3("3 Columns", 3),
    GRID_4("4 Columns", 4),
    GRID_5("5 Columns", 5),
    LIST_SMALL("Small", 0),
    LIST_MEDIUM("Medium", 0),
    LIST_LARGE("Large", 0),
    ;

    val isList: Boolean get() = columns == 0

    companion object {
        /** The saved layout; an unknown name (e.g. from a newer version) is the default grid. */
        fun of(name: String?): GalleryView = entries.firstOrNull { it.name == name } ?: GRID_3
    }
}

const val THEME_SYSTEM = "System"
const val THEME_LIGHT = "Light"
const val THEME_DARK = "Dark"

const val AUTO_SAVE_OFF = "Off"
const val AUTO_SAVE_FAVORITES = "Favorites"
const val AUTO_SAVE_ALL = "All new images"

data class AppState(
    var positivePrompt: String = "",
    var negativePrompt: String = "",
    var cfgScale: Float = 7.0f,
    var steps: Int = 20,
    var aspectRatio: String = "Custom",
    var width: Int = 512,
    var height: Int = 512,
    var batchCount: Int = 1,
    var batchSize: Int = 1,
    var clipSkip: Int = 1,
    var seed: Long = -1L,
    var sampler: String = "Euler a",
    var scheduler: String = "Automatic",
    var hiresFix: Boolean = false,
    var hiresScale: Float = 2.0f,
    var denoising: Float = 0.7f,
    var upscaler: String = "Latent",
    var saveImages: Boolean = true,
    var saveToDevice: Boolean = false,
    // The server's styles chosen for the next jobs (3.1.0), sent only while AppConfig.serverStyles is on.
    var styles: List<String> = emptyList(),
)

/** Width and height swapped (portrait and landscape), the aspect ratio with them ("Custom" stays). */
fun AppState.withSwappedSize(): AppState {
    val ratio = aspectRatio.split(":").takeIf { it.size == 2 }?.let { (w, h) -> "$h:$w" } ?: aspectRatio
    return copy(width = height, height = width, aspectRatio = ratio)
}

data class PhystonHistoryDto(
    val prompt: String,
    val tags: List<String>? = null,
)

data class PromptHistoryItem(
    val positivePrompt: String,
    val negativePrompt: String,
    val timestamp: Long,
)

// DTO purposely nested for backward compatibility in SharedPreferences (queue).
// We keep the Txt2ImgPayload structure as part of the queue payload.
data class QueuedGeneration(
    val id: String,
    val positivePrompt: String,
    val payload: Txt2ImgPayloadDto,
    val status: GenerationStatus = GenerationStatus.QUEUED,
    // Why the job failed (FAILED only).
    val error: String? = null,
    // What made the job, when it was not the main screen ("Upscale ×2", "More Like This · 1234 +1"; 2.4.0).
    val label: String? = null,
)

enum class GenerationStatus {
    QUEUED,
    GENERATING,
    SUSPENDED,

    // Set aside by overnight mode after an error: kept at the end of the queue, skipped until the user retries it.
    FAILED,
}

data class ApiResource(
    val title: String,
    val path: String,
    val name: String,
    val hash: String? = null,
)

/** An app update offered by the latest GitHub release. */
data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val url: String,
    val sha256: String?, // null when GitHub did not report a digest for the asset
    val size: Long = 0,
    val releaseDate: String? = null,
    val changelog: List<String>? = null,
)

enum class GalleryMode {
    NORMAL,
    PROMPT_PICKER,
}

data class GalleryItem(
    val name: String,
    val fullpath: String,
    val type: String,
    val date: String? = null,
    val createdTime: String? = null,
    val size: String? = null,
    // The file's size in bytes, as the gallery extension lists it (3.2.0); null when it does not say.
    val bytes: Long? = null,
) {
    val isDir: Boolean get() = type == "dir"
    val displaySize: String get() {
        val sizeBytes = size?.toLongOrNull()
        return if (sizeBytes != null) "${sizeBytes / 1024} KB" else ""
    }
}

/* ============================================================================
 * 2. ROOM DATABASE COMPONENTS (Entities & DAOs)
 * Representation of data in the local SQLite database.
 * ============================================================================ */

@Entity(tableName = "favorite_images")
data class FavoriteImageEntity(
    @PrimaryKey val fullpath: String,
    val name: String,
    val date: String?,
    val savedAt: Long = System.currentTimeMillis(),
)

@Dao
interface FavoriteImageDao {
    @Query("SELECT * FROM favorite_images ORDER BY savedAt DESC")
    suspend fun getAllFavorites(): List<FavoriteImageEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_images WHERE fullpath = :path LIMIT 1)")
    suspend fun isFavorite(path: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteImageEntity)

    @Query("DELETE FROM favorite_images WHERE fullpath = :path")
    suspend fun deleteFavorite(path: String)

    /** Favorites whose files were deleted or are gone from the server (3.2.0). */
    @Query("DELETE FROM favorite_images WHERE fullpath IN (:paths)")
    suspend fun deleteFavorites(paths: List<String>)

    /** A favorite follows its file when the app moves it to another folder (3.2.0). */
    @Query("UPDATE OR REPLACE favorite_images SET fullpath = :newPath WHERE fullpath = :oldPath")
    suspend fun moveFavorite(
        oldPath: String,
        newPath: String,
    )
}

@Entity(tableName = "gallery_images")
data class GalleryImageEntity(
    @PrimaryKey val fullpath: String,
    val name: String,
    val date: String,
    val positivePrompt: String,
    val negativePrompt: String,
    val model: String,
    val sampler: String,
    val seed: String,
    val loras: String,
    // When the generation data was read; 0 while it could not be read (the image is shown, the data is tried again).
    val savedAt: Long,
    // The file's size in bytes (3.2.0, statistics); 0 until a sync lists it.
    @ColumnInfo(defaultValue = "0") val size: Long = 0,
    // 3.6.0: the rest of the generation settings (IndexDetails), null where the infotext has none.
    val width: Int? = null,
    val height: Int? = null,
    val steps: Int? = null,
    val cfg: Float? = null,
    val distilledCfg: Float? = null,
    val scheduler: String? = null,
    val hiresScale: Float? = null,
    val hiresUpscaler: String? = null,
    val hiresSteps: Int? = null,
    val denoising: Float? = null,
    val modules: String? = null,
    val embeddings: String? = null,
    val clipSkip: Int? = null,
    val forgeVersion: String? = null,
    // IndexDetails.VERSION the row was read with; 0 for rows indexed before 3.6.0, whose details are read once more.
    @ColumnInfo(defaultValue = "0") val details: Int = 0,
)

/** [GalleryImageEntity] with [details] filled in. */
fun GalleryImageEntity.withDetails(details: IndexDetails): GalleryImageEntity =
    copy(
        width = details.width,
        height = details.height,
        steps = details.steps,
        cfg = details.cfg,
        distilledCfg = details.distilledCfg,
        scheduler = details.scheduler,
        hiresScale = details.hiresScale,
        hiresUpscaler = details.hiresUpscaler,
        hiresSteps = details.hiresSteps,
        denoising = details.denoising,
        modules = details.modules,
        embeddings = details.embeddings,
        clipSkip = details.clipSkip,
        forgeVersion = details.forgeVersion,
        details = IndexDetails.VERSION,
    )

/** An indexed image whose details are still to be read (3.6.0): enough of it to ask the gallery extension. */
data class GalleryDetailsBacklog(
    val fullpath: String,
    val name: String,
    val date: String,
    val size: Long,
)

/** The details of one image for [GalleryImageDao.updateDetails] (3.6.0). */
data class GalleryImageDetails(
    val fullpath: String,
    val width: Int?,
    val height: Int?,
    val steps: Int?,
    val cfg: Float?,
    val distilledCfg: Float?,
    val scheduler: String?,
    val hiresScale: Float?,
    val hiresUpscaler: String?,
    val hiresSteps: Int?,
    val denoising: Float?,
    val modules: String?,
    val embeddings: String?,
    val clipSkip: Int?,
    val forgeVersion: String?,
    val details: Int,
) {
    companion object {
        fun of(
            fullpath: String,
            d: IndexDetails,
        ) = GalleryImageDetails(
            fullpath = fullpath,
            width = d.width,
            height = d.height,
            steps = d.steps,
            cfg = d.cfg,
            distilledCfg = d.distilledCfg,
            scheduler = d.scheduler,
            hiresScale = d.hiresScale,
            hiresUpscaler = d.hiresUpscaler,
            hiresSteps = d.hiresSteps,
            denoising = d.denoising,
            modules = d.modules,
            embeddings = d.embeddings,
            clipSkip = d.clipSkip,
            forgeVersion = d.forgeVersion,
            details = IndexDetails.VERSION,
        )
    }
}

/** A file's size for [GalleryImageDao.updateSizes]. */
data class GalleryImageSize(
    val fullpath: String,
    val size: Long,
)

@Dao
interface GalleryImageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImages(images: List<GalleryImageEntity>)

    @Query("DELETE FROM gallery_images WHERE fullpath IN (:paths)")
    suspend fun deleteImages(paths: List<String>)

    @Query("DELETE FROM gallery_images")
    suspend fun clearAll()

    /**
     * The index without the prompts, which are most of its size; they are searched with [findPathsByPrompt]. The newest
     * first (3.4.0): All Images used to sort the whole index after every change.
     */
    @Query("SELECT fullpath, name, date, model, loras, size FROM gallery_images ORDER BY date DESC, name DESC")
    suspend fun getIndexedImages(): List<IndexedImage>

    /** Sizes of images indexed before the index kept them (3.2.0), filled in by the next sync. */
    @Update(entity = GalleryImageEntity::class)
    suspend fun updateSizes(sizes: List<GalleryImageSize>)

    /** An image moved by the app to another folder keeps its generation data (3.2.0). */
    @Query("UPDATE OR REPLACE gallery_images SET fullpath = :newPath WHERE fullpath = :oldPath")
    suspend fun movePath(
        oldPath: String,
        newPath: String,
    )

    @Query("SELECT fullpath FROM gallery_images")
    suspend fun getAllPaths(): List<String>

    /** Images whose generation data could not be read yet ([GalleryImageEntity.savedAt] 0); tried again by each sync. */
    @Query("SELECT fullpath FROM gallery_images WHERE savedAt = 0")
    suspend fun getUnreadPaths(): List<String>

    /** The positive prompt of one image (the gallery's list shows it); null when the image is not indexed. */
    @Query("SELECT positivePrompt FROM gallery_images WHERE fullpath = :path LIMIT 1")
    suspend fun getPositivePrompt(path: String): String?

    /**
     * Both prompts of the images whose positive (or negative) prompt matches the LIKE [pattern], with '\' as the
     * escape character: the tag search narrows its candidates down with it (3.6.2-1, TagFilter.likePattern).
     */
    @Query("SELECT fullpath, positivePrompt, negativePrompt FROM gallery_images WHERE positivePrompt LIKE :pattern ESCAPE '\\'")
    suspend fun findByPositivePrompt(pattern: String): List<GalleryPromptPair>

    @Query("SELECT fullpath, positivePrompt, negativePrompt FROM gallery_images WHERE negativePrompt LIKE :pattern ESCAPE '\\'")
    suspend fun findByNegativePrompt(pattern: String): List<GalleryPromptPair>

    /** Up to [limit] images read before their details were kept (3.6.0); unread images wait for the sync instead. */
    @Query("SELECT fullpath, name, date, size FROM gallery_images WHERE details < :version AND savedAt != 0 LIMIT :limit")
    suspend fun getDetailsBacklog(
        version: Int,
        limit: Int,
    ): List<GalleryDetailsBacklog>

    /** How many images still wait for their details (3.6.0). */
    @Query("SELECT COUNT(*) FROM gallery_images WHERE details < :version AND savedAt != 0")
    suspend fun countDetailsBacklog(version: Int): Int

    @Update(entity = GalleryImageEntity::class)
    suspend fun updateDetails(details: List<GalleryImageDetails>)

    /** The statistics' rows without the prompts (3.6.0), [limit] at a time. */
    @Query(
        "SELECT fullpath, date, model, sampler, loras, size, width, height, steps, cfg, distilledCfg, scheduler, hiresScale, " +
            "hiresUpscaler, hiresSteps, denoising, modules, embeddings, details FROM gallery_images ORDER BY fullpath LIMIT :limit OFFSET :offset",
    )
    suspend fun getStatsRows(
        limit: Int,
        offset: Int,
    ): List<GalleryStatsRow>

    /** Both prompts, [limit] at a time (3.6.0: the negative tags and the favorites' tags). */
    @Query("SELECT fullpath, positivePrompt, negativePrompt FROM gallery_images ORDER BY fullpath LIMIT :limit OFFSET :offset")
    suspend fun getPromptPairs(
        limit: Int,
        offset: Int,
    ): List<GalleryPromptPair>

    // The images of a setting the statistics show (3.6.0, GalleryDetailFilter).
    @Query("SELECT fullpath FROM gallery_images WHERE width = :width AND height = :height")
    suspend fun findPathsBySize(
        width: Int,
        height: Int,
    ): List<String>

    // An empty scheduler is the row of the images whose infotext names none, as the statistics count them.
    @Query("SELECT fullpath FROM gallery_images WHERE details > 0 AND sampler = :sampler AND IFNULL(TRIM(scheduler), '') = :scheduler")
    suspend fun findPathsBySampler(
        sampler: String,
        scheduler: String,
    ): List<String>

    @Query("SELECT fullpath FROM gallery_images WHERE details > 0 AND ((:modules = '' AND modules IS NULL) OR modules = :modules)")
    suspend fun findPathsByModules(modules: String): List<String>

    @Query("SELECT fullpath FROM gallery_images WHERE hiresScale IS NOT NULL")
    suspend fun findPathsWithHires(): List<String>

    @Query("SELECT fullpath FROM gallery_images WHERE (',' || embeddings || ',') LIKE :pattern ESCAPE '\\'")
    suspend fun findPathsByEmbedding(pattern: String): List<String>

    @Query("SELECT fullpath FROM gallery_images WHERE steps = :steps")
    suspend fun findPathsBySteps(steps: Int): List<String>

    @Query("SELECT fullpath FROM gallery_images WHERE cfg = :cfg")
    suspend fun findPathsByCfg(cfg: Float): List<String>
}

/** One image's numbers for the statistics (3.6.0): everything but the prompts. */
data class GalleryStatsRow(
    val fullpath: String,
    val date: String,
    val model: String,
    val sampler: String,
    val loras: String,
    val size: Long,
    val width: Int?,
    val height: Int?,
    val steps: Int?,
    val cfg: Float?,
    val distilledCfg: Float?,
    val scheduler: String?,
    val hiresScale: Float?,
    val hiresUpscaler: String?,
    val hiresSteps: Int?,
    val denoising: Float?,
    val modules: String?,
    val embeddings: String?,
    val details: Int,
)

/** An image's two prompts (3.6.0). */
data class GalleryPromptPair(
    val fullpath: String,
    val positivePrompt: String,
    val negativePrompt: String,
)

/** A gallery image of the index as the app keeps it in memory: without its prompts. */
data class IndexedImage(
    val fullpath: String,
    val name: String,
    val date: String,
    val model: String,
    val loras: String,
    // Bytes; 0 while not known (3.2.0).
    val size: Long = 0,
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): AppSettingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: AppSettingEntity)

    @Query("DELETE FROM app_settings WHERE `key` = :key")
    suspend fun removeSetting(key: String)
}

/**
 * One job the app sent to the server, with how long its phases took as the app saw them (3.6.0, "Generation History";
 * JobRecorder). Times are milliseconds from sending the job; a phase the app could not see is null.
 */
@Entity(tableName = "job_runs", indices = [Index("startedAt")])
data class JobRunEntity(
    @PrimaryKey val id: String,
    // The server's address as GalleryKey.serverOf gives it.
    val server: String,
    val queueJobId: String?,
    val startedAt: Long,
    // The checkpoint and modules sent ("" = the server's own), and on a swap those of the job before.
    val model: String,
    val modules: String,
    val previousModel: String?,
    // JobStart: COLD, SWAP, SAME or UNKNOWN.
    val startKind: String,
    // The checkpoint's first load, when Forge also works out its hash.
    val firstHash: Boolean,
    val width: Int,
    val height: Int,
    val images: Int,
    val steps: Int,
    val sampler: String,
    val scheduler: String,
    val hiresScale: Float?,
    val hiresSteps: Int?,
    // Unload and load (the server too busy to answer), then into VRAM until the first step.
    val loadMs: Long?,
    val vramMs: Long?,
    val firstStepMs: Long?,
    val samplingMs: Long?,
    val hiresMs: Long?,
    // From the last step to the answer: decoding, saving and sending the images.
    val sendMs: Long?,
    val totalMs: Long,
    val itPerSec: Float?,
    val hiresItPerSec: Float?,
    val vramBeforeGb: Float?,
    val vramPeakGb: Float?,
    val vramTotalGb: Float?,
    // The VRAM readings: "ms:gb" pairs joined by ",", the gigabytes with one decimal.
    val vramCurve: String?,
    // JobOutcome: DONE, FAILED or INTERRUPTED; JobFailure and the server's message for a failed one.
    val outcome: String,
    val failure: String?,
    val failureText: String?,
)

/** The images and GPU time of a stretch of the job history (JobRunDao.totalsSince). */
data class JobTotals(
    val images: Int,
    val gpuMs: Long,
)

/** How one recorded job found its model (JobRunDao.getStartTimes). */
data class JobStartTime(
    val model: String,
    val previousModel: String?,
    val startKind: String,
    val firstHash: Boolean,
    val firstStepMs: Long,
)

@Dao
interface JobRunDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(run: JobRunEntity)

    /** For a backup's import: jobs already here are kept as they are. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(runs: List<JobRunEntity>): List<Long>

    /** Every job without its VRAM readings (the statistics need only the numbers), the newest first. */
    @Query(
        "SELECT id, server, queueJobId, startedAt, model, modules, previousModel, startKind, firstHash, width, height, " +
            "images, steps, sampler, scheduler, hiresScale, hiresSteps, loadMs, vramMs, firstStepMs, samplingMs, hiresMs, " +
            "sendMs, totalMs, itPerSec, hiresItPerSec, vramBeforeGb, vramPeakGb, vramTotalGb, NULL AS vramCurve, outcome, " +
            "failure, failureText FROM job_runs ORDER BY startedAt DESC",
    )
    suspend fun getAllWithoutCurves(): List<JobRunEntity>

    /** How the newest [limit] jobs with a first step found their model, and how soon it came (ModelChangeCosts). */
    @Query(
        "SELECT model, previousModel, startKind, firstHash, firstStepMs FROM job_runs WHERE firstStepMs IS NOT NULL " +
            "ORDER BY startedAt DESC LIMIT :limit",
    )
    suspend fun getStartTimes(limit: Int): List<JobStartTime>

    @Query("SELECT * FROM job_runs ORDER BY startedAt DESC")
    suspend fun getAll(): List<JobRunEntity>

    /** The images and GPU time of the jobs since [since] (the widgets' "today"); failed jobs give no images. */
    @Query(
        "SELECT COALESCE(SUM(CASE WHEN outcome = 'FAILED' THEN 0 ELSE images END), 0) AS images, " +
            "COALESCE(SUM(totalMs), 0) AS gpuMs FROM job_runs WHERE startedAt >= :since",
    )
    suspend fun totalsSince(since: Long): JobTotals

    @Query("SELECT * FROM job_runs WHERE id = :id LIMIT 1")
    suspend fun get(id: String): JobRunEntity?

    @Query("SELECT COUNT(*) FROM job_runs")
    suspend fun count(): Int

    @Query("DELETE FROM job_runs")
    suspend fun clearAll()
}

@Database(
    entities = [
        FavoriteImageEntity::class,
        WildcardEntity::class,
        GalleryImageEntity::class,
        AppSettingEntity::class,
        JobRunEntity::class,
    ],
    // 13 (3.2.0): where this app (io.github.xplod24.forgegen, 3.5.2-2) started, so the steps before it are gone.
    // 14 (3.6.0): gallery_images' details and the job_runs table (MIGRATION_13_14).
    version = 14,
    exportSchema = false,
)
abstract class ForgeDatabase : RoomDatabase() {
    abstract fun favoriteImageDao(): FavoriteImageDao

    abstract fun wildcardDao(): WildcardDao

    abstract fun galleryImageDao(): GalleryImageDao

    abstract fun appSettingDao(): AppSettingDao

    abstract fun jobRunDao(): JobRunDao
}

/* ============================================================================
 * 3. DATA TRANSFER OBJECTS (DTOs)
 * Classes mapping JSON responses from Retrofit (A1111, Forge).
 * ============================================================================ */

data class OverrideSettingsDto(
    @SerializedName("CLIP_stop_at_last_layers") val clipSkip: Int,
    @SerializedName("sd_model_checkpoint") val sdModelCheckpoint: String? = null,
    // Only for a job remade from an image (2.4.0), when its data names them: they change the noise, so the same seed
    // gives the same image only with the same values. Null is not sent.
    @SerializedName("eta_noise_seed_delta") val etaNoiseSeedDelta: Int? = null,
    @SerializedName("randn_source") val randnSource: String? = null,
    // The model's modules (3.0.0, ModelSettingsRules.applyTo): Forge takes VAE and text encoder file names here for
    // the job, A1111 a VAE in sd_vae. Null is not sent (the server's own choice stays).
    @SerializedName("forge_additional_modules") val forgeAdditionalModules: List<String>? = null,
    @SerializedName("sd_vae") val sdVae: String? = null,
)

data class Txt2ImgPayloadDto(
    val prompt: String,
    val negative_prompt: String,
    val steps: Int,
    val cfg_scale: Float,
    val width: Int,
    val height: Int,
    val n_iter: Int,
    val batch_size: Int,
    val seed: Long,
    val sampler_name: String,
    val scheduler: String,
    val override_settings: OverrideSettingsDto,
    val enable_hr: Boolean,
    val hr_scale: Float,
    val hr_upscaler: String,
    val denoising_strength: Float,
    val save_images: Boolean = true,
    val send_images: Boolean = true,
    // A variation seed mixed into the seed's noise ("More Like This", 2.4.0); -1 and 0 change nothing.
    val subseed: Long = -1L,
    val subseed_strength: Float = 0f,
    // Steps of the hires pass; 0 = as many as the first pass.
    val hr_second_pass_steps: Int = 0,
    // Forge's text encoder/VAE choice for the hires pass; set by forServer() (null is not sent).
    val hr_additional_modules: List<String>? = null,
    // FLUX's distilled CFG (3.0.0, the model's settings or the image's data); null is not sent.
    val distilled_cfg_scale: Float? = null,
    // The server's styles the server adds to the prompts (3.1.0); null is not sent.
    val styles: List<String>? = null,
    // The id the server's queue knows the job by ("task(forgegen-...)", 3.3.0); set when it is sent, null is not sent.
    val force_task_id: String? = null,
)

/**
 * The job as the server gets it. Forge's API fails a hires fix without "hr_additional_modules": its hires pass tests
 * `'Use same choices' not in self.hr_additional_modules`, which is None when not sent (TypeError, HTTP 500; the
 * owner's "Upscale" hit it in 2.4.0). Forge's UI sends "Use same choices"; so does the app, for every job with hires
 * fix, also the ones saved before 2.4.1. Servers without the field ignore it.
 */
fun Txt2ImgPayloadDto.forServer(): Txt2ImgPayloadDto =
    if (enable_hr && hr_additional_modules == null) copy(hr_additional_modules = listOf("Use same choices")) else this

data class ProgressStateDto(
    @SerializedName("job_count") val jobCount: Int = 0,
    @SerializedName("job_no") val jobNo: Int = 0,
    @SerializedName("sampling_step") val samplingStep: Int = 0,
    @SerializedName("sampling_steps") val samplingSteps: Int = 0,
)

data class ProgressResponseDto(
    val progress: Double = 0.0,
    @SerializedName("eta_relative") val etaRelative: Double = 0.0,
    val state: ProgressStateDto? = null,
    @SerializedName("current_image") val currentImage: String? = null,
)

/** /internal/progress (3.3.0): one task's state, asked for by the id the app gave it. */
data class TaskProgressRequestDto(
    @SerializedName("id_task") val idTask: String,
    @SerializedName("id_live_preview") val idLivePreview: Int = -1,
    @SerializedName("live_preview") val livePreview: Boolean = false,
)

data class TaskProgressDto(
    val active: Boolean = false,
    val queued: Boolean = false,
    val completed: Boolean = false,
    val textinfo: String? = null,
)

/** /internal/pending-tasks: the ids of the tasks waiting on the server (the running one is not among them). */
data class PendingTasksDto(
    val size: Int = 0,
    val tasks: List<String> = emptyList(),
)

/** /sdapi/v1/extensions (3.3.0). */
data class ServerExtensionDto(
    val name: String? = null,
    val remote: String? = null,
    val branch: String? = null,
    val version: String? = null,
    val enabled: Boolean = true,
)

data class OptionsPayloadDto(
    @SerializedName("sd_model_checkpoint") val sdModelCheckpoint: String,
)

data class OptionsResponseDto(
    @SerializedName("sd_model_checkpoint") val sdModelCheckpoint: String? = null,
    // The settings of the server's tagcomplete extension (tag suggestions, 2.4.2): its tag files and how it writes
    // tags. Read as text, so an odd value cannot break the reading of the options.
    @SerializedName("tac_tagFile") val tacTagFile: String? = null,
    @SerializedName("tac_extra.extraFile") val tacExtraFile: String? = null,
    @SerializedName("tac_extra.addMode") val tacExtraAddMode: String? = null,
    @SerializedName("tac_replaceUnderscores") val tacReplaceUnderscores: String? = null,
    // (sic) tagcomplete's own spelling.
    @SerializedName("tac_undersocreReplacementExclusionList") val tacKeepUnderscores: String? = null,
    @SerializedName("tac_escapeParentheses") val tacEscapeParentheses: String? = null,
)

data class NameResponseDto(
    val name: String,
)

/** A style saved on the server (/sdapi/v1/prompt-styles, 3.1.0). */
data class PromptStyleDto(
    val name: String?,
    val prompt: String?,
    @SerializedName("negative_prompt") val negativePrompt: String?,
)

/** The server's embeddings (/sdapi/v1/embeddings, 3.1.0): name -> details, loaded for the model or skipped. */
data class EmbeddingsResponseDto(
    val loaded: Map<String, com.google.gson.JsonElement>?,
    val skipped: Map<String, com.google.gson.JsonElement>?,
)

/** Hires fix's upscalers (3.0.1): the latent modes first, then the upscalers, as in the web UI. */
object HiresUpscalers {
    // Forge's and A1111's shared.latent_upscale_modes, for a server that does not list them.
    val LATENT_MODES =
        listOf(
            "Latent",
            "Latent (antialiased)",
            "Latent (bicubic)",
            "Latent (bicubic antialiased)",
            "Latent (nearest)",
            "Latent (nearest-exact)",
        )

    /** The server's latent modes, or the usual ones when it listed none. */
    fun latentModes(fromServer: List<String>?): List<String> = fromServer?.filter { it.isNotBlank() }?.ifEmpty { null } ?: LATENT_MODES

    /** The upscalers without the latent modes (a server listing both would show them twice). */
    fun upscalers(
        latent: List<String>,
        upscalers: List<String>,
    ): List<String> = upscalers.filter { it !in latent }
}

/** One module of Forge's `sd-modules` (VAEs and text encoders) or of A1111's `sd-vae`. */
data class SdModuleItemDto(
    @SerializedName("model_name") val modelName: String? = null,
    val filename: String? = null,
)

data class SdModelItemDto(
    val title: String?,
    val filename: String?,
    @SerializedName("model_name") val modelName: String?,
    // Null until Forge first loads the checkpoint and works out its hash (3.6.0: that load takes longer).
    val sha256: String? = null,
)

data class GitHubReleaseDto(
    @SerializedName("tag_name") val tagName: String?,
    val name: String?,
    val body: String?,
    @SerializedName("published_at") val publishedAt: String?,
    val assets: List<GitHubAssetDto>? = null,
)

data class GitHubAssetDto(
    val name: String?,
    @SerializedName("browser_download_url") val downloadUrl: String?,
    val size: Long = 0,
    val digest: String? = null, // "sha256:<hex>"
)

data class GalleryFileListDto(
    val files: List<GalleryItemDto> = emptyList(),
)

data class GalleryPathsRequestDto(
    val paths: List<String>,
)

data class GalleryItemDto(
    val name: String?,
    val fullpath: String?,
    val type: String?,
    val date: String? = null,
    @SerializedName("created_time") val createdTime: String? = null,
    val size: String? = null,
    val bytes: Long? = null,
)

// New DTO for Custom API (replaces org.json.JSONObject)
data class CustomApiModelsResponseDto(
    val models: List<CustomApiModelDto>? = emptyList(),
)

data class CustomApiModelDto(
    val type: String?,
    val name: String?,
    val filename: String?,
    val sha256: String?,
)

// New DTO for memory and global settings queries
data class MemoryResponseDto(
    val ram: MemoryStatDto?,
    val cuda: CudaStatDto?,
)

data class CudaStatDto(
    val system: MemoryStatDto?,
    // What PyTorch has held (its peak since Forge started) and how often the card ran short (3.6.0, "Check Now").
    val reserved: PeakStatDto? = null,
    val events: CudaEventsDto? = null,
)

data class PeakStatDto(
    val current: Double?,
    val peak: Double?,
)

// num_alloc_retries (memory had to be freed before an allocation could go on) and num_ooms.
data class CudaEventsDto(
    val retries: Int?,
    val oom: Int?,
)

data class MemoryStatDto(
    val used: Double?,
    val total: Double?,
)

/**
 * The server's RAM and VRAM in GB (3.0.0-4: the meters in the main screen's top bar and the Server Memory panel). A
 * total of 0 is a part the server did not report.
 */
data class ServerMemory(
    val ramUsed: Double,
    val ramTotal: Double,
    val vramUsed: Double,
    val vramTotal: Double,
) {
    val hasRam get() = ramTotal > 0
    val hasVram get() = vramTotal > 0

    /** "RAM: 12.3/31.9GB | VRAM: 5.1/8.0GB", as the OOM report writes it. */
    fun summary(): String =
        listOfNotNull(
            "RAM: ${gb(ramUsed)}/${gb(ramTotal)}GB".takeIf { hasRam },
            "VRAM: ${gb(vramUsed)}/${gb(vramTotal)}GB".takeIf { hasVram },
        ).joinToString(" | ")

    companion object {
        private const val GIB = 1024.0 * 1024.0 * 1024.0

        // From this share on a meter turns orange: the next job may run out of memory.
        const val ALMOST_FULL = 0.9f

        /** Null when the server reported neither RAM nor VRAM. */
        fun of(dto: MemoryResponseDto?): ServerMemory? =
            ServerMemory(
                ramUsed = (dto?.ram?.used ?: 0.0) / GIB,
                ramTotal = (dto?.ram?.total ?: 0.0) / GIB,
                vramUsed = (dto?.cuda?.system?.used ?: 0.0) / GIB,
                vramTotal = (dto?.cuda?.system?.total ?: 0.0) / GIB,
            ).takeIf { it.hasRam || it.hasVram }

        fun gb(value: Double): String = String.format(Locale.US, "%.1f", value)

        /** How full, 0..1 (0 without a total). */
        fun share(
            used: Double,
            total: Double,
        ): Float = if (total > 0) (used / total).toFloat().coerceIn(0f, 1f) else 0f

        /** The meter's short "used/total": "5.1/8.0", or "12.3/32" once a number reaches 10 GB, so it stays narrow. */
        fun compact(
            used: Double,
            total: Double,
        ): String {
            fun short(value: Double) = if (value >= 10) String.format(Locale.US, "%.0f", value) else gb(value)
            val usedText = if (used >= 100) String.format(Locale.US, "%.0f", used) else gb(used)
            return "$usedText/${short(total)}"
        }

        /** The panel's "5.1 of 8.0 GB · 64%". */
        fun detail(
            used: Double,
            total: Double,
        ): String = "${gb(used)} of ${gb(total)} GB · ${(share(used, total) * 100).roundToInt()}%"
    }
}

data class GlobalSettingResponseDto(
    @SerializedName("sd_cwd") val sdCwd: String?,
    @SerializedName("global_setting") val globalSetting: GlobalSettingInnerDto?,
    // True when the extension may not change files (IIB_ACCESS_CONTROL_PERMISSION=read-only, 3.2.0).
    @SerializedName("is_readonly") val isReadonly: Boolean? = null,
)

/** The gallery extension's delete_files (3.2.0). */
data class GalleryDeleteRequestDto(
    @SerializedName("file_paths") val filePaths: List<String>,
)

/** The gallery extension's move_files and copy_files (3.2.0); each file's .txt goes with it. */
data class GalleryTransferRequestDto(
    @SerializedName("file_paths") val filePaths: List<String>,
    val dest: String,
    @SerializedName("create_dest_folder") val createDestFolder: Boolean = false,
    @SerializedName("continue_on_error") val continueOnError: Boolean = true,
)

/** What move_files and copy_files could not do, one message per file (naming its path). */
data class GalleryTransferResultDto(
    val errors: List<String>? = null,
)

/** The gallery extension's mkdirs (3.2.0). */
data class GalleryMkdirsRequestDto(
    @SerializedName("dest_folder") val destFolder: String,
)

data class GlobalSettingInnerDto(
    // Forge saves every image here when it is set, otherwise txt2img images go to outdirTxt2ImgSamples.
    @SerializedName("outdir_samples") val outdirSamples: String? = null,
    @SerializedName("outdir_txt2img_samples") val outdirTxt2ImgSamples: String? = null,
)

/* ============================================================================
 * 4. MAPPERS (Extension Functions)
 * Pure conversions between the network layer (DTO) and the Domain.
 * ============================================================================ */

private val RELEASE_TAG = Regex("^v(\\d+)\\.(\\d+)\\.(\\d+)(?:-(\\d+))?$")

/**
 * versionCode of a release tag "v<major>.<minor>.<patch>" or, for a micro-patch, "v<major>.<minor>.<patch>-<micro>":
 * major * 100_000_000 + minor * 100_000 + patch * 100 + micro, the formula app/build.gradle.kts uses. Null for any
 * other tag (e.g. the old "build-1034" ones). Up to 1.1.4 the formula was major * 1_000_000 + minor * 1_000 + patch;
 * every code of the new one is higher.
 */
fun versionCodeFromTag(tag: String): Int? {
    val match = RELEASE_TAG.find(tag.trim()) ?: return null
    val (major, minor, patch, micro) = match.groupValues.drop(1).map { it.ifEmpty { "0" }.toIntOrNull() ?: return null }
    if (major > 20 || minor > 999 || patch > 999 || micro > 99) return null
    return major * 100_000_000 + minor * 100_000 + patch * 100 + micro
}

/** Releases tagged "v<major>.<minor>.<patch>" (or "...-<micro>") that carry an APK are updates; anything else gives null. */
fun GitHubReleaseDto.toUpdateManifest(): UpdateManifest? {
    val tag = tagName?.trim() ?: return null
    val versionCode = versionCodeFromTag(tag) ?: return null
    val apk = assets.orEmpty().firstOrNull { it.name?.endsWith(".apk") == true && !it.downloadUrl.isNullOrEmpty() } ?: return null
    return UpdateManifest(
        versionCode = versionCode,
        versionName = tag.removePrefix("v"),
        url = apk.downloadUrl!!,
        sha256 = apk.digest?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:"),
        size = apk.size,
        releaseDate = publishedAt?.take(10),
        changelog = parseReleaseNotes(body),
    )
}

/**
 * The notes of a release (the workflow copies them from CHANGELOG.md) as Markdown lines for the update card. Since
 * 3.0.0-4 a section starts with the release's kind in bold ("**Bugfix** · ...") and groups its items under
 * "### New", "### Changed" and "### Fixed": that first line, the headings and the "- item" lines are kept, anything
 * else (a "## <version>" line, other text) is left out.
 */
fun parseReleaseNotes(body: String?): List<String> {
    val notes = mutableListOf<String>()
    for (raw in body.orEmpty().lines()) {
        val line = raw.trim()
        when {
            line.startsWith("- ") || line.startsWith("* ") -> notes += "- " + line.drop(2).trim()
            line.startsWith("### ") -> notes += "### " + line.drop(4).trim()
            line.startsWith("**") && notes.isEmpty() -> notes += line
        }
    }
    return notes
}

/** How many items the [notes] of parseReleaseNotes hold. */
fun releaseNoteCount(notes: List<String>): Int = notes.count { it.startsWith("- ") }

/**
 * The [notes] of parseReleaseNotes as Markdown for MarkdownText (3.0.0-2: their **bold** and `code` are read), with
 * at most [maxItems] items (the update card shows the first few) and no heading left without an item under it.
 */
fun releaseNotesMarkdown(
    notes: List<String>,
    maxItems: Int = Int.MAX_VALUE,
): String {
    val lines = mutableListOf<String>()
    var items = 0
    for (line in notes) {
        if (items == maxItems) break
        if (line.startsWith("- ")) items++
        lines += line
    }
    while (lines.lastOrNull()?.startsWith("### ") == true) lines.removeAt(lines.lastIndex)
    return lines.joinToString("\n")
}

fun GalleryItemDto.toDomain() =
    GalleryItem(
        name = this.name ?: "Unknown",
        fullpath = this.fullpath ?: "",
        type = this.type ?: "file",
        date = this.date,
        createdTime = this.createdTime,
        size = this.size,
        bytes = this.bytes,
    )

fun SdModelItemDto.toDomain() =
    ApiResource(
        title = this.title ?: "Unknown Model",
        path = this.filename ?: "",
        name = this.modelName ?: "Unknown",
        hash = this.sha256?.takeIf { it.isNotEmpty() },
    )

@Entity(tableName = "wildcards")
data class WildcardEntity(
    @PrimaryKey val name: String,
    val content: String,
)

@Dao
interface WildcardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWildcard(wildcard: WildcardEntity)

    @Delete
    suspend fun deleteWildcard(wildcard: WildcardEntity)

    @Query("SELECT * FROM wildcards ORDER BY name ASC")
    suspend fun getAllWildcards(): List<WildcardEntity>

    @Query("DELETE FROM wildcards")
    suspend fun clearAll()
}
