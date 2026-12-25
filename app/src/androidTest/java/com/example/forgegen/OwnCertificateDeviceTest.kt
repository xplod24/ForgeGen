package com.example.forgegen

import android.net.http.X509TrustManagerExtensions
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.security.KeyStore
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * A server certificate of the owner's own CA, installed on the phone (3.12.0), as Android itself reads the app's
 * network_security.xml. ui-checks.yml installs assets/own-ca.pem as a user's CA before the tests and says so with the
 * argument ownCa=true; without it the test is skipped (only a rooted emulator can install a CA from a script). The
 * certificates are made for this test, their private keys were thrown away.
 */
class OwnCertificateDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val ca = certificate("own-ca.pem")
    private val server = certificate("own-server.pem")

    private fun certificate(name: String): X509Certificate =
        instrumentation.context.assets.open(name).use {
            CertificateFactory.getInstance("X.509").generateCertificate(it) as X509Certificate
        }

    private val trust =
        X509TrustManagerExtensions(
            TrustManagerFactory
                .getInstance(TrustManagerFactory.getDefaultAlgorithm())
                .apply { init(null as KeyStore?) }
                .trustManagers
                .filterIsInstance<X509TrustManager>()
                .single(),
        )

    @Before fun theCaIsInstalled() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("ownCa") == "true")
        val alias = KeyStore.getInstance("AndroidCAStore").apply { load(null) }.getCertificateAlias(ca)
        assertTrue("Not a user's CA: $alias", alias.orEmpty().startsWith("user:"))
    }

    @Test fun anyServerMayUseIt() {
        for (host in listOf("forge.example.test", "forge.lan", "192.168.1.90")) {
            assertEquals(host, ca, trust.checkServerTrusted(arrayOf(server), "ECDHE_ECDSA", host).last())
        }
    }

    @Test fun gitHubMayNot() {
        for (host in listOf("github.com", "api.github.com", "release-assets.githubusercontent.com")) {
            try {
                trust.checkServerTrusted(arrayOf(server), "ECDHE_ECDSA", host)
            } catch (_: CertificateException) {
                continue // as it should be: updates trust only the system's certificates
            }
            fail("$host was accepted")
        }
    }
}
