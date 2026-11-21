# Roadmap

Stato: Bastione è alla versione 0.1.0 (primo nucleo funzionante). La fonte di dettaglio è la sezione «Roadmap» di [SPEC.md](SPEC.md), riletta e confrontata con il codice il 2026-11-21; questo file ne è la vista corta.

Le voci del catalogo con stato `NON VERIFICATO` sono lavoro di riscontro sulle fonti ufficiali, non codice (vedi SPEC.md, «Limiti noti»).

## Completato

- Scritture del registro protette da blocco su file (`Dati.Lock`, `dir/.lock`): la sequenza lettura-modifica-scrittura è atomica anche tra processi diversi. Chiuso il limite «nessun blocco tra processi» segnalato nel codice; coperto da test su `Prove`.

## Prossimi passi, in ordine di priorità

1. Portare la copertura al 100% (in CI c'è già JaCoCo 0.8.16).
2. Correggere il classpath di `build.sh` su Git Bash (separatore `;`).
3. Riscontrare le fonti UE su EUR-Lex e leggere la Determinazione ACN 379907/2025; aggiungere l'Allegato 1 (soggetti importanti).
4. Cronometri CRA (Cyber Resilience Act).
5. Prove automatiche da Trama, Vaglio, Cantiere e Sentinella; politiche versionate in Trama.
6. Continuità (backup e prove di ripristino), formazione degli organi di gestione, valutazione dell'ambito.
7. Cruscotto web (`bastione-web`), firma e audit append-only del registro.

## Non previsto

Vedi la sezione «Fuori ambito» di [SPEC.md](SPEC.md). Le decisioni ancora aperte sono nella sezione «Decisioni aperte per il proprietario» dello stesso file.

## Come proporre una voce

Apri una discussione nella categoria Ideas ([Discussions](https://github.com/LightYagami28/bastione/discussions)); le voci accettate ricevono l'etichetta `roadmap`.

## Verifica 2026-11-21

Rianalisi completata: `./build.ps1 test` con JDK 25 e `-Xlint:all -Werror`
(22 test superati, 0 falliti, 0 warning). Nessuna soppressione presente nei sorgenti.