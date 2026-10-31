// Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
package bastione;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Rapporto di conformita in testo e HTML, generato da uno stesso modello di sezioni. */
final class Rapporto {
    record Sezione(String titolo, String[] colonne, List<String[]> righe) {}

    private final List<Sezione> sezioni = new ArrayList<>();
    private final Instant ora;

    Rapporto(Registro reg, Catalogo cat, Instant ora) throws IOException {
        this.ora = ora;
        var asset = reg.asset();
        var rischi = reg.rischi();
        var incidenti = reg.incidenti();
        LocalDate oggi = ora.atZone(ZoneOffset.UTC).toLocalDate();

        sezioni.add(new Sezione("Avvertenza", new String[]{"Testo"}, List.<String[]>of(new String[]{cat.avvertenza})));
        long scaduti = incidenti.stream().filter(i -> !i.significativo().equals("no"))
                .flatMap(i -> Cronometri.calcola(i, ora).stream()).filter(s -> s.stato() == Cronometri.Stato.SCADUTO).count();
        long rischiAlti = rischi.stream().filter(r -> r.livello().equals("alto") && !r.stato().equals("chiuso")).count();
        sezioni.add(new Sezione("Riepilogo", new String[]{"Voce", "Valore"}, List.of(
                new String[]{"Asset", String.valueOf(asset.size())},
                new String[]{"Rischi", rischi.size() + " (alti non chiusi: " + rischiAlti + ")"},
                new String[]{"Incidenti", String.valueOf(incidenti.size())},
                new String[]{"Scadenze di notifica superate", String.valueOf(scaduti)})));

        sezioni.add(new Sezione("Asset", new String[]{"ID", "Nome", "Tipo", "Responsabile", "Criticita"},
                asset.stream().map(a -> new String[]{a.id(), a.nome(), a.tipo(), a.responsabile(), a.criticita()}).toList()));

        sezioni.add(new Sezione("Rischi (per punteggio)", new String[]{"ID", "Asset", "Descrizione", "P", "I", "Livello", "Stato", "Riesame", "Controlli"},
                rischi.stream().sorted(Comparator.comparingInt(Registro.Rischio::punteggio).reversed().thenComparing(Registro.Rischio::id))
                        .map(r -> new String[]{r.id(), r.asset(), r.descrizione(), String.valueOf(r.probabilita()), String.valueOf(r.impatto()),
                                r.livello() + " (" + r.punteggio() + ")", r.stato(),
                                r.scadenza() == null ? "-" : r.scadenza() + (r.scadenza().isBefore(oggi) && !r.stato().equals("chiuso") ? " SCADUTO" : ""),
                                String.join(",", r.controlli())}).toList()));

        var righeInc = new ArrayList<String[]>();
        for (var i : incidenti) {
            if (i.significativo().equals("no")) {
                righeInc.add(new String[]{i.id(), i.titolo(), i.conosciuto().toString(), "no", "-", "non significativo: nessuna notifica", "-", "-"});
                continue;
            }
            for (var s : Cronometri.calcola(i, ora))
                righeInc.add(new String[]{i.id(), i.titolo(), i.conosciuto().toString(),
                        i.significativo().equals("si") ? "si" : "da valutare (cronometri conservativi)",
                        s.fase(), s.stato().name(), s.limite() == null ? "-" : s.limite().toString(), Cronometri.residuo(s, ora)});
        }
        sezioni.add(new Sezione("Incidenti e cronometri (24 h / 72 h / relazione finale)",
                new String[]{"ID", "Titolo", "Conosciuto il", "Significativo", "Fase", "Stato", "Limite", "Residuo"}, righeInc));

        var righeCtl = new ArrayList<String[]>();
        for (var c : cat.controlli.values()) {
            if (!c.fonte().equals("acn-164179")) continue;
            long n = rischi.stream().filter(r -> r.controlli().contains(c.id())).count();
            righeCtl.add(new String[]{c.id(), c.titolo(), n == 0 ? "nessun rischio collegato" : n + " rischi collegati"});
        }
        sezioni.add(new Sezione("Misure ACN di base (soggetti essenziali) e rischi collegati", new String[]{"ID", "Misura", "Collegamenti"}, righeCtl));

        sezioni.add(new Sezione("Fonti del catalogo", new String[]{"ID", "Titolo", "URL", "Letta il", "Verifica"},
                cat.fonti.values().stream().map(f -> new String[]{f.id(), f.titolo(), f.url(), f.data(), f.verifica()}).toList()));
    }

    String testo() {
        var sb = new StringBuilder("RAPPORTO DI CONFORMITA - Bastione\nGenerato il " + ora + "\n");
        for (Sezione s : sezioni) {
            sb.append("\n== ").append(s.titolo()).append(" ==\n");
            if (s.righe().isEmpty()) sb.append("(nessun dato)\n");
            for (String[] r : s.righe()) {
                var parti = new ArrayList<String>();
                for (int k = 0; k < r.length; k++) parti.add(s.colonne().length == 1 ? r[k] : s.colonne()[k] + ": " + r[k]);
                sb.append("- ").append(String.join("; ", parti)).append('\n');
            }
        }
        return sb.toString();
    }

    String html() {
        var sb = new StringBuilder("<!doctype html>\n<html lang=\"it\"><head><meta charset=\"utf-8\">\n<title>Rapporto di conformita - Bastione</title>\n")
                .append("<style>body{font:15px/1.4 sans-serif;margin:2rem}table{border-collapse:collapse;margin-bottom:1.5rem}")
                .append("td,th{border:1px solid #888;padding:.25rem .5rem;text-align:left;vertical-align:top}th{background:#eee}</style>\n</head><body>\n")
                .append("<h1>Rapporto di conformita - Bastione</h1>\n<p>Generato il ").append(esc(ora.toString())).append("</p>\n");
        for (Sezione s : sezioni) {
            sb.append("<h2>").append(esc(s.titolo())).append("</h2>\n<table><tr>");
            for (String c : s.colonne()) sb.append("<th>").append(esc(c)).append("</th>");
            sb.append("</tr>\n");
            for (String[] r : s.righe()) {
                sb.append("<tr>");
                for (String c : r) sb.append("<td>").append(esc(c)).append("</td>");
                sb.append("</tr>\n");
            }
            sb.append("</table>\n");
        }
        return sb.append("</body></html>\n").toString();
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
