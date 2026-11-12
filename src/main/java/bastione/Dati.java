// Copyright (c) 2026 Alessandro Maule (Light). Tutti i diritti riservati.
package bastione;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** File dati a righe, campi separati da '|', UTF-8, fine riga '\n', commenti con '#'. */
final class Dati {
    private Dati() {}

    static List<String[]> leggiRighe(List<String> righe) {
        var r = new ArrayList<String[]>();
        for (String l : righe) {
            if (l.isBlank() || l.startsWith("#")) continue;
            r.add(l.split("\\|", -1));
        }
        return r;
    }

    /** Legge un file dati del registro; ogni riga deve avere esattamente {@code campi} campi. */
    static List<String[]> leggi(Path f, int campi) throws IOException {
        if (!Files.exists(f)) return new ArrayList<>();
        var r = leggiRighe(Files.readAllLines(f, StandardCharsets.UTF_8));
        for (String[] c : r)
            if (c.length != campi) throw new IOException(f.getFileName() + ": riga " + c[0] + " con " + c.length + " campi invece di " + campi);
        return r;
    }

    /** Un campo non puo contenere '|' ne a capo: li sostituiamo (formato semplice, nessun escape). */
    static String pulisci(String s) {
        return s.replace('|', '/').replace('\r', ' ').replace('\n', ' ').strip();
    }

    /** Scrittura atomica: file temporaneo nella stessa cartella poi rinomina. */
    static void scrivi(Path f, List<String[]> righe) throws IOException {
        var sb = new StringBuilder();
        for (String[] r : righe) {
            for (int i = 0; i < r.length; i++) sb.append(i > 0 ? "|" : "").append(pulisci(r[i]));
            sb.append('\n');
        }
        Files.createDirectories(f.toAbsolutePath().getParent());
        Path tmp = Files.createTempFile(f.toAbsolutePath().getParent(), "bst", ".tmp");
        try {
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            sposta(tmp, f);
        } finally {
            Files.deleteIfExists(tmp); // dopo una rinomina riuscita non c'e piu; dopo un errore non resta in giro
        }
    }

    private static void sposta(Path tmp, Path f) throws IOException {
        try {
            Files.move(tmp, f, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
