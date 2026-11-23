// Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
package bastione;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Catalogo dei controlli, letto dal file dati incluso nel programma (catalogo/controlli.dat). */
final class Catalogo {
    record Fonte(String id, String titolo, String url, String data, String verifica) {}

    record Controllo(String id, String fonte, String rif, String funzione, String titolo,
                     List<String> corrisponde, String verifica) {
        boolean verificato() { return verifica.startsWith("VERIFICATO"); }
    }

    final String avvertenza;
    final Map<String, Fonte> fonti = new LinkedHashMap<>();
    final Map<String, Controllo> controlli = new LinkedHashMap<>();

    private Catalogo(String avvertenza) { this.avvertenza = avvertenza; }

    static Catalogo carica() throws IOException { return carica("/catalogo/controlli.dat"); }

    static Catalogo carica(String risorsa) throws IOException {
        try (InputStream in = Catalogo.class.getResourceAsStream(risorsa)) {
            if (in == null) throw new IOException(risorsa + " non trovato nel programma");
            return analizza(new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
        }
    }

    static Catalogo analizza(List<String> righe) {
        String avv = "";
        var fonti = new ArrayList<Fonte>();
        var ctl = new ArrayList<Controllo>();
        for (String[] c : Dati.leggiRighe(righe)) {
            switch (c[0]) {
                case "@avvertenza" -> avv = campi(c, 2)[1];
                case "@fonte" -> {
                    campi(c, 6);
                    fonti.add(new Fonte(c[1], c[2], c[3], c[4], c[5]));
                }
                default -> {
                    campi(c, 7);
                    ctl.add(new Controllo(c[0], c[1], c[2], c[3], c[4],
                            c[5].isBlank() ? List.of() : Arrays.asList(c[5].split(",")), c[6]));
                }
            }
        }
        var cat = new Catalogo(avv);
        for (Fonte f : fonti) {
            if (cat.fonti.put(f.id(), f) != null) throw new IllegalArgumentException("fonte duplicata: " + f.id());
        }
        for (Controllo c : ctl) {
            if (cat.controlli.put(c.id(), c) != null) throw new IllegalArgumentException("controllo duplicato: " + c.id());
        }
        return cat;
    }

    private static String[] campi(String[] c, int n) {
        if (c.length != n) throw new IllegalArgumentException("riga di catalogo non valida: " + c[0]);
        return c;
    }

    /** Controlli di integrita del catalogo: elenco dei problemi (vuoto = ok). */
    List<String> verifica() {
        var p = new ArrayList<String>();
        if (!avvertenza.toLowerCase(Locale.ROOT).contains("non sostituisce")) p.add("avvertenza mancante o incompleta");
        for (Fonte f : fonti.values()) {
            if (!f.url().startsWith("https://")) p.add("fonte " + f.id() + ": URL non https");
            try { LocalDate.parse(f.data()); } catch (DateTimeParseException e) { p.add("fonte " + f.id() + ": data non valida"); }
            if (f.verifica().isBlank()) p.add("fonte " + f.id() + ": stato di verifica mancante");
        }
        for (Controllo c : controlli.values()) {
            if (!fonti.containsKey(c.fonte())) p.add(c.id() + ": fonte sconosciuta " + c.fonte());
            if (c.verifica().isBlank()) p.add(c.id() + ": stato di verifica mancante");
            if (!c.verifica().startsWith("VERIFICATO") && !c.verifica().startsWith("NON VERIFICATO"))
                p.add(c.id() + ": la verifica deve iniziare con VERIFICATO o NON VERIFICATO");
            for (String x : c.corrisponde())
                if (!controlli.containsKey(x)) p.add(c.id() + ": corrispondenza sconosciuta " + x);
        }
        return p;
    }
}
