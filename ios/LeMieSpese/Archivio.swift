import Foundation
import Observation

/// Le spese stanno solo sul telefono: Documenti/spese.json (visibile nell'app File, esclusa dal backup iCloud).
@Observable
final class Archivio {
    private(set) var spese: [Spesa] = []
    private(set) var budget: Double = 0

    @ObservationIgnored private var indice: [String: [Spesa]]? = nil
    @ObservationIgnored private let coda = DispatchQueue(label: "salvataggio-spese")
    @ObservationIgnored private let url: URL = {
        let dir = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        return dir.appendingPathComponent("spese.json")
    }()

    init() {
        if let d = try? Data(contentsOf: url), let b = try? JSONDecoder().decode(Backup.self, from: d) {
            spese = b.spese; budget = b.budget
        }
    }

    /// Spese di un mese (AAAA-MM), con indice ricalcolato solo quando i dati cambiano.
    func delMese(_ chiave: String) -> [Spesa] {
        let tutte = spese   // registra la dipendenza per l'aggiornamento delle viste
        if indice == nil { indice = Dictionary(grouping: tutte, by: \.mese) }
        return indice?[chiave] ?? []
    }

    func salva(_ s: Spesa) {
        if let i = spese.firstIndex(where: { $0.id == s.id }) { spese[i] = s } else { spese.append(s) }
        cambiato()
    }

    func elimina(_ id: String) {
        spese.removeAll { $0.id == id }
        cambiato()
    }

    func impostaBudget(_ v: Double) {
        budget = max(0, v)
        cambiato()
    }

    func importa(_ nuove: [Spesa], budget nuovoBudget: Double? = nil) {
        let ids = Set(nuove.map(\.id))
        spese = spese.filter { !ids.contains($0.id) } + nuove
        if let b = nuovoBudget, b > 0 { budget = b }
        cambiato()
    }

    func backupJSON() -> String {
        let enc = JSONEncoder()
        guard let d = try? enc.encode(Backup(budget: budget, spese: spese)) else { return "{}" }
        return String(decoding: d, as: UTF8.self)
    }

    private func cambiato() {
        indice = nil
        let dati = try? JSONEncoder().encode(Backup(budget: budget, spese: spese))
        let u = url
        coda.async {
            guard let dati else { return }
            var dest = u
            try? dati.write(to: dest, options: .atomic)
            var v = URLResourceValues(); v.isExcludedFromBackup = true
            try? dest.setResourceValues(v)
        }
    }
}
