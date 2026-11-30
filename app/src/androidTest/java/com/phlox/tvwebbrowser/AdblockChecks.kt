package com.phlox.tvwebbrowser

import android.app.Activity
import android.app.Instrumentation
import android.net.Uri
import android.os.Bundle
import com.brave.adblock.AdBlockClient
import com.phlox.tvwebbrowser.activity.main.AdblockModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Runs against the TV's actual native filter engine, including failed-update recovery. */
class AdblockChecks : Instrumentation() {
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }

    override fun onStart() {
        runOnMainSync {
            try {
                AppContext.provideConfig()
            } catch (e: IllegalStateException) {
                (targetContext.applicationContext as TVBro).onCreate()
            }
        }
        val config = AppContext.provideConfig()
        val originalUrl = config.adBlockListURL.value
        var model: AdblockModel? = null
        var resultCode = Activity.RESULT_OK
        var result = "PASS: EasyList, EasyPrivacy, Italy, allowed content, offline cache and timestamp retention\n"
        try {
            val cache = File(targetContext.filesDir, AdblockModel.SERIALIZED_LIST_FILE)
            check(cache.exists()) { "Launch the browser once to prepare filters" }
            val client = AdBlockClient()
            check(client.deserialize(cache.absolutePath))
            check(client.matches("https://ad.doubleclick.net/ads.js", AdBlockClient.FilterOption.SCRIPT, "example.org"))
            check(client.matches("https://www.google-analytics.com/analytics.js", AdBlockClient.FilterOption.SCRIPT, "example.org"))
            check(client.matches("https://example.org/banner-pubblicitari/test.js", AdBlockClient.FilterOption.SCRIPT, "example.org"))
            check(!client.matches("https://example.org/assets/app.js", AdBlockClient.FilterOption.SCRIPT, "example.org"))

            // Keep the user's settings and cache intact while forcing a local connection failure.
            runOnMainSync { model = AdblockModel() }
            val deadline = System.currentTimeMillis() + 15_000
            while (model!!.clientLoading.value && System.currentTimeMillis() < deadline) Thread.sleep(50)
            check(!model!!.clientLoading.value) { "Cache restore timed out" }
            val workers = Executors.newFixedThreadPool(4)
            try {
                val checks = (1..4).map {
                    workers.submit {
                        repeat(40) {
                            check(model!!.isAd(Uri.parse("https://ad.doubleclick.net/ads.js"), "script", Uri.parse("https://example.org")))
                            check(!model!!.isAd(Uri.parse("https://example.org/assets/app.js"), "script", Uri.parse("https://example.org")))
                        }
                    }
                }
                checks.forEach { it.get(15, TimeUnit.SECONDS) }
            } finally {
                workers.shutdownNow()
            }
            val before = cache.readBytes()
            val timestamp = config.adBlockListLastUpdate
            runOnMainSync { config.adBlockListURL.value = "http://127.0.0.1:1/unavailable" }
            var job: Job? = null
            runOnMainSync { job = model!!.loadAdBlockList(true) }
            runBlocking { job!!.join() }
            check(timestamp == config.adBlockListLastUpdate)
            check(before.contentEquals(cache.readBytes()))
            check(model!!.isAd(Uri.parse("https://ad.doubleclick.net/ads.js"), "script", Uri.parse("https://example.org")))
        } catch (e: Throwable) {
            resultCode = Activity.RESULT_CANCELED
            result = "FAIL: $e\n"
        } finally {
            runOnMainSync {
                config.adBlockListURL.value = originalUrl
                check(config.prefs.edit().putString(Config.ADBLOCK_LIST_URL_KEY, originalUrl).commit())
                model?.clear()
            }
        }
        finish(resultCode, Bundle().apply { putString("stream", result) })
    }
}
