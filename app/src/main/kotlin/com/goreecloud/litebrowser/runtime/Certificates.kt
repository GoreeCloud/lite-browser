package com.goreecloud.litebrowser.runtime

import android.net.http.SslCertificate
import android.os.Build
import java.security.MessageDigest

/** SHA-256 of the whole certificate, or null if the engine won't show it. */
fun certificatePrint(c: SslCertificate?): String? {
    val der = c?.let { if (Build.VERSION.SDK_INT >= 29) it.x509Certificate?.encoded else SslCertificate.saveState(it)?.getByteArray("x509-certificate") } ?: return null
    return MessageDigest.getInstance("SHA-256").digest(der).joinToString("") { "%02x".format(it) }
}
