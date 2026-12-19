import SwiftUI
import UniformTypeIdentifiers

struct Spesa: Codable, Identifiable, Hashable {
    var id: String
    var importo: Double
    var cat: String
    var data: String   // AAAA-MM-GG
    var nota: String
    var ts: Double

    var mese: String { String(data.prefix(7)) }

    init(id: String, importo: Double, cat: String, data: String, nota: String, ts: Double) {
        self.id = id; self.importo = importo; self.cat = cat; self.data = data; self.nota = nota; self.ts = ts
    }

    // Tollerante: legge anche i file della versione Windows e Android
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = (try? c.decode(String.self, forKey: .id)) ?? nuovoId()
        importo = arrotonda((try? c.decode(Double.self, forKey: .importo)) ?? 0)
        let n = (try? c.decode(String.self, forKey: .cat)) ?? "Altro"
        cat = categorie.contains { $0.nome == n } ? n : "Altro"
        data = String(((try? c.decode(String.self, forKey: .data)) ?? "").prefix(10))
        nota = String(((try? c.decode(String.self, forKey: .nota)) ?? "").prefix(120))
        ts = (try? c.decode(Double.self, forKey: .ts)) ?? 0
    }
}

struct Backup: Codable {
    var versione: Int = 1
    var budget: Double = 0
    var spese: [Spesa] = []

    init(budget: Double, spese: [Spesa]) { self.budget = budget; self.spese = spese }
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        versione = (try? c.decode(Int.self, forKey: .versione)) ?? 1
        budget = (try? c.decode(Double.self, forKey: .budget)) ?? 0
        spese = ((try? c.decode([Spesa].self, forKey: .spese)) ?? []).filter { $0.data.count == 10 }
    }
}

struct Categoria: Identifiable {
    let nome: String
    let breve: String
    let simbolo: String
    let colore: Color
    var id: String { nome }
}

let categorie: [Categoria] = [
    Categoria(nome: "Spesa alimentare", breve: "Spesa", simbolo: "cart.fill", colore: .green),
    Categoria(nome: "Casa", breve: "Casa", simbolo: "house.fill", colore: .blue),
    Categoria(nome: "Bollette", breve: "Bollette", simbolo: "bolt.fill", colore: .yellow),
    Categoria(nome: "Trasporti", breve: "Trasporti", simbolo: "bus.fill", colore: .cyan),
    Categoria(nome: "Carburante", breve: "Carburante", simbolo: "fuelpump.fill", colore: .red),
    Categoria(nome: "Salute", breve: "Salute", simbolo: "heart.fill", colore: .pink),
    Categoria(nome: "Ristoranti", breve: "Ristoranti", simbolo: "fork.knife", colore: .orange),
    Categoria(nome: "Svago", breve: "Svago", simbolo: "theatermasks.fill", colore: .purple),
    Categoria(nome: "Abbigliamento", breve: "Vestiti", simbolo: "tshirt.fill", colore: .teal),
    Categoria(nome: "Regali", breve: "Regali", simbolo: "gift.fill", colore: .indigo),
    Categoria(nome: "Altro", breve: "Altro", simbolo: "ellipsis", colore: .gray),
]

func categoria(_ nome: String) -> Categoria {
    categorie.first { $0.nome == nome } ?? categorie[categorie.count - 1]
}

let localeIT = Locale(identifier: "it_IT")

func euro(_ v: Double) -> String {
    v.formatted(.currency(code: "EUR").locale(localeIT))
}

func euroTondo(_ v: Double) -> String {
    v.formatted(.currency(code: "EUR").locale(localeIT).precision(.fractionLength(0)))
}

func arrotonda(_ v: Double) -> Double { (v * 100).rounded() / 100 }

func nuovoId() -> String {
    String(Int(Date().timeIntervalSince1970 * 1000), radix: 36) + String(Int.random(in: 0..<1_000_000_000), radix: 36)
}

/// "12,50", "1.234,5", "12.5" -> numero
func leggiImporto(_ testo: String) -> Double? {
    var t = testo.trimmingCharacters(in: .whitespaces).replacingOccurrences(of: "€", with: "").replacingOccurrences(of: " ", with: "")
    if t.contains(",") { t = t.replacingOccurrences(of: ".", with: "").replacingOccurrences(of: ",", with: ".") }
    guard let n = Double(t), n.isFinite else { return nil }
    return arrotonda(n)
}

private let fISO: DateFormatter = {
    let f = DateFormatter(); f.calendar = Calendar(identifier: .gregorian); f.locale = Locale(identifier: "en_US_POSIX")
    f.timeZone = .current; f.dateFormat = "yyyy-MM-dd"; return f
}()
func dataISO(_ d: Date) -> String { fISO.string(from: d) }
func daISO(_ s: String) -> Date { fISO.date(from: s) ?? Date() }

private let fGiorno: DateFormatter = {
    let f = DateFormatter(); f.locale = localeIT; f.dateFormat = "EEEE d MMMM"; return f
}()
func titoloGiorno(_ s: String) -> String { fGiorno.string(from: daISO(s)).capitalized(with: localeIT) }

struct Mese: Hashable {
    var anno: Int
    var numero: Int

    static var corrente: Mese {
        let c = Calendar.current.dateComponents([.year, .month], from: Date())
        return Mese(anno: c.year ?? 2026, numero: c.month ?? 1)
    }
    var chiave: String { String(format: "%04d-%02d", anno, numero) }
    var primoGiorno: Date { Calendar.current.date(from: DateComponents(year: anno, month: numero, day: 1)) ?? Date() }
    var giorni: Int { Calendar.current.range(of: .day, in: .month, for: primoGiorno)?.count ?? 30 }
    func spostato(_ d: Int) -> Mese {
        var m = numero + d, a = anno
        while m < 1 { m += 12; a -= 1 }
        while m > 12 { m -= 12; a += 1 }
        return Mese(anno: a, numero: m)
    }
    var titolo: String {
        let f = DateFormatter(); f.locale = localeIT; f.dateFormat = "LLLL yyyy"
        return f.string(from: primoGiorno).capitalized(with: localeIT)
    }
}

// MARK: - CSV

func csvMese(_ spese: [Spesa]) -> String {
    func q(_ s: String) -> String { "\"" + s.replacingOccurrences(of: "\"", with: "\"\"") + "\"" }
    let righe = spese.sorted { $0.data < $1.data }.map { s -> String in
        let p = s.data.split(separator: "-").map(String.init)
        let d = p.count == 3 ? "\(p[2])/\(p[1])/\(p[0])" : s.data
        let imp = String(format: "%.2f", s.importo).replacingOccurrences(of: ".", with: ",")
        return [d, q(s.cat), imp, q(s.nota)].joined(separator: ";")
    }
    return (["Data;Categoria;Importo;Nota"] + righe).joined(separator: "\r\n")
}

func leggiCsv(_ testo: String) -> [Spesa] {
    var t = testo
    if t.hasPrefix("\u{FEFF}") { t.removeFirst() }
    let righe = t.components(separatedBy: .newlines).filter { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
    guard let prima = righe.first else { return [] }
    let sep: Character = prima.contains(";") ? ";" : ","
    func dividi(_ l: String) -> [String] {
        var out: [String] = [], cur = "", dentro = false
        let ch = Array(l); var i = 0
        while i < ch.count {
            let c = ch[i]
            if c == "\"" {
                if dentro && i + 1 < ch.count && ch[i + 1] == "\"" { cur.append("\""); i += 1 } else { dentro.toggle() }
            } else if c == sep && !dentro { out.append(cur.trimmingCharacters(in: .whitespaces)); cur = "" }
            else { cur.append(c) }
            i += 1
        }
        out.append(cur.trimmingCharacters(in: .whitespaces)); return out
    }
    let inizio = prima.lowercased().contains("data") ? 1 : 0
    let ora = Date().timeIntervalSince1970 * 1000
    var out: [Spesa] = []
    for (n, r) in righe.dropFirst(inizio).enumerated() {
        let c = dividi(r)
        guard c.count >= 3 else { continue }
        var data = ""
        let parti = c[0].split(whereSeparator: { "/.-".contains($0) }).map(String.init)
        if parti.count == 3, let a = Int(parti[2]), let m = Int(parti[1]), let g = Int(parti[0]), parti[2].count == 4 {
            data = String(format: "%04d-%02d-%02d", a, m, g)
        } else if parti.count == 3, parti[0].count == 4 {
            data = String(c[0].prefix(10))
        }
        guard !data.isEmpty, let imp = leggiImporto(c[2]), imp > 0 else { continue }
        let nome = categorie.contains { $0.nome == c[1] } ? c[1] : "Altro"
        out.append(Spesa(id: nuovoId() + String(n), importo: imp, cat: nome, data: data, nota: String((c.count > 3 ? c[3] : "").prefix(120)), ts: ora + Double(n)))
    }
    return out
}

// MARK: - Documento per esporta/importa

struct TestoDoc: FileDocument {
    static var readableContentTypes: [UTType] { [.json, .commaSeparatedText, .plainText] }
    var testo: String
    init(testo: String) { self.testo = testo }
    init(configuration: ReadConfiguration) throws {
        testo = String(decoding: configuration.file.regularFileContents ?? Data(), as: UTF8.self)
    }
    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: Data(testo.utf8))
    }
}
