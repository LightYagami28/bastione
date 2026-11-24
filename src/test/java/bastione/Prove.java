// Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
package bastione;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Mini harness di test nostro: ogni prova e un Runnable; esce con 1 se qualcosa fallisce. */
public final class Prove {
    static final Map<String, Runnable> PROVE = new LinkedHashMap<>();

    static void verifica(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    static void uguali(Object atteso, Object reale, String msg) {
        if (!atteso.equals(reale)) throw new AssertionError(msg + ": atteso <" + atteso + "> reale <" + reale + ">");
    }

    static void lancia(Runnable r, String contiene) {
        try { r.run(); } catch (IllegalArgumentException e) {
            verifica(e.getMessage().contains(contiene), "messaggio <" + e.getMessage() + "> non contiene <" + contiene + ">");
            return;
        }
        throw new AssertionError("eccezione attesa: " + contiene);
    }

    interface Io { void esegui() throws Exception; }

    static void io(Io r) { try { r.esegui(); } catch (RuntimeException e) { throw e; } catch (Exception e) { throw new RuntimeException(e); } }

    interface IoVal { Object esegui() throws Exception; }

    static void lancia2(IoVal r, String contiene) {
        try { r.esegui(); } catch (java.io.IOException e) {
            verifica(e.getMessage().contains(contiene), "messaggio <" + e.getMessage() + ">");
            return;
        } catch (Exception e) { throw new RuntimeException(e); }
        throw new AssertionError("IOException attesa: " + contiene);
    }

    record Esito(int codice, String out, String err) {}

    static Esito cli(Path dir, Instant ora, String... a) {
        var args = new ArrayList<String>(List.of("--dir", dir.toString()));
        args.addAll(List.of(a));
        var o = new ByteArrayOutputStream();
        var e = new ByteArrayOutputStream();
        int c = Main.esegui(args.toArray(String[]::new), new PrintStream(o, true, StandardCharsets.UTF_8),
                new PrintStream(e, true, StandardCharsets.UTF_8), Clock.fixed(ora, ZoneOffset.UTC));
        return new Esito(c, o.toString(StandardCharsets.UTF_8), e.toString(StandardCharsets.UTF_8));
    }

    static Path tmp() {
        try { return Files.createTempDirectory("bastione-prova"); } catch (Exception e) { throw new RuntimeException(e); }
    }

    static Registro.Incidente inc(String conosciuto, String pre, String notifica, String finale) {
        return new Registro.Incidente("I-001", "t", Instant.parse(conosciuto), "si",
                pre == null ? null : Instant.parse(pre), notifica == null ? null : Instant.parse(notifica),
                finale == null ? null : Instant.parse(finale));
    }

    static void tutte() {
        PROVE.put("dati: scrittura e lettura, campi puliti", () -> {
            try {
                Path f = tmp().resolve("x.dat");
                Dati.scrivi(f, List.<String[]>of(new String[]{"a|b", "c\nd", "e"}));
                var r = Dati.leggi(f, 3);
                uguali(1, r.size(), "righe");
                uguali("a/b", r.get(0)[0], "pipe");
                uguali("c d", r.get(0)[1], "a capo");
                verifica(!Files.readString(f).contains("\r"), "solo \\n");
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        PROVE.put("dati: blocco di scrittura e sequenza lettura-modifica-scrittura", () -> {
            io(() -> {
                Path dir = tmp();
                try (Dati.Lock blocco = Dati.lock(dir)) {
                    blocco.scrivi(dir.resolve("x.dat"), List.<String[]>of(new String[]{"uno"}));
                    verifica(Files.exists(dir.resolve(".lock")), "file di blocco mancante");
                    boolean sovrapposto = false;
                    try (Dati.Lock altro = Dati.lock(dir)) {
                        verifica(altro != null, "blocco secondo");
                    } catch (java.nio.channels.OverlappingFileLockException e) {
                        sovrapposto = true;
                    }
                    verifica(sovrapposto, "due blocchi nella stessa JVM non devono sovrapporsi");
                }
                try (Dati.Lock blocco = Dati.lock(dir)) {
                    var righe = new ArrayList<>(Dati.leggi(dir.resolve("x.dat"), 1));
                    righe.add(new String[]{"due"});
                    blocco.scrivi(dir.resolve("x.dat"), righe);
                }
                uguali(2, Dati.leggi(dir.resolve("x.dat"), 1).size(), "righe dopo la scrittura bloccata");
                Registro reg = new Registro(dir, Catalogo.carica());
                reg.aggiungiAsset("Server", "server", "Light", "alta");
                reg.aggiungiAsset("Router", "rete", "Light", "media");
                uguali(2, reg.asset().size(), "asset registrati senza perdita");
                uguali("A-002", reg.asset().get(1).id(), "idi progressivo");
            });
        });
        PROVE.put("catalogo: caricato, coerente, con avvertenza e verifiche", () -> {
            try {
                var c = Catalogo.carica();
                uguali(List.of(), c.verifica(), "problemi di integrita");
                verifica(c.avvertenza.toLowerCase().contains("non sostituisce il parere di un consulente"), "avvertenza");
                verifica(c.controlli.keySet().stream().filter(k -> k.startsWith("ACN-")).count() >= 40, "controlli ACN");
                verifica(c.controlli.containsKey("CRA-14") && c.controlli.containsKey("IT-138-25"), "CRA e D.Lgs.");
                verifica(c.fonti.values().stream().allMatch(f -> f.url().startsWith("https://") && f.data().equals("2026-10-31")), "fonti con url e data");
                verifica(c.controlli.get("NIS2-21-2-a").verifica().startsWith("NON VERIFICATO"), "NIS2 non verificato su fonte ufficiale");
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        PROVE.put("catalogo: rileva fonte e corrispondenza sconosciute", () -> {
            var c = Catalogo.analizza(List.of("@avvertenza|non sostituisce",
                    "@fonte|f1|T|https://x|2026-10-31|VERIFICATO",
                    "X1|zzz|r|F|t|NOPE|VERIFICATO", "X2|f1|r|F|t||boh"));
            var p = c.verifica();
            verifica(p.stream().anyMatch(s -> s.contains("fonte sconosciuta")), "fonte");
            verifica(p.stream().anyMatch(s -> s.contains("corrispondenza sconosciuta")), "corrispondenza");
            verifica(p.stream().anyMatch(s -> s.contains("deve iniziare con")), "verifica");
            lancia(() -> Catalogo.analizza(List.of("@avvertenza|non sostituisce",
                    "@fonte|f1|T|https://x|2026-10-31|VERIFICATO",
                    "@fonte|f1|T2|https://y|2026-10-31|VERIFICATO")), "fonte duplicata");
            lancia(() -> Catalogo.analizza(List.of("@avvertenza|non sostituisce",
                    "@fonte|f1|T|https://x|2026-10-31|VERIFICATO",
                    "X1|f1|r|F|t||VERIFICATO", "X1|f1|r|F|t2||VERIFICATO")), "controllo duplicato");
        });
        PROVE.put("cronometri: 24 h, 72 h e mese dopo la notifica", () -> {
            var i = inc("2026-10-31T10:00:00Z", null, null, null);
            var s = Cronometri.calcola(i, Instant.parse("2026-10-31T11:00:00Z"));
            uguali(Instant.parse("2026-11-01T10:00:00Z"), s.get(0).limite(), "24h");
            uguali(Instant.parse("2026-11-03T10:00:00Z"), s.get(1).limite(), "72h");
            uguali(Cronometri.Stato.DA_CALCOLARE, s.get(2).stato(), "finale senza notifica");
            uguali(Cronometri.Stato.IN_CORSO, s.get(0).stato(), "in corso");
            uguali(Cronometri.Stato.IN_SCADENZA, Cronometri.calcola(i, Instant.parse("2026-11-01T05:00:00Z")).get(0).stato(), "ultime 6 ore");
            uguali(Cronometri.Stato.SCADUTO, Cronometri.calcola(i, Instant.parse("2026-11-01T10:00:01Z")).get(0).stato(), "scaduta");
            uguali(Cronometri.Stato.IN_SCADENZA, Cronometri.calcola(i, Instant.parse("2026-11-01T10:00:00Z")).get(0).stato(), "al limite esatto non e ancora scaduta");
        });
        PROVE.put("cronometri: invio dopo il limite e fine mese", () -> {
            var ora = Instant.parse("2026-12-01T00:00:00Z");
            var s = Cronometri.calcola(inc("2026-01-28T10:00:00Z", "2026-01-30T10:00:00Z", "2026-01-31T09:00:00Z", null), ora);
            uguali(Cronometri.Stato.INVIATO_IN_RITARDO, s.get(0).stato(), "pre dopo 24h");
            uguali(Cronometri.Stato.INVIATO_IN_TEMPO, s.get(1).stato(), "notifica entro 72h");
            uguali(Instant.parse("2026-02-28T09:00:00Z"), s.get(2).limite(), "31 gennaio + 1 mese = 28 febbraio");
            uguali(Cronometri.Stato.SCADUTO, s.get(2).stato(), "finale scaduta");
        });
        PROVE.put("registro: asset, rischi, punteggio e validazioni", () -> {
            try {
                var reg = new Registro(tmp(), Catalogo.carica());
                uguali("A-001", reg.aggiungiAsset("Server", "server", "Light", "alta").id(), "id asset");
                var r = reg.aggiungiRischio("A-001", "Disco rotto", 4, 4, null, List.of("ACN-PR.DS-11"));
                uguali("R-001", r.id(), "id rischio");
                uguali("alto", r.livello(), "livello");
                uguali("basso", new Registro.Rischio("x", "a", "d", 1, 5, "aperto", null, List.of()).livello(), "5 e basso");
                uguali("medio", new Registro.Rischio("x", "a", "d", 2, 6, "aperto", null, List.of()).livello(), "12 e medio");
                lancia(() -> { try { reg.aggiungiRischio("A-999", "x", 1, 1, null, List.of()); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "asset sconosciuto");
                lancia(() -> { try { reg.aggiungiRischio("A-001", "x", 6, 1, null, List.of()); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "da 1 a 5");
                lancia(() -> { try { reg.aggiungiRischio("A-001", "x", 1, 1, null, List.of("FALSO")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "controllo sconosciuto");
                lancia(() -> { try { reg.aggiungiAsset("n", "t", "r", "enorme"); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "criticita");
                reg.impostaStatoRischio("R-001", "chiuso");
                uguali("chiuso", reg.rischi().get(0).stato(), "stato");
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        PROVE.put("registro: incidente, ordine delle fasi", () -> {
            try {
                var reg = new Registro(tmp(), Catalogo.carica());
                var t0 = Instant.parse("2026-10-31T10:00:00Z");
                reg.apriIncidente("Ransomware", t0, "si");
                lancia(() -> { try { reg.registraInvio("I-001", "finale", t0.plusSeconds(60)); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "prima la notifica");
                lancia(() -> { try { reg.registraInvio("I-001", "pre", t0.minusSeconds(60)); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "non puo precedere");
                reg.registraInvio("I-001", "pre", t0.plusSeconds(3600));
                lancia(() -> { try { reg.registraInvio("I-001", "pre", t0.plusSeconds(7200)); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "gia registrata");
                reg.registraInvio("I-001", "notifica", t0.plusSeconds(7200));
                reg.registraInvio("I-001", "finale", t0.plusSeconds(86400));
                var i = reg.incidenti().get(0);
                verifica(i.pre() != null && i.notifica() != null && i.finale() != null, "tre fasi salvate");
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        PROVE.put("cli: --help e comando sconosciuto", () -> {
            var d = tmp();
            var e = cli(d, Instant.now(), "--help");
            uguali(0, e.codice(), "help");
            verifica(e.out().toLowerCase().contains("non sostituisce il parere"), "help con avvertenza");
            uguali(1, cli(d, Instant.now(), "boh").codice(), "sconosciuto");
            uguali(1, cli(d, Instant.now(), "asset", "aggiungi").codice(), "mancano opzioni");
        });
        PROVE.put("cli: catalogo", () -> {
            var d = tmp();
            var e = cli(d, Instant.now(), "catalogo", "verifica");
            uguali(0, e.codice(), "verifica: " + e.out());
            var m = cli(d, Instant.now(), "catalogo", "mostra", "ACN-PR.DS-11");
            verifica(m.out().contains("Backup") && m.out().contains("https://") && m.out().contains("2026-10-31"), "mostra con fonte e data");
            verifica(cli(d, Instant.now(), "catalogo", "elenco", "--fonte", "cra").out().contains("CRA-14"), "filtro fonte");
            verifica(cli(d, Instant.now(), "catalogo", "fonti").out().contains("NON VERIFICATO"), "fonti con stato");
        });
        PROVE.put("cli: flusso completo, codice 3 se scaduto, rapporto testo e html", () -> {
            var d = tmp();
            var t0 = Instant.parse("2026-10-31T10:00:00Z");
            uguali(0, cli(d, t0, "asset", "aggiungi", "--nome", "Sito <b>", "--tipo", "web", "--responsabile", "Light").codice(), "asset");
            uguali(0, cli(d, t0, "rischio", "aggiungi", "--asset", "A-001", "--descrizione", "Segreti nel repo", "--probabilita", "3",
                    "--impatto", "5", "--scadenza", "2026-01-01", "--controlli", "ACN-PR.PS-06,CRA-14").codice(), "rischio");
            uguali(0, cli(d, t0, "incidente", "apri", "--titolo", "Accesso anomalo", "--conosciuto", "2026-10-31T09:00:00+01:00", "--significativo", "si").codice(), "apri");
            var s1 = cli(d, t0.plusSeconds(3600), "incidente", "stato");
            uguali(0, s1.codice(), "ancora in tempo");
            verifica(s1.out().contains("IN_CORSO"), "in corso: " + s1.out());
            var s2 = cli(d, t0.plusSeconds(26 * 3600), "incidente", "stato", "I-001");
            uguali(3, s2.codice(), "pre-notifica scaduta");
            verifica(s2.out().contains("SCADUTO") && s2.out().contains("scaduto da"), "scaduto");
            uguali(0, cli(d, t0, "incidente", "invia", "I-001", "pre", "--quando", "2026-10-31T09:30:00Z").codice(), "invia pre");
            uguali(0, cli(d, t0, "incidente", "invia", "I-001", "notifica", "--quando", "2026-10-31T11:00:00Z").codice(), "invia notifica");
            uguali(0, cli(d, t0.plusSeconds(26 * 3600), "incidente", "stato").codice(), "tutto inviato in tempo");
            var testo = cli(d, t0, "rapporto");
            uguali(0, testo.codice(), "rapporto");
            verifica(testo.out().toLowerCase().contains("non sostituisce") && testo.out().contains("Segreti nel repo") && testo.out().contains("SCADUTO"), "testo: " + testo.out());
            var f = d.resolve("r.html");
            uguali(0, cli(d, t0, "rapporto", "--formato", "html", "--out", f.toString()).codice(), "html");
            try {
                String h = Files.readString(f);
                verifica(h.startsWith("<!doctype html>") && h.contains("Sito &lt;b&gt;") && !h.contains("Sito <b>"), "html con escape");
                verifica(h.toLowerCase().contains("non sostituisce"), "html con avvertenza");
            } catch (Exception e) { throw new RuntimeException(e); }
            uguali(1, cli(d, t0, "rapporto", "--formato", "pdf").codice(), "formato non valido");
        });
        PROVE.put("cli: incidente non significativo non ha scadenze", () -> {
            var d = tmp();
            var t0 = Instant.parse("2026-10-31T10:00:00Z");
            cli(d, t0, "incidente", "apri", "--titolo", "Falso allarme", "--significativo", "no");
            uguali(0, cli(d, t0.plusSeconds(10 * 86400), "incidente", "stato").codice(), "nessuna scadenza");
        });
        PROVE.put("catalogo: risorsa mancante, righe non valide, integrita", () -> {
            try {
                lancia2(() -> Catalogo.carica("/non/esiste.dat"), "non trovato");
                lancia(() -> Catalogo.analizza(List.of("X|a|b")), "riga di catalogo non valida");
                var c = Catalogo.analizza(List.of("@avvertenza|manca", "@fonte|f1|T|ftp://x|ieri|",
                        "X1|f1|r|F|t||"));
                var p = c.verifica();
                verifica(p.stream().anyMatch(s -> s.contains("avvertenza mancante")), "avvertenza");
                verifica(p.stream().anyMatch(s -> s.contains("URL non https")), "url");
                verifica(p.stream().anyMatch(s -> s.contains("data non valida")), "data");
                verifica(p.stream().anyMatch(s -> s.contains("verifica mancante") && s.startsWith("fonte")), "fonte senza verifica");
                verifica(p.stream().anyMatch(s -> s.startsWith("X1") && s.contains("verifica mancante")), "controllo senza verifica");
                var out = new ByteArrayOutputStream();
                uguali(1, Main.verificaCatalogo(c, new PrintStream(out, true, StandardCharsets.UTF_8)), "codice con problemi");
                verifica(out.toString(StandardCharsets.UTF_8).contains("problemi."), "conteggio problemi");
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        PROVE.put("dati: righe vuote e commenti ignorati, cartella di default", () -> {
            try {
                uguali(1, Dati.leggiRighe(List.of("", "  ", "# c", "a|b")).size(), "solo la riga dati");
                uguali(".bastione", Main.cartellaDefault(null), "default");
                uguali("/x", Main.cartellaDefault("/x"), "da ambiente");
                uguali(0, Dati.leggi(tmp().resolve("manca.dat"), 3).size(), "file assente");
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        PROVE.put("cronometri: invio senza limite e residuo", () -> {
            var ora = Instant.parse("2026-10-31T12:00:00Z");
            var s = Cronometri.calcola(inc("2026-10-31T10:00:00Z", null, null, "2026-10-31T11:00:00Z"), ora);
            uguali(Cronometri.Stato.INVIATO_IN_TEMPO, s.get(2).stato(), "finale senza notifica e senza limite");
            uguali("-", Cronometri.residuo(s.get(2), ora), "inviato: nessun residuo");
            uguali("-", Cronometri.residuo(new Cronometri.Scadenza("x", null, null, Cronometri.Stato.DA_CALCOLARE), ora), "senza limite");
        });
        PROVE.put("registro: validazioni di asset, rischi, stato e incidenti", () -> {
            try {
                var reg = new Registro(tmp(), Catalogo.carica());
                lancia(() -> io(() -> reg.aggiungiAsset(" ", "t", "r", "alta")), "obbligatori");
                lancia(() -> io(() -> reg.aggiungiAsset("n", " ", "r", "alta")), "obbligatori");
                lancia(() -> io(() -> reg.aggiungiAsset("n", "t", " ", "alta")), "obbligatori");
                reg.aggiungiAsset("n", "t", "r", "bassa");
                lancia(() -> io(() -> reg.aggiungiRischio("A-001", " ", 1, 1, null, List.of())), "descrizione obbligatoria");
                lancia(() -> io(() -> reg.aggiungiRischio("A-001", "x", 0, 1, null, List.of())), "da 1 a 5");
                lancia(() -> io(() -> reg.aggiungiRischio("A-001", "x", 1, 0, null, List.of())), "da 1 a 5");
                lancia(() -> io(() -> reg.aggiungiRischio("A-001", "x", 1, 6, null, List.of())), "da 1 a 5");
                reg.aggiungiRischio("A-001", "uno", 1, 1, java.time.LocalDate.parse("2026-01-01"), List.of());
                reg.aggiungiRischio("A-001", "due", 2, 2, null, List.of("CRA-14"));
                reg.impostaStatoRischio("R-002", "accettato");
                uguali("aperto", reg.rischi().get(0).stato(), "primo invariato");
                uguali("accettato", reg.rischi().get(1).stato(), "secondo cambiato");
                lancia(() -> io(() -> reg.impostaStatoRischio("R-001", "boh")), "aperto");
                lancia(() -> io(() -> reg.impostaStatoRischio("R-999", "chiuso")), "rischio sconosciuto");
                lancia(() -> io(() -> reg.apriIncidente(" ", Instant.now(), "si")), "titolo obbligatorio");
                lancia(() -> io(() -> reg.apriIncidente("t", Instant.now(), "forse")), "significativo");
                var t0 = Instant.parse("2026-10-31T10:00:00Z");
                reg.apriIncidente("a", t0, "si");
                reg.apriIncidente("b", t0, "si");
                lancia(() -> io(() -> reg.registraInvio("I-002", "boh", t0)), "fase:");
                reg.registraInvio("I-002", "notifica", t0);
                lancia(() -> io(() -> reg.registraInvio("I-002", "notifica", t0)), "notifica gia registrata");
                reg.registraInvio("I-002", "finale", t0);
                lancia(() -> io(() -> reg.registraInvio("I-002", "finale", t0)), "finale gia registrata");
                lancia(() -> io(() -> reg.registraInvio("I-999", "pre", t0)), "incidente sconosciuto");
                lancia(() -> Registro.leggiIstante("ieri"), "data e ora non valide");
                uguali(Instant.parse("2026-10-31T09:00:00Z"), Registro.leggiIstante("2026-10-31T10:00:00+01:00"), "fuso");
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        PROVE.put("cli: opzioni, errori e comandi di elenco", () -> {
            var d = tmp();
            var t0 = Instant.parse("2026-10-31T10:00:00Z");
            uguali(0, cli(d, t0, "-h").codice(), "-h");
            uguali(0, cli(d, t0).codice(), "nessun comando");
            uguali(1, cli(d, t0, "asset", "aggiungi", "--nome").codice(), "manca il valore");
            uguali(0, cli(d, t0, "asset", "elenco").codice(), "elenco vuoto");
            cli(d, t0, "asset", "aggiungi", "--nome", "S", "--tipo", "t", "--responsabile", "L", "--criticita", "alta");
            verifica(cli(d, t0, "asset", "elenco").out().contains("A-001\tS\tt\tL\talta"), "elenco asset");
            uguali(1, cli(d, t0, "rischio", "aggiungi", "--asset", "A-001", "--descrizione", "d", "--probabilita", "x", "--impatto", "1").codice(), "intero");
            uguali(1, cli(d, t0, "rischio", "aggiungi", "--asset", "A-001", "--descrizione", "d", "--probabilita", "1", "--impatto", "1", "--scadenza", "ieri").codice(), "data");
            uguali(0, cli(d, t0, "rischio", "aggiungi", "--asset", "A-001", "--descrizione", "d", "--probabilita", "1", "--impatto", "1").codice(), "senza scadenza e controlli");
            uguali(0, cli(d, t0, "rischio", "aggiungi", "--asset", "A-001", "--descrizione", "e", "--probabilita", "1", "--impatto", "1", "--scadenza", "2027-01-01").codice(), "con scadenza");
            verifica(cli(d, t0, "rischio", "elenco").out().contains("2027-01-01"), "elenco rischi");
            uguali(0, cli(d, t0, "rischio", "stato", "R-001", "chiuso").codice(), "stato");
            uguali(1, cli(d, t0, "rischio", "stato", "R-001").codice(), "manca lo stato");
            uguali(1, cli(d, t0, "catalogo", "mostra").codice(), "manca ID");
            uguali(1, cli(d, t0, "catalogo", "mostra", "NOPE").codice(), "controllo sconosciuto");
            uguali(0, cli(d, t0, "catalogo", "elenco").codice(), "elenco completo");
            uguali(0, cli(d, t0, "incidente", "apri", "--titolo", "x").codice(), "apri con valori di default");
            uguali(0, cli(d, t0, "incidente", "apri", "--titolo", "y", "--significativo", "no").codice(), "apri non significativo");
            uguali(0, cli(d, t0, "incidente", "invia", "I-001", "pre").codice(), "invia senza --quando");
            uguali(1, cli(d, t0, "incidente", "invia", "I-001").codice(), "manca la fase");
            var st = cli(d, t0, "incidente", "stato", "I-002");
            verifica(st.out().contains("non significativo") && !st.out().contains("I-001"), "filtro per ID");
            uguali(0, cli(d, t0, "incidente", "stato").codice(), "tutti, anche non significativi");
            var r = cli(d, t0, "rapporto");
            verifica(r.out().contains("non significativo: nessuna notifica") && r.out().contains("da valutare"), "rapporto con incidenti vari");
            uguali(0, cli(d, t0, "rapporto", "--out", d.resolve("r.txt").toString()).codice(), "rapporto su file");
            var vuoto = cli(tmp(), t0, "rapporto");
            verifica(vuoto.out().contains("(nessun dato)"), "sezioni vuote");
        });
        PROVE.put("rapporto: rischi alti e scaduti, chiusi, incidenti scaduti", () -> {
            var d = tmp();
            var t0 = Instant.parse("2026-10-31T10:00:00Z");
            cli(d, t0, "asset", "aggiungi", "--nome", "S", "--tipo", "t", "--responsabile", "L");
            String[] base = {"rischio", "aggiungi", "--asset", "A-001", "--probabilita", "4", "--impatto", "4"};
            for (String[] extra : new String[][]{{"--descrizione", "alto aperto scaduto", "--scadenza", "2026-01-01"},
                    {"--descrizione", "alto chiuso scaduto", "--scadenza", "2026-01-01"},
                    {"--descrizione", "alto futuro", "--scadenza", "2027-01-01"}}) {
                var a = new ArrayList<>(List.of(base));
                a.addAll(List.of(extra));
                uguali(0, cli(d, t0, a.toArray(String[]::new)).codice(), "rischio");
            }
            cli(d, t0, "rischio", "stato", "R-002", "chiuso");
            cli(d, t0, "incidente", "apri", "--titolo", "vero", "--conosciuto", "2026-10-01T00:00:00Z", "--significativo", "si");
            cli(d, t0, "incidente", "apri", "--titolo", "falso", "--significativo", "no");
            var r = cli(d, t0, "rapporto");
            verifica(r.out().contains("alti non chiusi: 2") && r.out().contains("2026-01-01 SCADUTO") && r.out().contains("Valore: 2"), "riepilogo");
            verifica(r.out().contains("Riesame: 2026-01-01; Controlli"), "scadenza chiusa senza SCADUTO");
        });
        PROVE.put("cli: errore di scrittura del rapporto", () -> {
            var d = tmp();
            uguali(1, cli(d, Instant.now(), "rapporto", "--out", d.resolve("no/esiste/r.txt").toString()).codice(), "IOException -> 1");
        });
        PROVE.put("cli: incidente stato con ID sconosciuto e un solo incidente", () -> {
            var d = tmp();
            var t0 = Instant.parse("2026-10-31T10:00:00Z");
            cli(d, t0, "incidente", "apri", "--titolo", "uno", "--significativo", "si");
            cli(d, t0, "incidente", "apri", "--titolo", "due", "--significativo", "si");
            var r = cli(d, t0, "incidente", "stato", "I-009");
            uguali(1, r.codice(), "ID sconosciuto -> 1");
            verifica(r.err().contains("incidente sconosciuto: I-009"), r.err());
            var u = cli(d, t0, "incidente", "stato", "I-002");
            uguali(0, u.codice(), "ID noto -> 0");
            verifica(u.out().contains("I-002 due") && !u.out().contains("I-001"), u.out());
        });
        PROVE.put("catalogo: righe speciali con campi mancanti", () -> {
            lancia(() -> Catalogo.analizza(List.of("@avvertenza")), "riga di catalogo non valida: @avvertenza");
            lancia(() -> Catalogo.analizza(List.of("@fonte|f1|T")), "riga di catalogo non valida: @fonte");
        });
        PROVE.put("dati: righe con numero di campi errato e nessun file temporaneo residuo", () -> io(() -> {
            var d = tmp();
            Files.writeString(d.resolve("asset.dat"), "A-001|solo|tre\n");
            var r = cli(d, Instant.now(), "asset", "elenco");
            uguali(1, r.codice(), "file corrotto -> 1");
            verifica(r.err().contains("asset.dat: riga A-001 con 3 campi invece di 5"), r.err());
            var e = tmp();
            Dati.scrivi(e.resolve("x.dat"), List.<String[]>of(new String[]{"a"}));
            try (var s = Files.list(e)) { uguali(List.of("x.dat"), s.map(p -> p.getFileName().toString()).toList(), "solo il file finale"); }
            var bloccato = e.resolve("cartella.dat");
            Files.createDirectories(bloccato.resolve("dentro"));
            lancia2(() -> { Dati.scrivi(bloccato, List.<String[]>of(new String[]{"a"})); return null; }, "cartella.dat");
            try (var s = Files.list(e)) { uguali(2L, s.count(), "il temporaneo e stato tolto dopo l'errore"); }
        }));
    }

    public static void main(String[] args) {
        tutte();
        int ko = 0;
        for (var p : PROVE.entrySet()) {
            try {
                p.getValue().run();
                System.out.println("ok   " + p.getKey());
            } catch (Throwable t) {
                ko++;
                System.out.println("FAIL " + p.getKey() + " -> " + t);
            }
        }
        System.out.println((PROVE.size() - ko) + " passate, " + ko + " fallite");
        System.exit(ko == 0 ? 0 : 1);
    }
}
