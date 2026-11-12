// Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
package bastione;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Registro di asset, rischi e incidenti: tre file dati nella cartella del registro. */
final class Registro {
    record Asset(String id, String nome, String tipo, String responsabile, String criticita) {}

    record Rischio(String id, String asset, String descrizione, int probabilita, int impatto,
                   String stato, LocalDate scadenza, List<String> controlli) {
        int punteggio() { return probabilita * impatto; }
        String livello() { int p = punteggio(); return p <= 5 ? "basso" : p <= 12 ? "medio" : "alto"; }
    }

    record Incidente(String id, String titolo, Instant conosciuto, String significativo,
                     Instant pre, Instant notifica, Instant finale) {}

    static final Set<String> CRITICITA = Set.of("bassa", "media", "alta");
    static final Set<String> STATI_RISCHIO = Set.of("aperto", "in-trattamento", "accettato", "chiuso");
    static final Set<String> SIGNIFICATIVO = Set.of("si", "no", "da-valutare");

    private final Path dir;
    private final Catalogo catalogo;

    Registro(Path dir, Catalogo catalogo) { this.dir = dir; this.catalogo = catalogo; }

    // shortcut: nessun blocco tra processi (due scritture simultanee possono perdersi), rivedere con piu utenti.

    // ---- asset
    List<Asset> asset() throws IOException {
        var r = new ArrayList<Asset>();
        for (String[] c : Dati.leggi(dir.resolve("asset.dat"), 5)) r.add(new Asset(c[0], c[1], c[2], c[3], c[4]));
        return r;
    }

    Asset aggiungiAsset(String nome, String tipo, String responsabile, String criticita) throws IOException {
        if (nome.isBlank() || tipo.isBlank() || responsabile.isBlank()) throw new IllegalArgumentException("nome, tipo e responsabile sono obbligatori");
        if (!CRITICITA.contains(criticita)) throw new IllegalArgumentException("criticita: bassa, media o alta");
        var l = asset();
        var a = new Asset(prossimoId("A", l.size()), Dati.pulisci(nome), Dati.pulisci(tipo), Dati.pulisci(responsabile), criticita);
        l.add(a);
        Dati.scrivi(dir.resolve("asset.dat"), l.stream().map(x -> new String[]{x.id(), x.nome(), x.tipo(), x.responsabile(), x.criticita()}).toList());
        return a;
    }

    // ---- rischi
    List<Rischio> rischi() throws IOException {
        var r = new ArrayList<Rischio>();
        for (String[] c : Dati.leggi(dir.resolve("rischi.dat"), 8))
            r.add(new Rischio(c[0], c[1], c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4]), c[5],
                    c[6].equals("-") ? null : LocalDate.parse(c[6]),
                    c[7].isBlank() ? List.of() : List.of(c[7].split(","))));
        return r;
    }

    Rischio aggiungiRischio(String asset, String descrizione, int p, int i, LocalDate scadenza, List<String> controlli) throws IOException {
        if (asset().stream().noneMatch(a -> a.id().equals(asset))) throw new IllegalArgumentException("asset sconosciuto: " + asset);
        if (descrizione.isBlank()) throw new IllegalArgumentException("descrizione obbligatoria");
        if (p < 1 || p > 5 || i < 1 || i > 5) throw new IllegalArgumentException("probabilita e impatto devono essere da 1 a 5");
        for (String c : controlli)
            if (!catalogo.controlli.containsKey(c)) throw new IllegalArgumentException("controllo sconosciuto nel catalogo: " + c);
        var l = rischi();
        var r = new Rischio(prossimoId("R", l.size()), asset, Dati.pulisci(descrizione), p, i, "aperto", scadenza, controlli);
        l.add(r);
        salvaRischi(l);
        return r;
    }

    void impostaStatoRischio(String id, String stato) throws IOException {
        if (!STATI_RISCHIO.contains(stato)) throw new IllegalArgumentException("stato: " + String.join(", ", STATI_RISCHIO.stream().sorted().toList()));
        var l = rischi();
        boolean trovato = false;
        for (int k = 0; k < l.size(); k++) {
            var r = l.get(k);
            if (r.id().equals(id)) { l.set(k, new Rischio(r.id(), r.asset(), r.descrizione(), r.probabilita(), r.impatto(), stato, r.scadenza(), r.controlli())); trovato = true; }
        }
        if (!trovato) throw new IllegalArgumentException("rischio sconosciuto: " + id);
        salvaRischi(l);
    }

    private void salvaRischi(List<Rischio> l) throws IOException {
        Dati.scrivi(dir.resolve("rischi.dat"), l.stream().map(r -> new String[]{r.id(), r.asset(), r.descrizione(),
                String.valueOf(r.probabilita()), String.valueOf(r.impatto()), r.stato(),
                r.scadenza() == null ? "-" : r.scadenza().toString(), String.join(",", r.controlli())}).toList());
    }

    // ---- incidenti
    List<Incidente> incidenti() throws IOException {
        var r = new ArrayList<Incidente>();
        for (String[] c : Dati.leggi(dir.resolve("incidenti.dat"), 7))
            r.add(new Incidente(c[0], c[1], Instant.parse(c[2]), c[3], istante(c[4]), istante(c[5]), istante(c[6])));
        return r;
    }

    Incidente apriIncidente(String titolo, Instant conosciuto, String significativo) throws IOException {
        if (titolo.isBlank()) throw new IllegalArgumentException("titolo obbligatorio");
        if (!SIGNIFICATIVO.contains(significativo)) throw new IllegalArgumentException("significativo: si, no o da-valutare");
        var l = incidenti();
        var i = new Incidente(prossimoId("I", l.size()), Dati.pulisci(titolo), conosciuto, significativo, null, null, null);
        l.add(i);
        salvaIncidenti(l);
        return i;
    }

    /** Registra l'invio di una fase (pre, notifica, finale). Le fasi vanno in ordine e non si ripetono. */
    void registraInvio(String id, String fase, Instant quando) throws IOException {
        var l = incidenti();
        for (int k = 0; k < l.size(); k++) {
            var i = l.get(k);
            if (!i.id().equals(id)) continue;
            if (quando.isBefore(i.conosciuto())) throw new IllegalArgumentException("l'invio non puo precedere la conoscenza dell'incidente");
            Incidente n = switch (fase) {
                case "pre" -> {
                    if (i.pre() != null) throw new IllegalArgumentException("pre-notifica gia registrata");
                    yield new Incidente(i.id(), i.titolo(), i.conosciuto(), i.significativo(), quando, i.notifica(), i.finale());
                }
                case "notifica" -> {
                    if (i.notifica() != null) throw new IllegalArgumentException("notifica gia registrata");
                    yield new Incidente(i.id(), i.titolo(), i.conosciuto(), i.significativo(), i.pre(), quando, i.finale());
                }
                case "finale" -> {
                    if (i.notifica() == null) throw new IllegalArgumentException("la relazione finale segue la notifica: registra prima la notifica");
                    if (i.finale() != null) throw new IllegalArgumentException("relazione finale gia registrata");
                    yield new Incidente(i.id(), i.titolo(), i.conosciuto(), i.significativo(), i.pre(), i.notifica(), quando);
                }
                default -> throw new IllegalArgumentException("fase: pre, notifica o finale");
            };
            l.set(k, n);
            salvaIncidenti(l);
            return;
        }
        throw new IllegalArgumentException("incidente sconosciuto: " + id);
    }

    private void salvaIncidenti(List<Incidente> l) throws IOException {
        Dati.scrivi(dir.resolve("incidenti.dat"), l.stream().map(i -> new String[]{i.id(), i.titolo(), i.conosciuto().toString(),
                i.significativo(), testo(i.pre()), testo(i.notifica()), testo(i.finale())}).toList());
    }

    // ---- utilita
    private static String prossimoId(String prefisso, int n) { return String.format("%s-%03d", prefisso, n + 1); }

    private static String testo(Instant t) { return t == null ? "-" : t.toString(); }

    private static Instant istante(String s) { return s.equals("-") ? null : Instant.parse(s); }

    /** Accetta data e ora con fuso (es. 2026-10-31T10:00:00+01:00 o ...Z) e le porta in UTC. */
    static Instant leggiIstante(String s) {
        try {
            return OffsetDateTime.parse(s).toInstant();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("data e ora non valide (serve formato ISO con fuso, es. 2026-10-31T10:00:00Z): " + s, e);
        }
    }
}
