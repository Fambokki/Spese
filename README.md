# Le mie spese

App per Windows per tenere traccia delle spese. **I dati restano solo sul PC**, in
`Documenti\Le mie spese\spese.json`, con una copia di sicurezza al giorno nella sottocartella `backup`.

## Installazione
1. Apri la pagina **Releases** del repository e scarica `Le-mie-spese-Setup-1.0.N.exe` dall'ultima versione.
2. Se Windows mostra "PC protetto da Windows": *Ulteriori informazioni* → *Esegui comunque* (l'app non è firmata).
3. Le versioni successive si scaricano e si installano da sole alla chiusura dell'app.

## Funzioni
- Nuova spesa con importo, categoria, data e nota (tasto **N**)
- Totale del mese, media giornaliera, confronto con il mese precedente, budget mensile
- Grafico per categoria e andamento giornaliero
- Ricerca, filtri, modifica ed eliminazione con "Annulla"
- Copia CSV per Excel e importazione da CSV (`Data;Categoria;Importo;Nota`)

## Compilazione
Ogni push su `main` avvia GitHub Actions (`.github/workflows/windows.yml`), che crea l'installer
con Electron + electron-builder e lo pubblica come release `v1.0.N`.
