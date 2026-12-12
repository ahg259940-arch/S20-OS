package com.s20os.app

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NexusRuntimeIntegrationTest {
    @Test
    fun embeddedCoreStartsBehindPerInstallTokenAndServesItsInterface() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val token = awaitRuntime()
            assertTrue("Device token should be generated per installation", token.length >= 40)

            val denied = request("/api/health")
            assertEquals(401, denied.first)
            assertEquals("device_token_required", JSONObject(denied.second).getJSONObject("error").getString("code"))

            val (status, body) = request("/api/health", token)
            assertEquals(200, status)
            assertEquals("N.E.X.U.S.", JSONObject(body).getString("identity"))
            assertEquals("not_invoked", JSONObject(body).getString("provider"))

            val (pageStatus, page) = request("/")
            assertEquals(200, pageStatus)
            assertTrue(page.contains("N.E.X.U.S."))
            assertEquals(200, request("/app.js").first)
            assertEquals(200, request("/app.css").first)

            scenario.onActivity { activity ->
                activity.setContent { NexusEmbeddedScreen() }
            }
            assertTrue("N.E.X.U.S. interface should load inside the WebView", awaitWebViewInterface(scenario))
        }
    }

    private fun awaitWebViewInterface(scenario: ActivityScenario<MainActivity>): Boolean {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            val webViewRef = AtomicReference<WebView?>()
            val webUrlRef = AtomicReference<String?>()
            scenario.onActivity { activity ->
                val view = findWebView(activity.window.decorView)
                webViewRef.set(view)
                webUrlRef.set(view?.url)
            }
            val webView = webViewRef.get()
            if (webView != null && webUrlRef.get()?.startsWith("http://127.0.0.1:4318/") == true) {
                val result = AtomicReference<String?>()
                val latch = CountDownLatch(1)
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    webView.evaluateJavascript(
                        "document.readyState + '|' + document.title + '|' + document.body.innerText.includes('N.E.X.U.S.')"
                    ) { value -> result.set(value); latch.countDown() }
                }
                if (latch.await(2, TimeUnit.SECONDS) && result.get()?.contains("N.E.X.U.S.") == true) return true
            }
            Thread.sleep(250)
        }
        return false
    }

    private fun findWebView(view: View): WebView? {
        if (view is WebView) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) findWebView(view.getChildAt(index))?.let { return it }
        }
        return null
    }

    private fun awaitRuntime(): String {
        val deadline = System.currentTimeMillis() + 35_000
        while (System.currentTimeMillis() < deadline) {
            try {
                val token = NexusRuntime.tokenForInstrumentation()
                if (request("/api/health", token).first == 200) return token
            } catch (_error: Exception) {
                Thread.sleep(250)
            }
        }
        throw AssertionError("Embedded N.E.X.U.S. runtime did not start")
    }

    private fun request(path: String, token: String? = null): Pair<Int, String> {
        val connection = URL("http://127.0.0.1:4318$path").openConnection() as HttpURLConnection
        connection.connectTimeout = 5_000
        connection.readTimeout = 10_000
        if (token != null) connection.setRequestProperty("X-Nexus-Device-Token", token)
        val status = connection.responseCode
        val stream = if (status >= 400) connection.errorStream else connection.inputStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        connection.disconnect()
        return status to body
    }
}
