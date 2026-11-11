# SPEC: Bastione (nucleo v0.1.0)

## Obiettivo

Il nucleo di Bastione è finito quando una CLI senza dipendenze di terzi tiene il
catalogo dei controlli NIS2, ACN, CRA e NIST con fonte, data di lettura e stato
di verifica, un registro di asset, rischi e incidenti, i cronometri di notifica
degli incidenti significativi e un rapporto in testo o HTML, con coverage 100%,
SonarCloud A/A/A e zero avvisi in compilazione e test. Bastione aiuta a
organizzare e dimostrare la conformità e **non sostituisce un consulente o un
legale**.

## Stato attuale verificato

Letto dai file e provato il 2026-11-11, ramo `main`. Software proprietario
(`LICENSE`), solo JDK, nessuna rete.

| Funzione | Classe | Sorgente |
| --- | --- | --- |
| CLI | `Main` | `src/main/java/bastione/Main.java` |
| Catalogo (sola lettura, nel jar) | `Catalogo` | `Catalogo.java`, `src/main/resources/catalogo/controlli.dat` |
| Registro di asset, rischi, incidenti | `Registro` | `Registro.java` |
| Cronometri di notifica (funzione pura, orologio iniettato) | `Cronometri` | `Cronometri.java` |
| Rapporto testo e HTML | `Rapporto` | `Rapporto.java` |
| Lettura e scrittura dei file a righe | `Dati` | `Dati.java` |
| Test con harness proprio | `Prove` | `src/test/java/bastione/Prove.java` |

Versioni lette dai file:

| Componente | Versione | File |
| --- | --- | --- |
| Java | 25 LTS (`--release 25`, Temurin in CI) | `build.sh`, workflow |
| actions/checkout | v7.0.1 (SHA) | `ci.yml`, `sonarcloud.yml` |
| actions/setup-java | v6.2.0 (SHA) | `ci.yml`, `sonarcloud.yml` |
| JaCoCo (solo in CI, da Maven Central) | 0.8.13 (ultima: 0.8.16) | `sonarcloud.yml` |

Esito del 2026-11-11 con JDK 25.0.5 su Windows: compilazione con `-Xlint:all
-Werror` riuscita, `Prove` riporta «11 passate, 0 fallite», `catalogo verifica`
riporta «Catalogo coerente: 64 controlli, 7 fonti». Il codice conta 841 righe
tra `src/main` e `src/test`. Coverage misurata in locale con JaCoCo 0.8.16:
righe 92,8% (320 su 345), rami 78,8% (223 su 283), istruzioni 89,7% (2996 su
3340). Il 100% richiesto non è raggiunto.

CI: `ci.yml` (solo `ubuntu-latest`) e `sonarcloud.yml` (test con agente JaCoCo e
report XML, scansione solo con `SONAR_TOKEN`).

Incongruenze trovate:

- Il vecchio SPEC indicava `actions/setup-java` v6.1.0; il workflow ha v6.2.0.
- JaCoCo in CI è alla 0.8.13, l'ultima è la 0.8.16.
- Con Git Bash su Windows `./build.sh` compila ma il passo dei test fallisce
  (`ClassNotFoundException: bastione.Prove`) perché il classpath usa `:` invece
  di `;`; su Windows si usa `build.ps1` (CI solo Linux). `cantiere` gestisce già
  il caso nel proprio `build.sh`.

## Architettura

Pacchetto `bastione`, solo JDK. `Main` (CLI) usa `Registro` (scrive i file
dati), `Catalogo` (sola lettura), `Cronometri` e `Rapporto` (modello a sezioni
reso in testo e HTML); `Dati` legge e scrive i file a righe. Dettagli in
[docs/architettura.md](docs/architettura.md).

### Formati dei dati

File UTF-8, fine riga `\n`, campi separati da `|`, righe vuote e righe `#`
ignorate. Un campo non può contenere `|` né a capo: in scrittura sono
sostituiti. Scrittura atomica (file temporaneo e rinomina).

- `catalogo/controlli.dat`: `@avvertenza|testo`;
  `@fonte|id|titolo|url|data_lettura|verifica`; controllo
  `id|fonte|rif|funzione|titolo|corrisponde|verifica`. `verifica` inizia con
  `VERIFICATO` o `NON VERIFICATO`. `catalogo verifica` controlla fonti,
  corrispondenze, date, URL https e presenza dell'avvertenza.
- `asset.dat`: `id|nome|tipo|responsabile|criticita` (`bassa|media|alta`), id
  `A-001`.
- `rischi.dat`:
  `id|asset|descrizione|probabilita|impatto|stato|scadenza|controlli`, id
  `R-001`, stato `aperto|in-trattamento|accettato|chiuso`, punteggio probabilità
  per impatto (1-5 ciascuno): fino a 5 basso, fino a 12 medio, altrimenti alto.
- `incidenti.dat`: `id|titolo|conosciuto|significativo|pre|notifica|finale`,
  istanti UTC ISO-8601 o `-`, `significativo` = `si|no|da-valutare`, id `I-001`.

### Cronometri

Fonte: D.Lgs. 138/2024 art. 25 c.5 (Gazzetta Ufficiale, letto il 2026-10-31):
pre-notifica entro 24 h dalla conoscenza dell'incidente significativo, notifica
entro 72 h dalla conoscenza, relazione finale entro un mese dalla notifica (un
mese di calendario in UTC: 31 gennaio più 1 mese = 28 febbraio). Stati:
`IN_CORSO`, `IN_SCADENZA` (ultime 6 ore), `SCADUTO`, `INVIATO_IN_TEMPO`,
`INVIATO_IN_RITARDO`, `DA_CALCOLARE`. Gli incidenti `da-valutare` mostrano i
cronometri in modo conservativo; `no` non ne ha. Le FAQ ACN descrivono la
notifica a 72 h con riferimento alla pre-notifica: Bastione segue il testo di
legge (72 h dalla conoscenza), più severo. Per il CRA (art. 14) i termini sono
nel catalogo ma non c'è ancora un cronometro dedicato.

### Interfacce

Solo CLI (`--help`): comandi `catalogo`, `asset`, `rischio`, `incidente`,
`rapporto`. Cartella del registro: `--dir` o variabile `BASTIONE_DIR`
(predefinita `.bastione`). Codici d'uscita: 0 ok, 1 errore o uso errato, 3
`incidente stato` con scadenza superata.

## Requisiti funzionali

1. Il catalogo è coerente e dichiara per ogni voce fonte, data e stato di
   verifica. Accettazione: `catalogo verifica` termina con 0.
2. Il registro convalida gli input (intervalli, insiemi ammessi, riferimenti
   esistenti). Accettazione: i test di `Prove` sul registro passano.
3. I cronometri calcolano 24 h, 72 h e un mese di calendario e gli stati.
   Accettazione: i test dei cronometri passano, compresi i casi al limite.
4. `incidente stato` esce con 3 se una scadenza è superata. Accettazione: test
   sul codice d'uscita.
5. Il rapporto in HTML esegue l'escape di `& < > " '` e riporta l'avvertenza.
   Accettazione: test del rapporto.
6. Coverage 100%. Accettazione: JaCoCo sui test riporta 100% di righe e rami
   (oggi 92,8% e 78,8%).

## Requisiti non funzionali

- Sicurezza: nessuna rete, nessun segreto, nessun processo esterno; input
  convalidati; HTML con escape; il registro contiene dati sensibili
  dell'organizzazione (permessi della cartella a carico di chi lo usa e dati mai
  in repository pubblici). Segnalazioni: `SECURITY.md`.
- Accessibilità: il rapporto HTML deve rispettare WCAG 2.2 AA (struttura
  semantica, contrasto, lingua). Verifica con strumento: da fare.
- Privacy/GDPR: il registro può contenere nomi dei responsabili; resta locale.
- Qualità: coverage 100%, SonarCloud A/A/A con hotspot A, zero avvisi
  (`-Xlint:all -Werror`), nessuna libreria di terzi, JDK all'ultima LTS.

## Limiti noti

- Catalogo: solo misure di base ACN per soggetti essenziali (Allegato 2). Il
  testo è quello della Determinazione 164179/2025; la Determinazione 379907 del
  19/12/2025 lo ha modificato: non letta, NON VERIFICATO.
- NIS2 (art. 20, 21(2), 23), CRA (articoli, Allegato I) e NIST SSDF/CSF
  (pratiche e categorie): NON VERIFICATO sulle fonti ufficiali; EUR-Lex non era
  leggibile da strumenti automatici il 2026-10-31. Da riscontrare.
- Le corrispondenze fra norme sono interpretazioni nostre, non ufficiali.
- Nessun blocco tra processi: due scritture simultanee sul registro possono
  perdersi.
- Tutto in UTC, nessun fuso orario locale nei rapporti.

## Roadmap

1. Portare la coverage al 100% e aggiornare JaCoCo in CI alla 0.8.16.
2. Correggere il classpath di `build.sh` su Git Bash (separatore `;`).
3. Riscontrare le fonti UE su EUR-Lex e leggere la Determinazione 379907/2025;
   aggiungere l'Allegato 1 (soggetti importanti).
4. Cronometri CRA.
5. Prove automatiche da Trama, Vaglio, Cantiere e Sentinella; politiche
   versionate in Trama.
6. Continuità (backup e prove di ripristino), formazione degli organi di
   gestione, valutazione dell'ambito.
7. Cruscotto web (`bastione-web`), firma e audit append-only del registro.

## Fuori ambito

- Consulenza legale o certificazione di conformità.
- Invio automatico delle notifiche alle autorità.
- Librerie di terzi nel nucleo.

## Decisioni aperte per il proprietario

- Accettare JaCoCo come strumento di misura solo in CI.
- Chi riscontra le fonti ufficiali (le voci NON VERIFICATO) e con quale
  scadenza.
- Come proteggere e archiviare il registro (permessi, cifratura, backup).

## Come verificare

```bash
./build.ps1                          # Windows; build.sh su Linux e macOS
java -jar out/bastione.jar catalogo verifica
java -jar out/bastione.jar --dir /tmp/prova incidente stato
```

La seconda riga mostra il codice d'uscita 3 solo se ci sono scadenze superate.
