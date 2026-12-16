package com.fambokki.lemiespese

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToLong

data class Spesa(
    val id: String,
    val importo: Double,
    val cat: String,
    val data: String, // AAAA-MM-GG
    val nota: String,
    val ts: Long,
) {
    val mese: String get() = data.take(7)
}

fun nuovoId(): String = java.lang.Long.toString(System.currentTimeMillis(), 36) +
    java.lang.Long.toString((Math.random() * 1e9).toLong(), 36)

fun arrotonda(v: Double): Double = (v * 100).roundToLong() / 100.0

/** "12,50", "1.234,5", "12.5", "€ 3" -> numero; null se non valido */
fun leggiImporto(testo: String): Double? {
    var t = testo.trim().replace("€", "").replace(" ", "")
    if (t.contains(',')) t = t.replace(".", "").replace(',', '.')
    val n = t.toDoubleOrNull() ?: return null
    return if (n.isFinite()) arrotonda(n) else null
}

fun pulisci(o: JSONObject): Spesa? {
    val data = o.optString("data").take(10)
    if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(data)) return null
    val nome = o.optString("cat")
    return Spesa(
        id = o.optString("id").ifEmpty { nuovoId() },
        importo = arrotonda(o.optDouble("importo", 0.0).let { if (it.isNaN()) 0.0 else it }),
        cat = if (CATEGORIE.any { it.nome == nome }) nome else "Altro",
        data = data,
        nota = o.optString("nota").take(120),
        ts = o.optLong("ts", 0L),
    )
}

fun Spesa.toJson(): JSONObject = JSONObject()
    .put("id", id).put("importo", importo).put("cat", cat)
    .put("data", data).put("nota", nota).put("ts", ts)

/** Stesso formato del file della versione Windows (spese.json). */
fun backupJson(spese: List<Spesa>, budget: Double): String {
    val arr = JSONArray()
    spese.forEach { arr.put(it.toJson()) }
    return JSONObject().put("versione", 1).put("budget", budget).put("spese", arr).toString()
}

fun leggiBackup(testo: String): Pair<List<Spesa>, Double>? = try {
    val o = JSONObject(testo)
    val arr = o.optJSONArray("spese") ?: JSONArray()
    val l = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::pulisci) }
    l to o.optDouble("budget", 0.0).let { if (it.isNaN()) 0.0 else it }
} catch (e: Exception) { null }

/** CSV "Data;Categoria;Importo;Nota" come quello copiato dalla versione Windows. */
fun leggiCsv(testo: String): List<Spesa> {
    val righe = testo.removePrefix("\uFEFF").lines().filter { it.isNotBlank() }
    if (righe.isEmpty()) return emptyList()
    val sep = if (righe[0].contains(';')) ';' else ','
    fun dividi(l: String): List<String> {
        val out = mutableListOf<String>(); val sb = StringBuilder(); var dentro = false; var i = 0
        while (i < l.length) {
            val c = l[i]
            when {
                c == '"' && dentro && i + 1 < l.length && l[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> dentro = !dentro
                c == sep && !dentro -> { out.add(sb.toString().trim()); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString().trim()); return out
    }
    val inizio = if (righe[0].contains("data", ignoreCase = true)) 1 else 0
    val now = System.currentTimeMillis()
    return righe.drop(inizio).mapIndexedNotNull { n, r ->
        val c = dividi(r)
        val d = c.getOrNull(0) ?: return@mapIndexedNotNull null
        val data = Regex("""^(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})$""").find(d)?.let {
            val (g, m, a) = it.destructured; "%s-%02d-%02d".format(a, m.toInt(), g.toInt())
        } ?: Regex("""^\d{4}-\d{2}-\d{2}""").find(d)?.value ?: return@mapIndexedNotNull null
        val imp = leggiImporto(c.getOrNull(2) ?: "") ?: return@mapIndexedNotNull null
        if (imp <= 0) return@mapIndexedNotNull null
        val nome = c.getOrNull(1) ?: ""
        Spesa(nuovoId() + n, imp, if (CATEGORIE.any { it.nome == nome }) nome else "Altro", data, c.getOrNull(3)?.take(120) ?: "", now + n)
    }
}

fun csvMese(spese: List<Spesa>): String {
    fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
    return (listOf("Data;Categoria;Importo;Nota") + spese.sortedBy { it.data }.map {
        val (a, m, g) = it.data.split('-')
        listOf("$g/$m/$a", q(it.cat), String.format(Locale.ITALY, "%.2f", it.importo), q(it.nota)).joinToString(";")
    }).joinToString("\r\n")
}

class SpeseViewModel(app: Application) : AndroidViewModel(app) {
    private val file = File(app.filesDir, "spese.json")
    private val lock = Mutex()

    var spese by mutableStateOf<List<Spesa>>(emptyList()); private set
    var budget by mutableStateOf(0.0); private set
    var caricato by mutableStateOf(false); private set

    init {
        viewModelScope.launch {
            val letto = withContext(Dispatchers.IO) {
                if (file.exists()) leggiBackup(file.readText()) else null
            }
            if (letto != null) { spese = letto.first; budget = letto.second }
            caricato = true
        }
    }

    private fun salva() {
        val s = spese; val b = budget
        viewModelScope.launch(Dispatchers.IO) {
            lock.withLock {
                val tmp = File(file.path + ".tmp")
                tmp.writeText(backupJson(s, b))
                if (!tmp.renameTo(file)) { file.writeText(tmp.readText()); tmp.delete() }
            }
        }
    }

    fun salvaSpesa(s: Spesa) { spese = spese.filter { it.id != s.id } + s; salva() }
    fun elimina(id: String) { spese = spese.filter { it.id != id }; salva() }
    fun impostaBudget(v: Double) { budget = if (v > 0) v else 0.0; salva() }

    /** Unisce spese importate: quelle con lo stesso id vengono sostituite. */
    fun importa(nuove: List<Spesa>, nuovoBudget: Double? = null) {
        val ids = nuove.map { it.id }.toSet()
        spese = spese.filter { it.id !in ids } + nuove
        if (nuovoBudget != null && nuovoBudget > 0) budget = nuovoBudget
        salva()
    }

    fun oggi(): String = LocalDate.now().toString()
}
