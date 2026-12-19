# Le mie spese

App per Windows per tenere traccia delle spese. **I dati restano solo sul PC**, in
`Documenti\Le mie spese\spese.json`, con una copia di sicurezza al giorno nella sottocartella `backup`.

Costruita con [Tauri 2](https://tauri.app): usa il motore WebView2 già presente in Windows 11,
quindi l'installer è di pochi MB.

## Installazione
1. Apri **Releases** e scarica `Le-mie-spese-Setup-1.1.N.exe` dall'ultima versione.
2. Se Windows mostra "PC protetto da Windows": *Ulteriori informazioni* → *Esegui comunque*.
3. Quando esce una nuova versione, nell'app compare il pulsante **Aggiorna**.

## Compilazione
Ogni push su `main` avvia `.github/workflows/windows.yml`, che compila con Tauri e pubblica la release `v1.1.N`.
Gli aggiornamenti sono firmati: serve il secret `TAURI_SIGNING_PRIVATE_KEY` nel repository
(Settings → Secrets and variables → Actions). Senza, l'installer viene creato lo stesso ma senza aggiornamenti automatici.

## Struttura
- `app/index.html` — interfaccia (HTML/CSS/JS in un solo file, font inclusi)
- `src-tauri/` — app desktop in Rust: lettura/scrittura del file, backup, aggiornamenti

## Android
La cartella `android/` contiene l'app Android (Kotlin + Jetpack Compose, Material Design 3 con colori dinamici).
Ogni modifica lì avvia `.github/workflows/android.yml`, che pubblica l'APK nella release `android-v1.0.N`.
Le spese restano solo nel telefono (il backup di Google è disattivato); dal menu si possono salvare
un backup completo (stesso formato di `spese.json` della versione Windows) o il CSV del mese.

## iPhone
La cartella `ios/` contiene l'app per iPhone (SwiftUI, Swift Charts, simboli SF). GitHub Actions la compila
su macOS senza firma e pubblica l'`.ipa` nella release `ios-v1.0.N`; si installa dal PC con Sideloadly (anche via Wi-Fi).
Le spese stanno in `Documenti/spese.json` dell'app (visibile nell'app File, escluso dal backup iCloud);
dal menu ⋯ si esportano backup e CSV compatibili con le versioni Windows e Android.
