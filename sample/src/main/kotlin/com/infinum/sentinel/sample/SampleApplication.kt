package com.infinum.sentinel.sample

import android.app.Application
import android.os.Build
import com.infinum.sentinel.Sentinel
import com.infinum.sentinel.ui.tools.AnnotationsTool
import com.infinum.sentinel.ui.tools.AppGalleryTool
import com.infinum.sentinel.ui.tools.CertificateTool
import com.infinum.sentinel.ui.tools.ChuckerTool
import com.infinum.sentinel.ui.tools.CollarTool
import com.infinum.sentinel.ui.tools.DbInspectorTool
import com.infinum.sentinel.ui.tools.DeepLinkTool
import com.infinum.sentinel.ui.tools.GooglePlayTool
import com.infinum.sentinel.ui.tools.LeakCanaryTool
import com.infinum.sentinel.ui.tools.NetworkEmulatorTool
import com.infinum.sentinel.ui.tools.NetworkProxyTool
import com.infinum.sentinel.ui.tools.ShowkaseTool
import com.infinum.sentinel.ui.tools.TimberTool
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

class SampleApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        Sentinel.watch(getWatchedTools(), mapOf("ENCRYPTED_SHARED_PREFERENCES" to emptyList()))

        // Initialize API client for network emulator demo
        ApiClient.initialize(this)
    }

    private fun getWatchedTools(): Set<Sentinel.Tool> {
        val tools = mutableSetOf<Sentinel.Tool>()
        tools.add(AnnotationsTool())
        tools.add(ChuckerTool())
        tools.add(CollarTool())
        tools.add(DbInspectorTool())
        tools.add(LeakCanaryTool())
        tools.add(NetworkEmulatorTool())
        tools.add(NetworkProxyTool())
        tools.add(AppGalleryTool(appId = "102016595"))
        tools.add(GooglePlayTool())
        tools.add(TimberTool(allowedTags = listOf("Main")))
        tools.add(ShowkaseTool(SampleShowkaseRootModule::class))
        tools.add(
            DeepLinkTool(
                exampleLinks =
                listOf(
                    DeepLinkTool.ExampleLink("sentinelsample://catalog/product/123?ref=sentinel", "Product 123"),
                    // A domain the sample doesn't declare, to show the "Not registered" status on Android 12+.
                    DeepLinkTool.ExampleLink("https://example.org/promo?code=SUMMER", "Promo on an undeclared domain"),
                ),
            ),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            tools.add(CertificateTool(userCertificates = loadDebugCertificates()))
        }
        return tools
    }

    private fun loadDebugCertificates(): List<X509Certificate> {
        val factory = CertificateFactory.getInstance("X.509")
        return listOf(
            "stackexchange.pem",
            "selfsigned_knobtviker.cert",
        ).map { assets.open(it) }
            .map { factory.generateCertificate(it) as X509Certificate }
    }
}
