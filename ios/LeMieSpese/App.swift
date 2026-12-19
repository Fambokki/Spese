import SwiftUI

@main
struct LeMieSpeseApp: App {
    @State private var archivio = Archivio()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environment(archivio)
                .tint(Color(red: 0.0, green: 0.55, blue: 0.44))
        }
    }
}
