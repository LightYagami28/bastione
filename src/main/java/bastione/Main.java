// Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
package bastione;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class Main {
    /** Logger del modulo, livello FINE per non alterare l'output del CLI. */
    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    private Main() {}

    static final String AIUTO = """
            Bastione - controllo della conformita (NIS2, ACN, CRA, NIST). Nucleo 0.1.0.
            Aiuto organizzativo: non sostituisce il parere di un consulente o di un legale.

            Uso: bastione [--dir CARTELLA] COMANDO ...    (cartella di default: .bastione, o BASTIONE_DIR)

              catalogo elenco [--fonte ID]        elenca i controlli
              catalogo mostra ID                  dettaglio di un controllo
              catalogo fonti                      fonti con URL, data di lettura e stato di verifica
              catalogo verifica                   controlli di integrita del catalogo
              asset aggiungi --nome N --tipo T --responsabile R [--criticita bassa|media|alta]
              asset elenco
              rischio aggiungi --asset A-001 --descrizione D --probabilita 1-5 --impatto 1-5
                               [--scadenza AAAA-MM-GG] [--controlli ID,ID]
              rischio elenco
              rischio stato ID aperto|in-trattamento|accettato|chiuso
              incidente apri --titolo T [--conosciuto ISO] [--significativo si|no|da-valutare]
              incidente invia ID pre|notifica|finale [--quando ISO]
              incidente stato [ID]                codice d'uscita 3 se una scadenza e superata
              rapporto [--formato testo|html] [--out FILE]
              --help                              questo aiuto

            Date e ore: ISO 8601 con fuso, es. 2026-10-31T10:00:00Z.
            Codici d'uscita: 0 ok, 1 errore o uso errato, 3 scadenza di notifica superata.
            """;

    public static void main(String[] args) {
        var out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        var err = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        System.exit(esegui(args, out, err, Clock.systemUTC()));
    }

    static int esegui(String[] argv, PrintStream out, PrintStream err, Clock clock) {
        try {
            return comando(argv, out, clock);
        } catch (IllegalArgumentException e) {
            err.println("Errore: " + e.getMessage());
            return 1;
        } catch (Exception e) {
            LOGGER.log(Level.FINE, "errore non gestito", e);
            err.println("Errore: " + e);
            return 1;
        }
    }

    private static int comando(String[] argv, PrintStream out, Clock clock) throws Exception {
        var pos = new ArrayList<String>();
        var opt = new HashMap<String, String>();
        for (int k = 0; k < argv.length; k++) {
            if (argv[k].equals("--help") || argv[k].equals("-h")) { out.print(AIUTO); return 0; }
            if (argv[k].startsWith("--")) {
                if (k + 1 >= argv.length) throw new IllegalArgumentException("manca il valore di " + argv[k]);
                opt.put(argv[k].substring(2), argv[++k]);
            } else pos.add(argv[k]);
        }
        if (pos.isEmpty()) { out.print(AIUTO); return 0; }
        var cat = Catalogo.carica();
        String d = opt.getOrDefault("dir", cartellaDefault(System.getenv("BASTIONE_DIR")));
        var reg = new Registro(Path.of(d), cat);
        Instant ora = clock.instant();
        String sotto = pos.size() > 1 ? pos.get(1) : "";
        switch (pos.get(0) + " " + sotto) {
            case "catalogo elenco" -> {
                out.println(cat.avvertenza);
                for (var c : cat.controlli.values())
                    if (!opt.containsKey("fonte") || c.fonte().equals(opt.get("fonte")))
                        out.println(c.id() + "\t" + c.funzione() + "\t" + c.titolo() + (c.verificato() ? "" : "  [NON VERIFICATO]"));
            }
            case "catalogo mostra" -> {
                var c = cat.controlli.get(arg(pos, 2, "ID"));
                if (c == null) throw new IllegalArgumentException("controllo sconosciuto: " + pos.get(2));
                var f = cat.fonti.get(c.fonte());
                out.println(cat.avvertenza);
                out.println("ID: " + c.id() + "\nFunzione: " + c.funzione() + "\nTitolo: " + c.titolo() + "\nRiferimento: " + c.rif()
                        + "\nCorrisponde a: " + String.join(", ", c.corrisponde()) + "\nVerifica: " + c.verifica()
                        + "\nFonte: " + f.titolo() + "\nURL: " + f.url() + "\nLetta il: " + f.data() + "\nStato fonte: " + f.verifica());
            }
            case "catalogo fonti" -> {
                out.println(cat.avvertenza);
                for (var f : cat.fonti.values())
                    out.println(f.id() + "\n  " + f.titolo() + "\n  " + f.url() + "\n  letta il " + f.data() + "\n  " + f.verifica());
            }
            case "catalogo verifica" -> {
                return verificaCatalogo(cat, out);
            }
            case "asset aggiungi" -> out.println("Creato " + reg.aggiungiAsset(req(opt, "nome"), req(opt, "tipo"),
                    req(opt, "responsabile"), opt.getOrDefault("criticita", "media")).id());
            case "asset elenco" -> {
                for (var a : reg.asset()) out.println(a.id() + "\t" + a.nome() + "\t" + a.tipo() + "\t" + a.responsabile() + "\t" + a.criticita());
            }
            case "rischio aggiungi" -> {
                String c = opt.getOrDefault("controlli", "");
                var r = reg.aggiungiRischio(req(opt, "asset"), req(opt, "descrizione"), intero(opt, "probabilita"), intero(opt, "impatto"),
                        opt.containsKey("scadenza") ? data(opt.get("scadenza")) : null,
                        c.isBlank() ? List.of() : List.of(c.split(",")));
                out.println("Creato " + r.id() + " livello " + r.livello() + " (" + r.punteggio() + ")");
            }
            case "rischio elenco" -> {
                for (var r : reg.rischi())
                    out.println(r.id() + "\t" + r.asset() + "\t" + r.livello() + "(" + r.punteggio() + ")\t" + r.stato() + "\t"
                            + (r.scadenza() == null ? "-" : r.scadenza()) + "\t" + r.descrizione());
            }
            case "rischio stato" -> {
                reg.impostaStatoRischio(arg(pos, 2, "ID"), arg(pos, 3, "STATO"));
                out.println("Aggiornato " + pos.get(2));
            }
            case "incidente apri" -> {
                var i = reg.apriIncidente(req(opt, "titolo"), opt.containsKey("conosciuto") ? Registro.leggiIstante(opt.get("conosciuto")) : ora,
                        opt.getOrDefault("significativo", "da-valutare"));
                out.println("Aperto " + i.id() + ": allerta entro " + i.conosciuto().plusSeconds(24 * 3600) + ", notifica entro " + i.conosciuto().plusSeconds(72 * 3600));
            }
            case "incidente invia" -> {
                reg.registraInvio(arg(pos, 2, "ID"), arg(pos, 3, "FASE"), opt.containsKey("quando") ? Registro.leggiIstante(opt.get("quando")) : ora);
                out.println("Registrato invio " + pos.get(3) + " per " + pos.get(2));
            }
            case "incidente stato" -> {
                boolean scaduto = false;
                var scelti = reg.incidenti().stream().filter(i -> pos.size() <= 2 || i.id().equals(pos.get(2))).toList();
                if (pos.size() > 2 && scelti.isEmpty()) throw new IllegalArgumentException("incidente sconosciuto: " + pos.get(2));
                for (var i : scelti) {
                    out.println(i.id() + " " + i.titolo() + " (conosciuto " + i.conosciuto() + ", significativo: " + i.significativo() + ")");
                    if (i.significativo().equals("no")) { out.println("  non significativo: nessuna notifica"); continue; }
                    for (var s : Cronometri.calcola(i, ora)) {
                        out.println("  " + s.fase() + "\t" + s.stato() + "\tlimite " + (s.limite() == null ? "-" : s.limite()) + "\t" + Cronometri.residuo(s, ora));
                        scaduto |= s.stato() == Cronometri.Stato.SCADUTO;
                    }
                }
                return scaduto ? 3 : 0;
            }
            case "rapporto " -> {
                var rap = new Rapporto(reg, cat, ora);
                String fmt = opt.getOrDefault("formato", "testo");
                if (!fmt.equals("testo") && !fmt.equals("html")) throw new IllegalArgumentException("formato: testo o html");
                String s = fmt.equals("html") ? rap.html() : rap.testo();
                if (opt.containsKey("out")) {
                    Files.writeString(Path.of(opt.get("out")), s, StandardCharsets.UTF_8);
                    out.println("Scritto " + opt.get("out"));
                } else out.print(s);
            }
            default -> throw new IllegalArgumentException("comando sconosciuto: " + String.join(" ", pos) + " (usa --help)");
        }
        return 0;
    }

    static String cartellaDefault(String env) { return env == null ? ".bastione" : env; }

    static int verificaCatalogo(Catalogo cat, PrintStream out) {
        var p = cat.verifica();
        p.forEach(out::println);
        out.println(p.isEmpty() ? "Catalogo coerente: " + cat.controlli.size() + " controlli, " + cat.fonti.size() + " fonti." : p.size() + " problemi.");
        return p.isEmpty() ? 0 : 1;
    }

    private static String arg(List<String> pos, int k, String nome) {
        if (pos.size() <= k) throw new IllegalArgumentException("manca " + nome);
        return pos.get(k);
    }

    private static String req(Map<String, String> opt, String k) {
        String v = opt.get(k);
        if (v == null) throw new IllegalArgumentException("manca --" + k);
        return v;
    }

    private static int intero(Map<String, String> opt, String k) {
        try { return Integer.parseInt(req(opt, k)); } catch (NumberFormatException e) { throw new IllegalArgumentException("--" + k + " deve essere un intero", e); }
    }

    private static LocalDate data(String s) {
        try { return LocalDate.parse(s); } catch (DateTimeParseException e) { throw new IllegalArgumentException("data non valida (AAAA-MM-GG): " + s, e); }
    }
}
