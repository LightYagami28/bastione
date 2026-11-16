# Architettura

Un solo programma Java (pacchetto `bastione`, circa 670 righe in `src/main/java`), solo JDK. Questa pagina riassume la mappa; le motivazioni sono in [docs/adr/](docs/adr/README.md) e in [docs/architettura.md](docs/architettura.md).

| Classe | Ruolo |
|---|---|
| `Main` | CLI, lettura delle opzioni, codici d'uscita (0 ok, 3 scadenza superata, 1 errore o uso errato, con messaggio su stderr). Riceve l'orologio (`java.time.Clock`) dai test |
| `Catalogo` | carica `catalogo/controlli.dat` dal jar (sola lettura), verifica fonti e corrispondenze |
| `Registro` | asset, rischi, incidenti; legge e scrive i file nella cartella `--dir` |
| `Dati` | formato a righe con `|` come separatore, scrittura atomica (file temporaneo e spostamento) |
| `Cronometri` | funzione pura: incidente e istante diventano le scadenze 24 h, 72 h, un mese |
| `Rapporto` | un modello unico (Registro, Catalogo, istante) reso in testo o HTML con escape |

## Flusso
`Main` legge gli argomenti, apre `Registro` e `Catalogo`, esegue il comando; `rapporto` e `incidente stato` chiamano `Cronometri` con l'istante dell'orologio.

## Dati su disco
`asset.dat`, `rischi.dat`, `incidenti.dat` nella cartella del registro: testo UTF-8, una riga per record, campi separati da `|`.

## Test
`src/test/java/bastione/Prove.java`: harness proprio, `PROVE.put("nome", () -> ...)`; il CLI si prova con `cli(dir, istante, argomenti...)` senza avviare processi.

## Moduli previsti
`bastione-catalogo`, `-prove`, `-asset`, `-rischi`, `-incidenti`, `-politiche`, `-continuita`, `-rapporti`, `-web` (README): oggi sono un unico programma.
