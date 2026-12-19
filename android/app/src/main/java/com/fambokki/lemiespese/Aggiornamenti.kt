package com.fambokki.lemiespese

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Nuova versione trovata su GitHub (release "android-v1.0.N"). */
data class Aggiornamento(val versione: String, val codice: Long, val url: String)

object Aggiornamenti {
    private const val API = "https://api.github.com/repos/Fambokki/Spese/releases?per_page=30"

    fun codiceInstallato(ctx: Context): Long = try {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        PackageInfoCompat.getLongVersionCode(info)
    } catch (e: Exception) { 0L }

    fun versioneInstallata(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
    } catch (e: Exception) { "?" }

    /** Legge solo l'elenco delle versioni su GitHub: nessun dato personale lascia il telefono. */
    suspend fun cerca(ctx: Context): Aggiornamento? = withContext(Dispatchers.IO) {
        val c = URL(API).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000; c.readTimeout = 15_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "LeMieSpese-Android")
            if (c.responseCode != 200) return@withContext null
            val arr = JSONArray(c.inputStream.bufferedReader().use { it.readText() })
            var migliore: Aggiornamento? = null
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                val tag = r.optString("tag_name")
                if (!tag.startsWith("android-v") || r.optBoolean("draft") || r.optBoolean("prerelease")) continue
                val ver = tag.removePrefix("android-v")
                val codice = ver.substringAfterLast('.').toLongOrNull() ?: continue
                val assets = r.optJSONArray("assets") ?: continue
                val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk") } ?: continue
                if (migliore == null || codice > migliore.codice)
                    migliore = Aggiornamento(ver, codice, apk.optString("browser_download_url"))
            }
            migliore?.takeIf { it.codice > codiceInstallato(ctx) }
        } catch (e: Exception) { null } finally { c.disconnect() }
    }

    /** Scarica l'APK nella cache, segnalando l'avanzamento (0..1). */
    suspend fun scarica(ctx: Context, a: Aggiornamento, avanzamento: (Float) -> Unit): File? = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "aggiornamenti").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val dest = File(dir, "le-mie-spese-${a.versione}.apk")
        try {
            val c = apri(URL(a.url)) ?: return@withContext null
            val totale = c.contentLengthLong
            c.inputStream.use { inp ->
                dest.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024); var letti = 0L; var ultimo = -1
                    while (true) {
                        val n = inp.read(buf); if (n < 0) break
                        out.write(buf, 0, n); letti += n
                        val pct = if (totale > 0) (letti * 100 / totale).toInt() else -1
                        if (pct != ultimo) { ultimo = pct; withContext(Dispatchers.Main) { avanzamento((pct / 100f).coerceIn(0f, 1f)) } }
                    }
                }
            }
            c.disconnect()
            dest
        } catch (e: Exception) { dest.delete(); null }
    }

    /** Apre la connessione seguendo i reindirizzamenti di GitHub. */
    private fun apri(inizio: URL): HttpURLConnection? {
        var url = inizio
        repeat(6) {
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000; c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "LeMieSpese-Android")
            val code = c.responseCode
            if (code in 300..399) {
                val dove = c.getHeaderField("Location"); c.disconnect()
                if (dove == null) return null
                url = URL(url, dove)
            } else if (code == 200) {
                return c
            } else { c.disconnect(); return null }
        }
        return null
    }

    fun puoInstallare(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ctx.packageManager.canRequestPackageInstalls()

    fun apriPermesso(ctx: Context) {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Apre l'installer di Android: l'utente conferma con "Aggiorna", le spese restano. */
    fun installa(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", apk)
        ctx.startActivity(Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
