@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.fambokki.lemiespese

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val EUR: NumberFormat = NumberFormat.getCurrencyInstance(Locale.ITALY)
fun euro(v: Double): String = EUR.format(v)
private fun maiuscola(s: String) = s.replaceFirstChar { it.titlecase(Locale.ITALIAN) }
private val fMese = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ITALIAN)
private val fGiorno = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALIAN)
private val fData = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ITALIAN)

@Composable
private fun Categoria.tinta(): Color = if (isSystemInDarkTheme()) lerp(colore, Color.White, 0.35f) else colore

private sealed interface Riga {
    data class Giorno(val data: String, val totale: Double) : Riga
    data class Voce(val spesa: Spesa) : Riga
}

@Composable
fun SchermataSpese(vm: SpeseViewModel = viewModel()) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }

    var mese by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val ym = YearMonth.parse(mese)
    var filtro by rememberSaveable { mutableStateOf("") }
    var cerca by rememberSaveable { mutableStateOf("") }
    var inModifica by remember { mutableStateOf<Spesa?>(null) }
    var moduloAperto by remember { mutableStateOf(false) }
    var dialogBudget by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }

    // indice per mese, ricalcolato solo quando cambiano i dati
    val perMese = remember(vm.spese) { vm.spese.groupBy { it.mese } }
    val correnti = perMese[mese].orEmpty()
    val totale = correnti.sumOf { it.importo }
    val totPrec = perMese[ym.minusMonths(1).toString()].orEmpty().sumOf { it.importo }

    fun messaggio(t: String) = scope.launch {
        snack.currentSnackbarData?.dismiss(); snack.showSnackbar(t)
    }

    // ---- aggiornamenti dall'app ----
    var agg by remember { mutableStateOf<Aggiornamento?>(null) }
    var progresso by remember { mutableStateOf<Float?>(null) }
    val versione = remember { Aggiornamenti.versioneInstallata(ctx) }
    LaunchedEffect(Unit) { agg = Aggiornamenti.cerca(ctx) }
    fun avviaAggiornamento() {
        val a = agg ?: return
        if (progresso != null) return
        if (!Aggiornamenti.puoInstallare(ctx)) {
            Aggiornamenti.apriPermesso(ctx)
            messaggio("Consenti l'installazione da questa app, poi tocca di nuovo Aggiorna")
            return
        }
        scope.launch {
            progresso = 0f
            val f = Aggiornamenti.scarica(ctx, a) { progresso = it }
            progresso = null
            if (f == null) messaggio("Download non riuscito, riprova") else Aggiornamenti.installa(ctx, f)
        }
    }

    // ---- file: esporta / importa ----
    var daScrivere by remember { mutableStateOf("") }
    fun scrivi(uri: android.net.Uri?) {
        if (uri == null) return
        val testo = daScrivere
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(testo.toByteArray()) } }.isSuccess
            }
            messaggio(if (ok) "File salvato" else "Salvataggio non riuscito")
        }
    }
    val salvaCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { scrivi(it) }
    val salvaBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { scrivi(it) }
    val apri = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val testo = withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
            }
            if (testo == null) { messaggio("Impossibile leggere il file"); return@launch }
            val backup = if (testo.trimStart('\uFEFF', ' ', '\n', '\r').startsWith("{")) leggiBackup(testo) else null
            val n = if (backup != null) { vm.importa(backup.first, backup.second); backup.first.size }
            else leggiCsv(testo).also { if (it.isNotEmpty()) vm.importa(it) }.size
            messaggio(if (n == 0) "Nessuna spesa valida nel file" else "$n spese importate")
        }
    }

    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val lista = rememberLazyListState()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Le mie spese") },
                actions = {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Altre azioni") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Budget mensile") },
                            leadingIcon = { Icon(Icons.Rounded.Savings, null) },
                            onClick = { menu = false; dialogBudget = true })
                        DropdownMenuItem(
                            text = { Text("Esporta CSV del mese") },
                            leadingIcon = { Icon(Icons.Rounded.FileDownload, null) },
                            onClick = {
                                menu = false; daScrivere = "\uFEFF" + csvMese(correnti)
                                salvaCsv.launch("spese-$mese.csv")
                            })
                        DropdownMenuItem(
                            text = { Text("Salva backup completo") },
                            leadingIcon = { Icon(Icons.Rounded.Backup, null) },
                            onClick = {
                                menu = false; daScrivere = backupJson(vm.spese, vm.budget)
                                salvaBackup.launch("spese-backup-${LocalDate.now()}.json")
                            })
                        DropdownMenuItem(
                            text = { Text("Cerca aggiornamenti") },
                            leadingIcon = { Icon(Icons.Rounded.SystemUpdate, null) },
                            onClick = {
                                menu = false
                                scope.launch {
                                    val a = Aggiornamenti.cerca(ctx); agg = a
                                    messaggio(if (a == null) "Hai già l'ultima versione ($versione)" else "Disponibile la versione ${a.versione}")
                                }
                            })
                        DropdownMenuItem(
                            text = { Text("Importa backup o CSV") },
                            leadingIcon = { Icon(Icons.Rounded.FileUpload, null) },
                            onClick = { menu = false; apri.launch(arrayOf("application/json", "text/*", "*/*")) })
                    }
                },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { inModifica = null; moduloAperto = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Nuova spesa") },
                expanded = !lista.canScrollBackward || !lista.isScrollInProgress,
            )
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        val q = cerca.trim().lowercase(Locale.ITALIAN)
        val visibili = remember(correnti, filtro, q) {
            correnti.filter {
                (filtro.isEmpty() || it.cat == filtro) &&
                    (q.isEmpty() || it.nota.lowercase(Locale.ITALIAN).contains(q) || it.cat.lowercase(Locale.ITALIAN).contains(q))
            }.sortedWith(compareByDescending<Spesa> { it.data }.thenByDescending { it.ts })
        }
        val righe = remember(visibili) {
            buildList<Riga> {
                visibili.groupBy { it.data }.forEach { (d, l) ->
                    add(Riga.Giorno(d, l.sumOf { it.importo })); l.forEach { add(Riga.Voce(it)) }
                }
            }
        }
        val perCat = remember(correnti) {
            correnti.groupBy { it.cat }.mapValues { e -> e.value.sumOf { it.importo } }.toList().sortedByDescending { it.second }
        }

        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            agg?.let { a ->
                item(key = "aggiornamento") { CartaAggiornamento(a, progresso) { avviaAggiornamento() } }
            }
            item(key = "mese") {
                SelettoreMese(ym, { mese = ym.minusMonths(1).toString() }, { mese = ym.plusMonths(1).toString() })
            }
            item(key = "totale") {
                CartaTotale(ym, correnti.size, totale, totPrec, vm.budget) { dialogBudget = true }
            }
            item(key = "categorie") {
                CartaCategorie(perCat, totale, filtro) { filtro = if (filtro == it) "" else it }
            }
            item(key = "giorni") { CartaGiorni(ym, correnti) }
            item(key = "cerca") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Movimenti", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                    TextField(
                        value = cerca, onValueChange = { cerca = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Cerca nelle note o categorie") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        trailingIcon = {
                            if (cerca.isNotEmpty()) IconButton(onClick = { cerca = "" }) { Icon(Icons.Rounded.Close, "Cancella") }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                    )
                    if (perCat.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(selected = filtro.isEmpty(), onClick = { filtro = "" }, label = { Text("Tutte") }) }
                        items(perCat.map { it.first }) { nome ->
                            val c = categoria(nome)
                            FilterChip(
                                selected = filtro == nome, onClick = { filtro = if (filtro == nome) "" else nome },
                                label = { Text(c.breve) },
                                leadingIcon = { Icon(c.icona, null, Modifier.size(18.dp), tint = c.tinta()) },
                            )
                        }
                    }
                }
            }
            if (righe.isEmpty()) item(key = "vuoto") {
                Text(
                    if (!vm.caricato) "Caricamento…"
                    else if (correnti.isEmpty()) "Nessuna spesa in questo mese.\nTocca “Nuova spesa” per iniziare."
                    else "Nessun movimento corrisponde ai filtri.",
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(righe, key = { r -> if (r is Riga.Voce) r.spesa.id else "g" + (r as Riga.Giorno).data }) { r ->
                when (r) {
                    is Riga.Giorno -> {
                        val (a, m, g) = r.data.split('-').map { it.toInt() }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp)) {
                            Text(maiuscola(LocalDate.of(a, m, g).format(fGiorno)), style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(euro(r.totale), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    is Riga.Voce -> VoceSpesa(
                        s = r.spesa,
                        onTap = { inModifica = r.spesa; moduloAperto = true },
                        onElimina = {
                            val s = r.spesa
                            vm.elimina(s.id)
                            scope.launch {
                                snack.currentSnackbarData?.dismiss()
                                val esito = snack.showSnackbar("Eliminata: ${s.nota.ifEmpty { s.cat }} ${euro(s.importo)}", "Annulla", duration = SnackbarDuration.Short)
                                if (esito == SnackbarResult.ActionPerformed) vm.salvaSpesa(s)
                            }
                        },
                    )
                }
            }
            item(key = "versione") {
                Text("Le mie spese $versione · dati solo su questo telefono", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
            }
        }
    }

    if (moduloAperto) {
        val oggi = LocalDate.now()
        val dataIniziale = inModifica?.data ?: (if (YearMonth.from(oggi) == ym) oggi else ym.atDay(1)).toString()
        ModuloSpesa(
            iniziale = inModifica,
            dataIniziale = dataIniziale,
            onChiudi = { moduloAperto = false },
            onSalva = { s ->
                vm.salvaSpesa(s); moduloAperto = false
                mese = s.mese
                messaggio(if (inModifica != null) "Modifica salvata" else "Aggiunta: ${euro(s.importo)} · ${s.cat}")
            },
            onElimina = inModifica?.let { s ->
                {
                    moduloAperto = false; vm.elimina(s.id)
                    scope.launch {
                        snack.currentSnackbarData?.dismiss()
                        if (snack.showSnackbar("Spesa eliminata", "Annulla", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) vm.salvaSpesa(s)
                    }
                }
            },
        )
    }

    if (dialogBudget) DialogBudget(vm.budget, { dialogBudget = false }) { vm.impostaBudget(it); dialogBudget = false }
}

@Composable
private fun SelettoreMese(ym: YearMonth, onPrec: () -> Unit, onSucc: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        FilledTonalIconButton(onClick = onPrec) { Icon(Icons.Rounded.ChevronLeft, "Mese precedente") }
        Text(maiuscola(ym.format(fMese)), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = onSucc) { Icon(Icons.Rounded.ChevronRight, "Mese successivo") }
    }
}

@Composable
private fun CartaTotale(ym: YearMonth, n: Int, totale: Double, totPrec: Double, budget: Double, onBudget: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val oggi = LocalDate.now()
    val giorni = when {
        YearMonth.from(oggi) == ym -> oggi.dayOfMonth
        ym.isAfter(YearMonth.from(oggi)) -> 1
        else -> ym.lengthOfMonth()
    }
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer)) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Totale speso", style = MaterialTheme.typography.labelLarge)
            Text(euro(totale), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Dato("Movimenti", n.toString(), Modifier.weight(1f))
                Dato("Al giorno", euro(totale / giorni), Modifier.weight(1.3f))
                val delta = if (totPrec > 0) ((totale - totPrec) / totPrec * 100).roundToInt() else null
                Dato("Vs mese prima", delta?.let { (if (it > 0) "+" else "") + "$it%" } ?: "—", Modifier.weight(1.3f),
                    colore = when { delta == null -> null; delta > 0 -> cs.error; else -> cs.primary })
            }
            if (budget > 0) {
                val p = (totale / budget).toFloat()
                LinearProgressIndicator(
                    progress = { p.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                    color = if (p > 1f) cs.error else cs.primary,
                    trackColor = cs.onPrimaryContainer.copy(alpha = 0.12f),
                    drawStopIndicator = {},
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (totale > budget) "Budget superato di ${euro(totale - budget)}"
                        else "Restano ${euro(budget - totale)} di ${euro(budget)}",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onBudget) { Text("Modifica") }
                }
            } else {
                OutlinedButton(onClick = onBudget) {
                    Icon(Icons.Rounded.Savings, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Imposta un budget mensile")
                }
            }
        }
    }
}

@Composable
private fun Dato(etichetta: String, valore: String, modifier: Modifier, colore: Color? = null) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(etichetta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(valore, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis, color = colore ?: MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun CartaCategorie(perCat: List<Pair<String, Double>>, totale: Double, filtro: String, onScegli: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Per categoria", style = MaterialTheme.typography.titleMedium)
            if (perCat.isEmpty()) {
                Text("Nessuna spesa in questo mese", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            val colori = perCat.map { categoria(it.first).tinta() }
            val traccia = cs.surfaceContainerHighest
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val sw = 18.dp.toPx()
                        val d = size.minDimension - sw * 1.3f
                        val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
                        drawArc(traccia, 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
                        var inizio = -90f
                        val gap = if (perCat.size > 1) 2.5f else 0f
                        perCat.forEachIndexed { i, (nome, v) ->
                            val ang = (v / totale * 360).toFloat()
                            drawArc(colori[i], inizio + gap / 2, max(ang - gap, 0.6f), false, tl, Size(d, d),
                                style = Stroke(if (nome == filtro) sw * 1.3f else sw, cap = StrokeCap.Butt))
                            inizio += ang
                        }
                    }
                    Text("${perCat.size}\n${if (perCat.size == 1) "categoria" else "categorie"}", textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    perCat.forEachIndexed { i, (nome, v) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (nome == filtro) cs.secondaryContainer else Color.Transparent)
                                .clickable { onScegli(nome) }.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(colori[i]))
                            Spacer(Modifier.width(8.dp))
                            Text(categoria(nome).breve, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${(v / totale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Text(euro(v), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaGiorni(ym: YearMonth, correnti: List<Spesa>) {
    val cs = MaterialTheme.colorScheme
    val n = ym.lengthOfMonth()
    val perGiorno = remember(correnti, ym) {
        DoubleArray(n).also { a -> correnti.forEach { s -> val g = s.data.takeLast(2).toIntOrNull() ?: 0; if (g in 1..n) a[g - 1] += s.importo } }
    }
    val max = perGiorno.maxOrNull() ?: 0.0
    val oggi = LocalDate.now()
    val giornoOggi = if (YearMonth.from(oggi) == ym) oggi.dayOfMonth - 1 else -1
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Andamento giornaliero", style = MaterialTheme.typography.titleMedium)
            if (max > 0) {
                val top = perGiorno.indices.maxByOrNull { perGiorno[it] } ?: 0
                Text("Giorno più caro: ${top + 1} · ${euro(perGiorno[top])}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            val vuoto = cs.surfaceContainerHighest; val pieno = cs.primary; val evid = cs.tertiary
            Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                val gap = 2.dp.toPx()
                val w = (size.width - gap * (n - 1)) / n
                for (i in 0 until n) {
                    val v = perGiorno[i]
                    val h = if (max > 0) max(4.dp.toPx(), (v / max * size.height).toFloat()) else 4.dp.toPx()
                    drawRoundRect(
                        color = if (i == giornoOggi) evid else if (v > 0) pieno else vuoto,
                        topLeft = Offset(i * (w + gap), size.height - h), size = Size(w, h),
                        cornerRadius = CornerRadius(w / 2, w / 2),
                    )
                }
            }
            Row(Modifier.fillMaxWidth()) {
                for (i in 1..n) Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (i == 1 || i % 5 == 0) Text("$i", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun IconaCategoria(c: Categoria, dim: Int = 44) {
    val t = c.tinta()
    Box(Modifier.size(dim.dp).clip(RoundedCornerShape((dim * 0.32f).dp)).background(t.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(c.icona, null, tint = t, modifier = Modifier.size((dim * 0.5f).dp))
    }
}

@Composable
private fun VoceSpesa(s: Spesa, onTap: () -> Unit, onElimina: () -> Unit) {
    val stato = rememberSwipeToDismissBoxState(confirmValueChange = {
        if (it == SwipeToDismissBoxValue.EndToStart) { onElimina(); true } else false
    })
    val c = categoria(s.cat)
    SwipeToDismissBox(
        state = stato,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { Icon(Icons.Rounded.Delete, "Elimina", tint = MaterialTheme.colorScheme.onErrorContainer) }
        },
    ) {
        Surface(onClick = onTap, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ListItem(
                headlineContent = { Text(s.nota.ifEmpty { s.cat }, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium) },
                supportingContent = { Text(s.cat) },
                leadingContent = { IconaCategoria(c) },
                trailingContent = { Text("−" + euro(s.importo), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        }
    }
}

@Composable
private fun ModuloSpesa(
    iniziale: Spesa?, dataIniziale: String,
    onChiudi: () -> Unit, onSalva: (Spesa) -> Unit, onElimina: (() -> Unit)?,
) {
    val foglio = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var importo by remember { mutableStateOf(iniziale?.importo?.let { String.format(Locale.ITALY, "%.2f", it) } ?: "") }
    var cat by remember { mutableStateOf(iniziale?.cat ?: CATEGORIE[0].nome) }
    var data by remember { mutableStateOf(dataIniziale) }
    var nota by remember { mutableStateOf(iniziale?.nota ?: "") }
    var errore by remember { mutableStateOf(false) }
    var calendario by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { if (iniziale == null) { delay(250); runCatching { focus.requestFocus() } } }

    fun salva() {
        val v = leggiImporto(importo)
        if (v == null || v <= 0) { errore = true; return }
        onSalva(Spesa(iniziale?.id ?: nuovoId(), v, cat, data, nota.trim().take(120), iniziale?.ts ?: System.currentTimeMillis()))
    }

    ModalBottomSheet(onDismissRequest = onChiudi, sheetState = foglio) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(if (iniziale == null) "Nuova spesa" else "Modifica spesa", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = importo, onValueChange = { importo = it; errore = false },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                label = { Text("Importo") }, prefix = { Text("€ ") },
                textStyle = MaterialTheme.typography.headlineMedium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, isError = errore,
                supportingText = { if (errore) Text("Inserisci un importo valido, es. 12,50") },
            )
            Text("Categoria", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                CATEGORIE.forEach { c ->
                    FilterChip(
                        selected = cat == c.nome, onClick = { cat = c.nome },
                        label = { Text(c.breve) },
                        leadingIcon = { Icon(c.icona, null, Modifier.size(18.dp), tint = if (cat == c.nome) MaterialTheme.colorScheme.onSecondaryContainer else c.tinta()) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { calendario = true }) {
                    Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Text(LocalDate.parse(data).format(fData))
                }
            }
            OutlinedTextField(
                value = nota, onValueChange = { if (it.length <= 120) nota = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Nota (facoltativa)") },
                placeholder = { Text("es. bolletta luce") }, singleLine = true,
            )
            Button(onClick = { salva() }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (iniziale == null) "Aggiungi spesa" else "Salva modifiche")
            }
            if (onElimina != null) TextButton(onClick = onElimina, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error); Spacer(Modifier.width(8.dp))
                Text("Elimina spesa", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (calendario) {
        val stato = rememberDatePickerState(initialSelectedDateMillis = LocalDate.parse(data).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { calendario = false },
            confirmButton = {
                TextButton(onClick = {
                    stato.selectedDateMillis?.let { data = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }
                    calendario = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { calendario = false }) { Text("Annulla") } },
        ) { DatePicker(state = stato) }
    }
}

@Composable
private fun DialogBudget(attuale: Double, onChiudi: () -> Unit, onSalva: (Double) -> Unit) {
    var testo by remember { mutableStateOf(if (attuale > 0) String.format(Locale.ITALY, "%.2f", attuale) else "") }
    AlertDialog(
        onDismissRequest = onChiudi,
        icon = { Icon(Icons.Rounded.Savings, null) },
        title = { Text("Budget mensile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quanto vuoi spendere al massimo ogni mese? Lascia vuoto per non usare un budget.")
                OutlinedTextField(
                    value = testo, onValueChange = { testo = it }, prefix = { Text("€ ") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSalva(leggiImporto(testo)?.let { abs(it) } ?: 0.0) }) { Text("Salva") } },
        dismissButton = { TextButton(onClick = onChiudi) { Text("Annulla") } },
    )
}

@Composable
private fun CartaAggiornamento(a: Aggiornamento, progresso: Float?, onAggiorna: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdate, null)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Aggiornamento disponibile", style = MaterialTheme.typography.titleMedium)
                    Text("Versione ${a.versione} · le spese restano", style = MaterialTheme.typography.bodySmall)
                }
                if (progresso == null) Button(onClick = onAggiorna) { Text("Aggiorna") }
            }
            if (progresso != null) {
                LinearProgressIndicator(progress = { progresso }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), drawStopIndicator = {})
                Text("Download in corso… ${(progresso * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
