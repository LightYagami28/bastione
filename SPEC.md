# Bastione - specifica (versione 0.1.0)

## Scopo
Aiutare Light e le sue società a organizzare e dimostrare la conformità a NIS2 (D.Lgs.
138/2024 e misure ACN), CRA e metodi NIST. **Non sostituisce un consulente o un legale.**

## Funzionalità del nucleo
1. Catalogo controlli con fonti ufficiali, data di lettura e stato di verifica.
2. Registro asset, rischi, incidenti.
3. Cronometri di notifica degli incidenti significativi.
4. Rapporto testo/HTML.

## Architettura
Programma Java unico (pacchetto `bastione`), solo JDK standard, nessuna libreria di terzi.
`Main` (CLI) -> `Registro` (asset/rischi/incidenti, scrive file dati) + `Catalogo` (sola lettura,
incluso nel jar) + `Cronometri` (calcolo scadenze, funzione pura con orologio iniettato) +
`Rapporto` (modello a sezioni reso in testo e HTML) + `Dati` (lettura/scrittura file a righe).
Dettagli in `docs/architettura.md`.

## Formati dei dati
File UTF-8, fine riga `\n`, campi separati da `|`, righe vuote e righe `#` ignorate.
Un campo non può contenere `|` o a capo: in scrittura vengono sostituiti (`/`, spazio). Scrittura
atomica (file temporaneo + rinomina).

- `catalogo/controlli.dat`
  - `@avvertenza|testo`
  - `@fonte|id|titolo|url|data_lettura AAAA-MM-GG|verifica`
  - controllo: `id|fonte|rif|funzione|titolo|corrisponde (id separati da virgola)|verifica`
  - `verifica` inizia con `VERIFICATO` oppure `NON VERIFICATO`; `catalogo verifica` controlla fonti,
    corrispondenze, date, URL https e presenza dell'avvertenza.
- `asset.dat`: `id|nome|tipo|responsabile|criticita` (`bassa|media|alta`), id `A-001`.
- `rischi.dat`: `id|asset|descrizione|probabilita|impatto|stato|scadenza|controlli`; id `R-001`;
  stato `aperto|in-trattamento|accettato|chiuso`; scadenza `AAAA-MM-GG` o `-`; punteggio = P x I
  (1-5 ciascuno): <= 5 basso, <= 12 medio, altrimenti alto.
- `incidenti.dat`: `id|titolo|conosciuto|significativo|pre|notifica|finale`; istanti UTC ISO-8601 o `-`;
  `significativo` = `si|no|da-valutare`; id `I-001`.

## Cronometri
Fonte: D.Lgs. 138/2024 art. 25 c.5 (Gazzetta Ufficiale, letto il 2026-10-31):
- pre-notifica: entro 24 h da quando si è venuti a conoscenza dell'incidente significativo;
- notifica: entro 72 h da quando si è venuti a conoscenza;
- relazione finale: entro un mese dalla trasmissione della notifica (calcolo: un mese di calendario
  in UTC; 31 gennaio + 1 mese = 28 febbraio).

Stati: `IN_CORSO`, `IN_SCADENZA` (ultime 6 ore, anche al limite esatto), `SCADUTO`,
`INVIATO_IN_TEMPO`, `INVIATO_IN_RITARDO`, `DA_CALCOLARE` (finale prima della notifica).
Incidenti `da-valutare` mostrano i cronometri in modo conservativo; `no` non ne ha.
Le fasi si registrano in ordine e una sola volta; l'invio non può precedere la conoscenza.
Nota: le FAQ ACN (ISB.G.4) descrivono la notifica a 72 h con riferimento alla pre-notifica; Bastione
segue il testo di legge (72 h dalla conoscenza), più severo.

Per il CRA (art. 14) l'allerta è 24 h, la notifica 72 h, la relazione finale 14 giorni dopo la
correzione (vulnerabilità sfruttate) o un mese dalla notifica (incidenti gravi), dal 2026-09-11. Nel
nucleo è nel catalogo ma non ha ancora un cronometro dedicato (roadmap).

## CLI
Vedi `--help`. Codici d'uscita: 0 ok, 1 errore o uso errato, 3 `incidente stato` con scadenza superata
(utile per script e CI).

## Sicurezza
Nessuna rete, nessun segreto, nessun processo esterno. Input convalidati (intervalli, insiemi
ammessi, riferimenti esistenti nel catalogo e nel registro). Output HTML con escape di `& < > " '`.
Il registro contiene dati sensibili dell'organizzazione: permessi della cartella a carico di chi lo
usa. Vedi `SECURITY.md`.

## Stack
Java 25 (Temurin 25.0.5 LTS), `javac`/`jar` con `build.ps1` e `build.sh`, CI su GitHub Actions (solo Linux; Windows verificato in locale)
(`actions/checkout` v7.0.1, `actions/setup-java` v6.1.0, fissate per SHA).

## Limiti noti
- Catalogo: solo misure di base ACN per soggetti **essenziali** (Allegato 2). Il testo è quello della
  Determinazione 164179/2025; la Determinazione 379907 del 19/12/2025 (in vigore dal 15/01/2026) lo
  ha modificato: **non letto, NON VERIFICATO**.
- NIS2 (art. 20, 21(2), 23) e CRA (articoli, Allegato I), NIST SSDF/CSF (pratiche e categorie):
  **NON VERIFICATO sulle fonti ufficiali**. Il sito EUR-Lex non è stato leggibile da strumenti
  automatici il 2026-10-31; l'art. 21(2) è stato letto su un sito non ufficiale. Da riscontrare.
- Le corrispondenze fra norme sono interpretazioni nostre, non ufficiali.
- Nessun blocco tra processi: due scritture simultanee sul registro possono perdersi.
- Nessun fuso orario locale nei rapporti: tutto in UTC.

## Roadmap verso il README
Prove automatiche da Trama, Vaglio, Cantiere e Sentinella; Allegato 1 (soggetti importanti) e testo
ACN aggiornato; riscontro delle fonti UE su EUR-Lex; cronometri CRA; politiche versionate in Trama;
continuità (backup e prove di ripristino); formazione degli organi di gestione; valutazione dell'ambito
(essenziale/importante); cruscotto web (`bastione-web`); firma e audit append-only del registro.
