// Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
package bastione;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Scadenze di notifica di un incidente significativo (D.Lgs. 138/2024 art. 25 c.5, verificato il 2026-10-31):
 * pre-notifica entro 24 h e notifica entro 72 h da quando si ha conoscenza; relazione finale entro un mese
 * dalla trasmissione della notifica.
 */
final class Cronometri {
    private Cronometri() {}

    enum Stato { INVIATO_IN_TEMPO, INVIATO_IN_RITARDO, IN_CORSO, IN_SCADENZA, SCADUTO, DA_CALCOLARE }

    record Scadenza(String fase, Instant limite, Instant inviato, Stato stato) {}

    static final Duration PREAVVISO = Duration.ofHours(6);

    static List<Scadenza> calcola(Registro.Incidente i, Instant ora) {
        var r = new ArrayList<Scadenza>();
        r.add(voce("pre", i.conosciuto().plus(Duration.ofHours(24)), i.pre(), ora));
        Instant lim72 = i.conosciuto().plus(Duration.ofHours(72));
        r.add(voce("notifica", lim72, i.notifica(), ora));
        // shortcut: "un mese" = un mese di calendario in UTC; se la norma o l'ACN chiariscono altro, rivedere qui.
        Instant limFin = i.notifica() == null ? null
                : i.notifica().atZone(ZoneOffset.UTC).plusMonths(1).toInstant();
        r.add(voce("finale", limFin, i.finale(), ora));
        return r;
    }

    private static Scadenza voce(String fase, Instant limite, Instant inviato, Instant ora) {
        if (limite == null && inviato == null) return new Scadenza(fase, null, null, Stato.DA_CALCOLARE);
        if (inviato != null) {
            boolean tardi = limite != null && inviato.isAfter(limite);
            return new Scadenza(fase, limite, inviato, tardi ? Stato.INVIATO_IN_RITARDO : Stato.INVIATO_IN_TEMPO);
        }
        if (ora.isAfter(limite)) return new Scadenza(fase, limite, null, Stato.SCADUTO);
        boolean presto = Duration.between(ora, limite).compareTo(PREAVVISO) <= 0;
        return new Scadenza(fase, limite, null, presto ? Stato.IN_SCADENZA : Stato.IN_CORSO);
    }

    /** Tempo residuo leggibile ("2h 05m", "scaduto da 1h 10m"). */
    static String residuo(Scadenza s, Instant ora) {
        if (s.limite() == null || s.inviato() != null) return "-";
        Duration d = Duration.between(ora, s.limite());
        String t = d.abs().toHours() + "h " + String.format("%02d", d.abs().toMinutesPart()) + "m";
        return d.isNegative() ? "scaduto da " + t : t;
    }
}
