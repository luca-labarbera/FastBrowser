package com.phlox.tvwebbrowser.activity.main

import android.net.Uri
import android.util.Log
import android.widget.Toast
import com.brave.adblock.AdBlockClient
import com.brave.adblock.AdBlockClient.FilterOption
import com.brave.adblock.Utils
import com.phlox.tvwebbrowser.AppContext
import com.phlox.tvwebbrowser.R
import com.phlox.tvwebbrowser.TVBro
import com.phlox.tvwebbrowser.utils.activemodel.ActiveModel
import com.phlox.tvwebbrowser.utils.observable.ObservableValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.util.*

class AdblockModel : ActiveModel() {
    companion object {
        val TAG: String = AdblockModel::class.java.simpleName

        const val SERIALIZED_LIST_FILE = "adblock_ser.dat"
        const val AUTO_UPDATE_INTERVAL_MINUTES = 60 * 24 * 4
        val EXTRA_LIST_URLS = listOf(
            "https://easylist.to/easylist/easyprivacy.txt",
            "https://easylist-downloads.adblockplus.org/easylistitaly.txt"
        )
    }

    @Volatile private var client: AdBlockClient? = null
    val clientLoading = ObservableValue(false)
    val config = AppContext.provideConfig()

    init {
        loadAdBlockList(false)
    }

    @Suppress("BlockingMethodInNonBlockingContext")
    fun loadAdBlockList(forceReload: Boolean) = modelScope.launch {
        if (clientLoading.value) return@launch
        val checkDate = Calendar.getInstance()
        checkDate.timeInMillis = config.adBlockListLastUpdate
        checkDate.add(Calendar.MINUTE, AUTO_UPDATE_INTERVAL_MINUTES)
        val now = Calendar.getInstance()
        val needUpdate = forceReload || checkDate.before(now)
        clientLoading.value = true
        try {
          withContext(Dispatchers.IO) {
            val serializedFile = File(TVBro.instance.filesDir, SERIALIZED_LIST_FILE)
            var cacheRestored = client != null
            if (client == null) {
                val cached = AdBlockClient()
                val restored = try {
                    serializedFile.exists() && cached.deserialize(serializedFile.absolutePath)
                } catch (e: Exception) {
                    Log.w(TAG, "Cannot restore adblock cache", e)
                    false
                }
                if (restored) {
                    client = cached
                    cacheRestored = true
                } else {
                    val bundled = TVBro.instance.assets.open("adblock/default.txt").bufferedReader().use { it.readText() }
                    check(cached.parse(bundled)) { "Invalid bundled filters" }
                    client = cached
                }
            }
            if (!needUpdate && cacheRestored) return@withContext

            val rules = (listOf(config.adBlockListURL.value) + EXTRA_LIST_URLS).distinct().joinToString("\n") { url ->
                URL(url).openConnection().apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }.getInputStream().bufferedReader().use { it.readText() }.also {
                    require(it.startsWith("[Adblock") && it.length > 100) { "Invalid filter list" }
                }
            }
            val updated = AdBlockClient()
            check(updated.parse(rules)) { "Cannot parse filter lists" }
            val temp = File(TVBro.instance.filesDir, "$SERIALIZED_LIST_FILE.tmp")
            try {
                check(updated.serialize(temp.absolutePath)) { "Cannot save filters" }
                check(temp.renameTo(serializedFile)) { "Cannot replace filters" }
            } finally {
                temp.delete()
            }
            client = updated
            config.adBlockListLastUpdate = now.timeInMillis
          }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Adblock update failed; keeping existing filters", e)
            if (forceReload || client == null) {
                Toast.makeText(TVBro.instance, R.string.adblock_update_failed, Toast.LENGTH_LONG).show()
            }
        } finally {
            clientLoading.value = false
        }
    }

    fun isAd(url: Uri, type: String?, baseUri: Uri): Boolean {
        val client = client ?: return false
        val baseHost = baseUri.host
        val filterOption = try {
            mapRequestToFilterOption(url, type)
        } catch (e: Exception) {
            return false
        }
        val result = try {
            // Native matching lazily builds domain caches and must not run concurrently.
            baseHost != null && synchronized(client) {
                client.matches(url.toString(), filterOption, baseHost)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
        return result
    }

    private fun mapRequestToFilterOption(url: Uri?, type: String?): FilterOption? {
        if (type != null) {
            if (type == "image" || type.contains("image/")) {
                return FilterOption.IMAGE
            }
            if (type == "style" || type.contains("/css")) {
                return FilterOption.CSS
            }
            if (type == "script" || type.contains("javascript")) {
                return FilterOption.SCRIPT
            }
            if (type.contains("video/")) {
                return FilterOption.OBJECT
            }
        }
        if (url != null) {
            if (Utils.uriHasExtension(url, "css")) {
                return FilterOption.CSS
            }
            if (Utils.uriHasExtension(url, "js")) {
                return FilterOption.SCRIPT
            }
            if (Utils.uriHasExtension(
                    url,
                    "png",
                    "jpg",
                    "jpeg",
                    "webp",
                    "svg",
                    "gif",
                    "bmp",
                    "tiff"
                )
            ) {
                return FilterOption.IMAGE
            }
            if (Utils.uriHasExtension(url, "mp4", "mov", "avi")) {
                return FilterOption.OBJECT
            }
        }
        return FilterOption.UNKNOWN
    }
}
