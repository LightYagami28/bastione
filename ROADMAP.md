---
repo: LightYagami28/bastione
tags: [roadmap]
---
# Roadmap

## Obiettivo
Sistema proprietario di controllo della conformità di Light per NIS2 (D.Lgs. 138/2024, misure ACN), Cyber Resilience Act europeo e metodi NIST (SSDF, CSF).

Stato: 0.1.0 (primo nucleo funzionante). La fonte di dettaglio è la sezione «Roadmap» di [SPEC.md](SPEC.md), riletta e confrontata con il codice il 2026-11-21; questo file ne è la vista corta.

## Fatto recente
- Scritture del registro protette da blocco su file (`Dati.Lock`, `dir/.lock`): la sequenza lettura-modifica-scrittura è atomica anche tra processi diversi. Chiuso il limite «nessun blocco tra processi» segnalato nel codice; coperto da test su `Prove`.
- Catalogo delle voci con stato dichiarato (verificata o NON VERIFICATA sulle fonti ufficiali).

## In corso
- Nessuna PR aperta.
- Copertura al 100% (JaCoCo 0.8.16 già in CI).
- Riscontro delle fonti UE su EUR-Lex e lettura della Determinazione ACN 379907/2025.

## Prossimi passi
1. Portare la copertura al 100%.
2. Correggere il classpath di `build.sh` su Git Bash (separatore `;`).
3. Riscontrare le fonti UE su EUR-Lex e leggere la Determinazione ACN 379907/2025; aggiungere l'Allegato 1 (soggetti importanti).
4. Cronometri CRA (Cyber Resilience Act).
5. Prove automatiche da Trama, Vaglio, Cantiere e Sentinella; politiche versionate in Trama.
6. Continuità (backup e prove di ripristino), formazione degli organi di gestione, valutazione dell'ambito.
7. Cruscotto web (`bastione-web`), firma e audit append-only del registro.

## Problemi noti
- Le voci del catalogo con stato `NON VERIFICATO` sono lavoro di riscontro sulle fonti ufficiali, non codice (SPEC.md, «Limiti noti»).
- Classpath di `build.sh` da correggere su Git Bash.

## Blocchi
- Decisione di Light sul linguaggio delle Officine: la Roadmap Officine indica Go 1.27, il codice è Java.
- Accesso e riscontro delle fonti ufficiali (EUR-Lex, ACN) per il catalogo.
- Minuti delle GitHub Actions limitati per la CI multi-sistema.

## Non previsto
Vedi la sezione «Fuori ambito» di [SPEC.md](SPEC.md). Le decisioni ancora aperte sono nella sezione «Decisioni aperte per il proprietario» dello stesso file.

## Come proporre una voce
Apri una discussione nella categoria Ideas ([Discussions](https://github.com/LightYagami28/bastione/discussions)); le voci accettate ricevono l'etichetta `roadmap`.

## Verifica 2026-11-21
Rianalisi completata: `./build.ps1 test` con JDK 25 e `-Xlint:all -Werror` (22 test superati, 0 falliti, 0 warning). Nessuna soppressione presente nei sorgenti.
