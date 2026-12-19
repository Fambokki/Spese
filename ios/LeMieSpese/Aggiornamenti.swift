import Foundation

/// Controlla su GitHub se c'è una versione più recente (release "ios-v1.0.N").
/// Legge solo l'elenco delle versioni: nessun dato personale lascia il telefono.
enum Aggiornamenti {
    static let sorgente = "https://github.com/Fambokki/Spese/releases/download/ios-source/source.json"
    static let pagina = URL(string: "https://github.com/Fambokki/Spese/releases")!

    struct Versione: Equatable {
        let nome: String     // 1.0.N
        let build: Int       // N
        let ipa: URL
    }

    static var buildInstallata: Int {
        Int(Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "0") ?? 0
    }
    static var versioneInstallata: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "?"
    }

    private struct Release: Decodable {
        let tag_name: String
        let draft: Bool?
        let prerelease: Bool?
        let assets: [Asset]
        struct Asset: Decodable { let name: String; let browser_download_url: String }
    }

    static func cerca() async -> Versione? {
        var req = URLRequest(url: URL(string: "https://api.github.com/repos/Fambokki/Spese/releases?per_page=30")!)
        req.setValue("application/vnd.github+json", forHTTPHeaderField: "Accept")
        req.timeoutInterval = 15
        guard let (dati, risp) = try? await URLSession.shared.data(for: req),
              (risp as? HTTPURLResponse)?.statusCode == 200,
              let rel = try? JSONDecoder().decode([Release].self, from: dati) else { return nil }
        let candidati: [Versione] = rel.compactMap { r in
            guard r.tag_name.hasPrefix("ios-v"), r.draft != true, r.prerelease != true else { return nil }
            let nome = String(r.tag_name.dropFirst(5))
            guard let b = Int(nome.split(separator: ".").last ?? ""),
                  let a = r.assets.first(where: { $0.name.hasSuffix(".ipa") }),
                  let u = URL(string: a.browser_download_url) else { return nil }
            return Versione(nome: nome, build: b, ipa: u)
        }
        guard let ultima = candidati.max(by: { $0.build < $1.build }), ultima.build > buildInstallata else { return nil }
        return ultima
    }

    /// Link che apre SideStore e installa direttamente l'.ipa.
    static func linkInstallazione(_ v: Versione) -> URL? {
        var c = URLComponents(); c.scheme = "sidestore"; c.host = "install"
        c.queryItems = [URLQueryItem(name: "url", value: v.ipa.absoluteString)]
        return c.url
    }

    /// Link che aggiunge la sorgente "Le mie spese" a SideStore.
    static var linkSorgente: URL? {
        var c = URLComponents(); c.scheme = "sidestore"; c.host = "source"
        c.queryItems = [URLQueryItem(name: "url", value: sorgente)]
        return c.url
    }
}
