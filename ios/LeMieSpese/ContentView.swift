import SwiftUI
import UIKit
import Charts
import UniformTypeIdentifiers

struct VoceCat: Identifiable {
    let nome: String
    let totale: Double
    var id: String { nome }
}

struct ModuloAperto: Identifiable {
    let id = UUID()
    let spesa: Spesa?
    let data: Date
}

struct Avviso: Equatable {
    let id = UUID()
    let testo: String
    let annulla: Spesa?
}

struct ContentView: View {
    @Environment(Archivio.self) private var archivio

    @State private var mese = Mese.corrente
    @State private var filtro = ""
    @State private var cerca = ""
    @State private var modulo: ModuloAperto?
    @State private var budgetAperto = false
    @State private var budgetTesto = ""
    @State private var avviso: Avviso?

    @State private var esporta = false
    @State private var esportaDoc = TestoDoc(testo: "")
    @State private var esportaTipo: UTType = .commaSeparatedText
    @State private var esportaNome = ""
    @State private var importa = false
    @State private var nuovaVersione: Aggiornamenti.Versione?
    @Environment(\.openURL) private var openURL

    var body: some View {
        let correnti = archivio.delMese(mese.chiave)
        let totale = correnti.reduce(0) { $0 + $1.importo }
        let totPrec = archivio.delMese(mese.spostato(-1).chiave).reduce(0) { $0 + $1.importo }
        let perCat = Dictionary(grouping: correnti, by: \.cat)
            .map { VoceCat(nome: $0.key, totale: $0.value.reduce(0) { $0 + $1.importo }) }
            .sorted { $0.totale > $1.totale }
        let q = cerca.trimmingCharacters(in: .whitespaces).lowercased()
        let visibili = correnti
            .filter { (filtro.isEmpty || $0.cat == filtro) && (q.isEmpty || $0.nota.lowercased().contains(q) || $0.cat.lowercased().contains(q)) }
            .sorted { $0.data != $1.data ? $0.data > $1.data : $0.ts > $1.ts }
        let giorni = Dictionary(grouping: visibili, by: \.data).sorted { $0.key > $1.key }

        NavigationStack {
            List {
                if let v = nuovaVersione {
                    Section {
                        HStack(spacing: 14) {
                            Image(systemName: "arrow.down.app.fill")
                                .font(.title).foregroundStyle(Color.accentColor)
                            VStack(alignment: .leading, spacing: 2) {
                                Text("Aggiornamento disponibile").font(.headline)
                                Text("Versione \(v.nome) · le spese restano").font(.footnote).foregroundStyle(.secondary)
                            }
                            Spacer(minLength: 0)
                        }
                        Button {
                            apriSideStore(Aggiornamenti.linkInstallazione(v))
                        } label: {
                            Label("Aggiorna con SideStore", systemImage: "arrow.down.circle.fill").frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.borderedProminent)
                        .listRowSeparator(.hidden)
                    }
                }
                Section {
                    SelettoreMese(mese: $mese)
                        .listRowBackground(Color.clear)
                        .listRowInsets(EdgeInsets(top: 0, leading: 0, bottom: 8, trailing: 0))
                    CartaTotale(mese: mese, n: correnti.count, totale: totale, totPrec: totPrec, budget: archivio.budget) {
                        budgetTesto = archivio.budget > 0 ? String(format: "%.2f", archivio.budget).replacingOccurrences(of: ".", with: ",") : ""
                        budgetAperto = true
                    }
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets())
                }
                .listSectionSeparator(.hidden)

                if !perCat.isEmpty {
                    Section("Per categoria") {
                        GraficoCategorie(perCat: perCat, totale: totale, filtro: $filtro)
                    }
                    Section("Andamento giornaliero") {
                        GraficoGiorni(mese: mese, spese: correnti)
                    }
                    Section {
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                Chip(testo: "Tutte", simbolo: nil, colore: .accentColor, attivo: filtro.isEmpty) { filtro = "" }
                                ForEach(perCat) { v in
                                    let c = categoria(v.nome)
                                    Chip(testo: c.breve, simbolo: c.simbolo, colore: c.colore, attivo: filtro == v.nome) {
                                        filtro = filtro == v.nome ? "" : v.nome
                                    }
                                }
                            }
                            .padding(.horizontal, 20)
                        }
                        .listRowBackground(Color.clear)
                        .listRowInsets(EdgeInsets())
                    } header: {
                        Text("Movimenti")
                    }
                }

                if giorni.isEmpty {
                    Section {
                        ContentUnavailableView {
                            Label(correnti.isEmpty ? "Nessuna spesa" : "Nessun risultato", systemImage: correnti.isEmpty ? "wallet.pass" : "magnifyingglass")
                        } description: {
                            Text(correnti.isEmpty ? "Tocca + per aggiungere la prima spesa del mese." : "Nessun movimento corrisponde ai filtri.")
                        }
                        .listRowBackground(Color.clear)
                    }
                }

                ForEach(giorni, id: \.key) { giorno in
                    Section {
                        ForEach(giorno.value) { s in
                            RigaSpesa(spesa: s)
                                .contentShape(Rectangle())
                                .onTapGesture { modulo = ModuloAperto(spesa: s, data: daISO(s.data)) }
                                .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                                    Button(role: .destructive) { elimina(s) } label: { Label("Elimina", systemImage: "trash") }
                                    Button { modulo = ModuloAperto(spesa: s, data: daISO(s.data)) } label: { Label("Modifica", systemImage: "pencil") }
                                        .tint(.orange)
                                }
                        }
                    } header: {
                        HStack {
                            Text(titoloGiorno(giorno.key))
                            Spacer()
                            Text(euro(giorno.value.reduce(0) { $0 + $1.importo })).monospacedDigit()
                        }
                    }
                }

                Section {
                    Text("Le mie spese \(Aggiornamenti.versioneInstallata) · dati solo su questo iPhone")
                        .font(.caption2).foregroundStyle(.secondary)
                        .frame(maxWidth: .infinity)
                        .listRowBackground(Color.clear)
                }
            }
            .listStyle(.insetGrouped)
            .task { nuovaVersione = await Aggiornamenti.cerca() }
            .navigationTitle("Le mie spese")
            .searchable(text: $cerca, prompt: "Cerca nelle note o categorie")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Menu {
                        Button { budgetTesto = archivio.budget > 0 ? String(format: "%.2f", archivio.budget).replacingOccurrences(of: ".", with: ",") : ""; budgetAperto = true } label: {
                            Label("Budget mensile", systemImage: "banknote")
                        }
                        Button {
                            esportaDoc = TestoDoc(testo: "\u{FEFF}" + csvMese(correnti)); esportaTipo = .commaSeparatedText
                            esportaNome = "spese-\(mese.chiave).csv"; esporta = true
                        } label: { Label("Esporta CSV del mese", systemImage: "tablecells") }
                        Button {
                            esportaDoc = TestoDoc(testo: archivio.backupJSON()); esportaTipo = .json
                            esportaNome = "spese-backup-\(dataISO(Date())).json"; esporta = true
                        } label: { Label("Salva backup completo", systemImage: "externaldrive") }
                        Button { importa = true } label: { Label("Importa backup o CSV", systemImage: "square.and.arrow.down") }
                        Divider()
                        Button {
                            Task {
                                let v = await Aggiornamenti.cerca()
                                nuovaVersione = v
                                mostra(v == nil ? "Hai già l'ultima versione (\(Aggiornamenti.versioneInstallata))" : "Disponibile la versione \(v!.nome)")
                            }
                        } label: { Label("Cerca aggiornamenti", systemImage: "arrow.triangle.2.circlepath") }
                        Button {
                            UIPasteboard.general.string = Aggiornamenti.sorgente
                            apriSideStore(Aggiornamenti.linkSorgente)
                        } label: { Label("Aggiungi a SideStore", systemImage: "plus.app") }
                    } label: {
                        Image(systemName: "ellipsis")
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        let oggi = Date()
                        let inMese = Mese.corrente == mese
                        modulo = ModuloAperto(spesa: nil, data: inMese ? oggi : mese.primoGiorno)
                    } label: {
                        Image(systemName: "plus")
                    }
                    .accessibilityLabel("Nuova spesa")
                }
            }
            .sheet(item: $modulo) { m in
                ModuloSpesa(
                    iniziale: m.spesa,
                    dataIniziale: m.data,
                    onSalva: { s in
                        let nuova = m.spesa == nil
                        archivio.salva(s)
                        if let aa = Int(s.data.prefix(4)), let nn = Int(s.data.dropFirst(5).prefix(2)) { mese = Mese(anno: aa, numero: nn) }
                        mostra(nuova ? "Aggiunta: \(euro(s.importo)) · \(s.cat)" : "Modifica salvata")
                    },
                    onElimina: m.spesa.map { s -> () -> Void in { elimina(s) } }
                )
            }
            .alert("Budget mensile", isPresented: $budgetAperto) {
                TextField("es. 1200", text: $budgetTesto).keyboardType(.decimalPad)
                Button("Salva") { archivio.impostaBudget(leggiImporto(budgetTesto).map { abs($0) } ?? 0) }
                Button("Annulla", role: .cancel) {}
            } message: {
                Text("Quanto vuoi spendere al massimo ogni mese? Lascia vuoto per non usare un budget.")
            }
            .fileExporter(isPresented: $esporta, document: esportaDoc, contentType: esportaTipo, defaultFilename: esportaNome) { r in
                if case .success = r { mostra("File salvato") }
            }
            .fileImporter(isPresented: $importa, allowedContentTypes: [.json, .commaSeparatedText, .plainText, .text]) { r in
                guard case .success(let url) = r else { return }
                let ok = url.startAccessingSecurityScopedResource()
                defer { if ok { url.stopAccessingSecurityScopedResource() } }
                guard let d = try? Data(contentsOf: url) else { mostra("Impossibile leggere il file"); return }
                let testo = String(decoding: d, as: UTF8.self)
                let pulito = testo.trimmingCharacters(in: CharacterSet(charactersIn: "\u{FEFF}").union(.whitespacesAndNewlines))
                if pulito.hasPrefix("{"), let b = try? JSONDecoder().decode(Backup.self, from: Data(pulito.utf8)) {
                    archivio.importa(b.spese, budget: b.budget)
                    mostra(b.spese.isEmpty ? "Nessuna spesa valida nel file" : "\(b.spese.count) spese importate")
                } else {
                    let l = leggiCsv(testo)
                    if !l.isEmpty { archivio.importa(l) }
                    mostra(l.isEmpty ? "Nessuna spesa valida nel file" : "\(l.count) spese importate")
                }
            }
            .overlay(alignment: .bottom) {
                if let a = avviso {
                    HStack(spacing: 12) {
                        Text(a.testo).font(.subheadline.weight(.medium)).lineLimit(2)
                        if let s = a.annulla {
                            Button("Annulla") { archivio.salva(s); withAnimation { avviso = nil } }
                                .font(.subheadline.weight(.semibold))
                        }
                    }
                    .padding(.horizontal, 18).padding(.vertical, 12)
                    .background(.regularMaterial, in: Capsule())
                    .shadow(color: .black.opacity(0.15), radius: 12, y: 4)
                    .padding(.bottom, 12)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .id(a.id)
                }
            }
            .animation(.snappy, value: avviso)
            .sensoryFeedback(.success, trigger: archivio.spese.count)
        }
    }

    /// Apre SideStore; se non risponde, apre la pagina delle versioni su GitHub.
    private func apriSideStore(_ url: URL?) {
        guard let url else { openURL(Aggiornamenti.pagina); return }
        openURL(url) { riuscito in
            if !riuscito { openURL(Aggiornamenti.pagina) }
        }
    }

    private func elimina(_ s: Spesa) {
        archivio.elimina(s.id)
        mostra("Eliminata: \(s.nota.isEmpty ? s.cat : s.nota) \(euro(s.importo))", annulla: s)
    }

    private func mostra(_ testo: String, annulla: Spesa? = nil) {
        let a = Avviso(testo: testo, annulla: annulla)
        avviso = a
        Task {
            try? await Task.sleep(for: .seconds(annulla == nil ? 2.5 : 5))
            if avviso?.id == a.id { avviso = nil }
        }
    }
}

// MARK: - Pezzi

struct SelettoreMese: View {
    @Binding var mese: Mese
    var body: some View {
        HStack {
            Button { mese = mese.spostato(-1) } label: {
                Image(systemName: "chevron.left").font(.body.weight(.semibold)).frame(width: 44, height: 44)
            }
            .buttonStyle(.bordered).buttonBorderShape(.circle)
            Spacer()
            Text(mese.titolo).font(.headline)
            Spacer()
            Button { mese = mese.spostato(1) } label: {
                Image(systemName: "chevron.right").font(.body.weight(.semibold)).frame(width: 44, height: 44)
            }
            .buttonStyle(.bordered).buttonBorderShape(.circle)
        }
    }
}

struct CartaTotale: View {
    let mese: Mese
    let n: Int
    let totale: Double
    let totPrec: Double
    let budget: Double
    let onBudget: () -> Void

    var body: some View {
        let corrente = Mese.corrente
        let giorniPassati: Int = {
            if mese == corrente { return Calendar.current.component(.day, from: Date()) }
            if mese.chiave > corrente.chiave { return 1 }
            return mese.giorni
        }()
        let delta: Int? = totPrec > 0 ? Int(((totale - totPrec) / totPrec * 100).rounded()) : nil

        VStack(alignment: .leading, spacing: 14) {
            Text("Totale speso").font(.subheadline.weight(.medium)).foregroundStyle(.white.opacity(0.85))
            Text(euro(totale))
                .font(.system(size: 44, weight: .bold, design: .rounded))
                .foregroundStyle(.white).minimumScaleFactor(0.6).lineLimit(1)
                .contentTransition(.numericText())
            HStack(spacing: 8) {
                Dato(etichetta: "Movimenti", valore: "\(n)")
                Dato(etichetta: "Al giorno", valore: euro(totale / Double(giorniPassati)))
                Dato(etichetta: "Vs mese prima", valore: delta.map { ($0 > 0 ? "+" : "") + "\($0)%" } ?? "—")
            }
            if budget > 0 {
                let p = totale / budget
                VStack(alignment: .leading, spacing: 6) {
                    ProgressView(value: min(p, 1))
                        .tint(p > 1 ? Color(red: 1, green: 0.6, blue: 0.65) : .white)
                        .scaleEffect(x: 1, y: 1.6, anchor: .center)
                    HStack {
                        Text(totale > budget ? "Superato di \(euro(totale - budget))" : "Restano \(euro(budget - totale)) di \(euro(budget))")
                            .font(.footnote).foregroundStyle(.white.opacity(0.9))
                        Spacer()
                        Button("Modifica", action: onBudget).font(.footnote.weight(.semibold)).foregroundStyle(.white)
                    }
                }
            } else {
                Button(action: onBudget) {
                    Label("Imposta un budget mensile", systemImage: "banknote").font(.subheadline.weight(.semibold))
                }
                .buttonStyle(.bordered).tint(.white)
            }
        }
        .padding(22)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            LinearGradient(colors: [Color(red: 0.04, green: 0.36, blue: 0.30), Color(red: 0.07, green: 0.52, blue: 0.42)],
                           startPoint: .topLeading, endPoint: .bottomTrailing),
            in: RoundedRectangle(cornerRadius: 26, style: .continuous)
        )
    }
}

struct Dato: View {
    let etichetta: String
    let valore: String
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(etichetta).font(.caption2).foregroundStyle(.white.opacity(0.75)).lineLimit(1)
            Text(valore).font(.subheadline.weight(.semibold)).foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.7).monospacedDigit()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 10).padding(.vertical, 8)
        .background(.white.opacity(0.12), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
    }
}

struct GraficoCategorie: View {
    let perCat: [VoceCat]
    let totale: Double
    @Binding var filtro: String

    var body: some View {
        HStack(alignment: .center, spacing: 16) {
            Chart(perCat) { v in
                SectorMark(angle: .value("Importo", v.totale), innerRadius: .ratio(0.62), angularInset: 1.5)
                    .cornerRadius(4)
                    .foregroundStyle(categoria(v.nome).colore)
                    .opacity(filtro.isEmpty || filtro == v.nome ? 1 : 0.3)
            }
            .frame(width: 120, height: 120)
            .overlay {
                VStack(spacing: 0) {
                    Text(euroTondo(totale)).font(.subheadline.weight(.bold)).minimumScaleFactor(0.6).lineLimit(1)
                    Text("totale").font(.caption2).foregroundStyle(.secondary)
                }
                .frame(width: 70)
            }
            VStack(spacing: 4) {
                ForEach(perCat) { v in
                    let c = categoria(v.nome)
                    Button {
                        filtro = filtro == v.nome ? "" : v.nome
                    } label: {
                        HStack(spacing: 8) {
                            Circle().fill(c.colore).frame(width: 9, height: 9)
                            Text(c.breve).font(.subheadline).lineLimit(1)
                            Spacer(minLength: 4)
                            Text("\(Int((v.totale / totale * 100).rounded()))%").font(.caption).foregroundStyle(.secondary)
                            Text(euro(v.totale)).font(.subheadline.weight(.semibold)).monospacedDigit()
                        }
                        .padding(.horizontal, 8).padding(.vertical, 4)
                        .background(filtro == v.nome ? Color.accentColor.opacity(0.15) : .clear, in: RoundedRectangle(cornerRadius: 8, style: .continuous))
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .padding(.vertical, 6)
    }
}

struct GraficoGiorni: View {
    let mese: Mese
    let spese: [Spesa]

    var body: some View {
        let n = mese.giorni
        var valori = Array(repeating: 0.0, count: n)
        for s in spese { if let g = Int(s.data.suffix(2)), g >= 1, g <= n { valori[g - 1] += s.importo } }
        let oggi = mese == Mese.corrente ? Calendar.current.component(.day, from: Date()) : -1
        let massimo = valori.max() ?? 0
        let top = (valori.firstIndex(of: massimo) ?? 0) + 1

        return VStack(alignment: .leading, spacing: 8) {
            if massimo > 0 {
                Text("Giorno più caro: \(top) · \(euro(massimo))").font(.footnote).foregroundStyle(.secondary)
            }
            Chart(1...n, id: \.self) { g in
                BarMark(x: .value("Giorno", g), y: .value("Euro", valori[g - 1]), width: .ratio(0.7))
                    .cornerRadius(3)
                    .foregroundStyle(g == oggi ? Color.orange : Color.accentColor)
            }
            .chartXAxis {
                AxisMarks(values: [1, 5, 10, 15, 20, 25, 30].filter { $0 <= n }) { _ in AxisValueLabel() }
            }
            .chartYAxis(.hidden)
            .frame(height: 120)
        }
        .padding(.vertical, 6)
    }
}

struct Chip: View {
    let testo: String
    let simbolo: String?
    let colore: Color
    let attivo: Bool
    let azione: () -> Void

    var body: some View {
        Button(action: azione) {
            HStack(spacing: 6) {
                if let simbolo { Image(systemName: simbolo).font(.caption).foregroundStyle(attivo ? .white : colore) }
                Text(testo).font(.subheadline.weight(.medium))
            }
            .padding(.horizontal, 14).padding(.vertical, 8)
            .foregroundStyle(attivo ? .white : .primary)
            .background(attivo ? AnyShapeStyle(Color.accentColor) : AnyShapeStyle(.thinMaterial), in: Capsule())
        }
        .buttonStyle(.plain)
    }
}

struct IconaCategoria: View {
    let c: Categoria
    var lato: CGFloat = 40
    var body: some View {
        Image(systemName: c.simbolo)
            .font(.system(size: lato * 0.42, weight: .semibold))
            .foregroundStyle(c.colore)
            .frame(width: lato, height: lato)
            .background(c.colore.opacity(0.16), in: RoundedRectangle(cornerRadius: lato * 0.3, style: .continuous))
    }
}

struct RigaSpesa: View {
    let spesa: Spesa
    var body: some View {
        let c = categoria(spesa.cat)
        HStack(spacing: 12) {
            IconaCategoria(c: c)
            VStack(alignment: .leading, spacing: 2) {
                Text(spesa.nota.isEmpty ? spesa.cat : spesa.nota).font(.body.weight(.medium)).lineLimit(1)
                Text(spesa.cat).font(.footnote).foregroundStyle(.secondary)
            }
            Spacer()
            Text("−" + euro(spesa.importo)).font(.body.weight(.semibold)).monospacedDigit()
        }
        .padding(.vertical, 2)
    }
}
