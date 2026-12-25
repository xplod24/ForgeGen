package com.example.forgegen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import javax.xml.parsers.DocumentBuilderFactory

/** HTTPS to a server with its owner's own certificate (3.12.0): whom the app trusts, and what a failed test says. */
class OwnCertificateTest {
    private val config =
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(File("src/main/res/xml/network_security.xml"))
            .documentElement

    private fun Element.all(tag: String): List<Element> {
        val nodes = getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    @Test
    fun `any server may use a certificate installed on the phone`() {
        val base = config.all("base-config").single()
        assertEquals(listOf("system", "user"), base.all("certificates").map { it.getAttribute("src") })
        assertEquals("true", base.getAttribute("cleartextTrafficPermitted")) // http:// servers keep working
    }

    @Test
    fun `updates from GitHub trust only the phone's system certificates`() {
        val github = config.all("domain-config").single()
        assertEquals(listOf("github.com", "githubusercontent.com"), github.all("domain").map { it.textContent.trim() })
        assertTrue(github.all("domain").all { it.getAttribute("includeSubdomains") == "true" })
        assertEquals(listOf("system"), github.all("certificates").map { it.getAttribute("src") })
        assertEquals("false", github.getAttribute("cleartextTrafficPermitted"))
    }

    @Test
    fun `no certificate and no server name is built into the app`() {
        assertTrue(config.all("certificates").none { it.getAttribute("src").startsWith("@") })
        val raw = File("src/main/res/raw").listFiles().orEmpty()
        assertTrue(raw.none { it.extension in setOf("der", "cer", "crt", "pem") })
    }

    @Test
    fun `an unknown certificate is named as the problem, with what to do`() {
        val error =
            SSLHandshakeException("java.security.cert.CertPathValidatorException: Trust anchor for certification path not found.")
                .apply { initCause(CertificateException(CertPathValidatorException("Trust anchor for certification path not found."))) }
        assertEquals(
            "The phone does not trust this server's certificate. Install its CA certificate in Android's security settings.",
            noAnswerReason(error),
        )
    }

    @Test
    fun `other failures keep their own message`() {
        assertEquals(
            "No answer (Failed to connect to /10.0.0.2:7860)",
            noAnswerReason(ConnectException("Failed to connect to /10.0.0.2:7860")),
        )
        // The certificate is known but made for another name: installing it again would not help.
        assertEquals("No answer (Hostname a not verified)", noAnswerReason(SSLPeerUnverifiedException("Hostname a not verified")))
        // Not a certificate problem, for example https:// on a port that speaks plain http.
        assertEquals(
            "No answer (Unable to parse TLS packet header)",
            noAnswerReason(SSLHandshakeException("Unable to parse TLS packet header")),
        )
        assertEquals("No answer (IOException)", noAnswerReason(IOException()))
    }
}
