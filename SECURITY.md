# Sicurezza

Repository privato. Segnalare vulnerabilità direttamente a Light (Alessandro Maule), non in issue pubbliche.

Principi: nessuna libreria di terzi, nessuna rete, nessun segreto nel codice o nei dati di esempio, input convalidati,
HTML con escape. Il registro (`.bastione/`) contiene dati sensibili dell'organizzazione: non committarlo, proteggere
la cartella con i permessi del sistema operativo e cifrare il disco. Limiti noti in `SPEC.md`.

## Checklist applicate (2026-11-21)

Data: 2026-11-21. Protocollo: `Sistema riscrittura completa` (riscrittura completa ma non integrale, API e comportamento preservati; HTTPS obbligatorio; OWASP Top 10 2025; NIST CSF 2.0 / SSDF SP 800-218; PR atomiche). Stack: Java 25 LTS, solo JDK, CLI locale senza rete e senza dipendenze di terzi.

### Checklist esaminate

| Checklist | Esito |
|---|---|
| `Checklist sicurezza Java e Kotlin.md` | applicata — dettaglio sotto |
| `Checklist sicurezza database.md` | non applicabile: nessun DBMS, SQL o credenziali DB; persistenza su file `.dat` locali con lock di processo e scrittura atomica |
| `Checklist sicurezza codice siti web.md` | non applicabile: nessun server HTTP, endpoint, cookie, CORS o CSRF; l'unico HTML è il rapporto locale, con escape per contesto |
| `Checklist sicurezza codice C#.md`, `... codice Go.md`, `... libreria PHP.md`, `... Python.md`, `... TypeScript e JavaScript.md`, `... Rust.md`, `... Lua.md`, `... C e C++.md` | non applicabile: nessun codice in queste lingue |
| `Checklist sicurezza PowerShell.md` | applicabile a `build.ps1`: `$ErrorActionPreference = 'Stop'`, argomenti separati, nessun `Invoke-Expression`, nessun segreto |
| `Checklist sicurezza Shell e Bash.md` | applicabile a `build.sh`: `set -Eeuo pipefail`, percorso risolto, argomenti separati, nessun `eval`/`source` |
| `Checklist sicurezza CI CD e container.md` | non applicabile al codice: workflow CI rimossi dai repo privati su richiesta, nessun container; controlli equivalenti eseguiti in locale con `-Werror` |
| `security_rules_max.txt` | applicata — regole A–G |

### Dettaglio — Java e Kotlin

**1. Build e dipendenze.** Versioni pinnate: JDK 25 LTS con `--release 25`; zero dipendenze di terzi, quindi lockfile, SBOM e dependency-check non applicabili. SAST: `javac -Xlint:all -Werror` più scansione segreti con Sentinella. SpotBugs/Checkstyle non applicabili (progetto monolinguaggio, zero librerie). Nessuna soppressione o eccezione. Dipendenze non usate: nessuna.

**2. Validazione e injection.** Input validato nel punto d'uso con allowlist (`CRITICITA`, `STATI_RISCHIO`, `SIGNIFICATIVO`), parsing di interi/date con gestione esplicita degli errori, conteggio esatto dei campi per riga (`Dati.leggi`, `Catalogo.campi`) e pulizia dei separatori (`Dati.pulisci`). Nessun JSON/XML. SQL parametrizzato, nomi di colonne dinamici e deserializzazione: non applicabili — nessun database, nessun `ObjectInputStream`, solo file dati testuali validati.

**3. Autenticazione e autorizzazione.** Spring Security, `@PreAuthorize`, BCrypt/Argon2, MFA, sessioni, CSRF e CORS: non applicabili — CLI locale monoutente, senza endpoint o sessioni. I dati del registro restano fuori dal repo, protetti a livello di filesystem.

**4. Crittografia, log e risorse.** Nessuna cifratura e nessun hash MD5/SHA-1 nel codice; JCA/JCE non applicabile. Log tecnici solo a livello `FINE`; i messaggi d'errore della CLI contengono solo il messaggio di validazione o il nome del file, mai stack trace né segreti (per una CLI locale il percorso del file non è un'informazione riservata); nessun segreto nei log. `try-with-resources` per stream, lock e canali; `Runtime.exec` non usato (nessun processo esterno).

**5. JVM e container.** Runtime JDK 25 LTS aggiornato; JMX/debug non attivi. Container non applicabile (CLI locale). Test: harness `Prove.java` con 22 prove, inclusi casi negativi, valori limite e integrità; zero test saltati.

### Regole trasversali obbligatorie

- **HTTPS:** nessun URL di rete nel codice; i test negativi usano `ftp://` come esempio non-https; `Catalogo.verifica()` rifiuta qualsiasi fonte che non inizi con `https://`. Nessun `http://` restante nel sorgente.
- **OWASP Top 10 2025:** A01/A02/A03/A07 non applicabili (CLI locale, zero dipendenze, zero auth); A04 coperto da assenza di crypto debole; A05 coperto da validazione ed escape HTML (`Rapporto.esc`); A06/A10 coperti da fail-closed e messaggi generici; A08 coperto da assenza di deserializzazione; A09 coperto da log senza segreti.
- **OWASP LLM Top 10 2025:** non applicabile — nessun uso di LLM/GenAI/embedding/RAG.
- **NIST CSF 2.0 / SSDF:** secure-by-design (zero dipendenze, zero rete), threat model e limiti noti in `SPEC.md`, verifica riproducibile via build locale.
- **ZERO errori, warning e soppressioni:** nessuna direttiva di soppressione nel codice; build con `-Xlint:all -Werror`.
- **Commit atomici:** una sola modifica coerente per commit, firmata GPG come Light Yagami, senza tracce di AI; workflow non aggiunti.

### Approfondimento avanzato

Voci di processo (threat modeling, ASVS, Cheat Sheet, Secure SDLC, gestione segreti, SBOM, firma artifact, CI rafforzato, logging/alerting, incident response, backup, conformità, matrice di test, prerilascio): applicabili come procedure al progetto, non come codice in una CLI senza rete e senza dipendenze. Il loro stato è documentato in `SPEC.md`; nessuna di esse introduce una violazione nel codice.

### Verifica (2026-11-21)

Comando: `powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1 test` (equivalente a `javac --release 25 -Xlint:all -Werror`).
Esito: `Creato out/bastione.jar`; `22 passate, 0 fallite`; `EXIT=0`. Warning: 0. Soppressioni: 0.
Comando aggiuntivo: `bash -n build.sh` → `BASH_N_EXIT=0` (sintassi valida). `bash build.sh test` non verificato in questo ambiente: la bash è WSL e espone solo `javac.exe`, mentre lo script invoca `javac`; la verifica ufficiale resta `build.ps1`, che passa.
