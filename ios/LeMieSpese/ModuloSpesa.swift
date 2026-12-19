import SwiftUI

struct ModuloSpesa: View {
    let iniziale: Spesa?
    let onSalva: (Spesa) -> Void
    let onElimina: (() -> Void)?

    @Environment(\.dismiss) private var dismiss
    @State private var importo: String
    @State private var cat: String
    @State private var data: Date
    @State private var nota: String
    @State private var errore = false
    @FocusState private var focusImporto: Bool

    init(iniziale: Spesa?, dataIniziale: Date, onSalva: @escaping (Spesa) -> Void, onElimina: (() -> Void)?) {
        self.iniziale = iniziale
        self.onSalva = onSalva
        self.onElimina = onElimina
        _importo = State(initialValue: iniziale.map { String(format: "%.2f", $0.importo).replacingOccurrences(of: ".", with: ",") } ?? "")
        _cat = State(initialValue: iniziale?.cat ?? categorie[0].nome)
        _data = State(initialValue: dataIniziale)
        _nota = State(initialValue: iniziale?.nota ?? "")
    }

    private let colonne = Array(repeating: GridItem(.flexible(), spacing: 8), count: 4)

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    HStack(alignment: .firstTextBaseline, spacing: 6) {
                        Text("€").font(.system(size: 32, weight: .semibold, design: .rounded)).foregroundStyle(.secondary)
                        TextField("0,00", text: $importo)
                            .font(.system(size: 44, weight: .bold, design: .rounded))
                            .keyboardType(.decimalPad)
                            .focused($focusImporto)
                            .onChange(of: importo) { errore = false }
                    }
                    .padding(.vertical, 4)
                } footer: {
                    if errore { Text("Inserisci un importo valido, es. 12,50").foregroundStyle(.red) }
                }

                Section("Categoria") {
                    LazyVGrid(columns: colonne, spacing: 10) {
                        ForEach(categorie) { c in
                            let scelta = cat == c.nome
                            Button { cat = c.nome } label: {
                                VStack(spacing: 5) {
                                    Image(systemName: c.simbolo)
                                        .font(.system(size: 18, weight: .semibold))
                                        .foregroundStyle(scelta ? .white : c.colore)
                                        .frame(width: 46, height: 46)
                                        .background(scelta ? AnyShapeStyle(c.colore) : AnyShapeStyle(c.colore.opacity(0.15)),
                                                    in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                                    Text(c.breve).font(.caption2.weight(scelta ? .semibold : .regular))
                                        .foregroundStyle(scelta ? .primary : .secondary)
                                        .lineLimit(1).minimumScaleFactor(0.75)
                                }
                                .frame(maxWidth: .infinity)
                                .contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                            .accessibilityAddTraits(scelta ? .isSelected : [])
                        }
                    }
                    .padding(.vertical, 6)
                }

                Section {
                    DatePicker("Data", selection: $data, displayedComponents: .date)
                        .environment(\.locale, localeIT)
                    TextField("Nota (facoltativa)", text: $nota)
                        .onChange(of: nota) { if nota.count > 120 { nota = String(nota.prefix(120)) } }
                }

                if let onElimina {
                    Section {
                        Button(role: .destructive) {
                            dismiss(); onElimina()
                        } label: {
                            Label("Elimina spesa", systemImage: "trash").frame(maxWidth: .infinity)
                        }
                    }
                }
            }
            .navigationTitle(iniziale == nil ? "Nuova spesa" : "Modifica spesa")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Annulla") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Salva") { salva() }.fontWeight(.semibold)
                }
            }
            .onAppear { if iniziale == nil { focusImporto = true } }
        }
        .presentationDragIndicator(.visible)
    }

    private func salva() {
        guard let v = leggiImporto(importo), v > 0 else { errore = true; return }
        let s = Spesa(
            id: iniziale?.id ?? nuovoId(),
            importo: v, cat: cat, data: dataISO(data),
            nota: nota.trimmingCharacters(in: .whitespaces),
            ts: iniziale?.ts ?? Date().timeIntervalSince1970 * 1000
        )
        onSalva(s)
        dismiss()
    }
}
