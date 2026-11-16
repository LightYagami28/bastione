# ADR 0002: Catalogo come dato, non come codice

- Stato: accettata
- Data: 2026-10-31

## Contesto
Le norme cambiano più spesso del programma.

## Decisione
I controlli stanno in `controlli.dat` con fonte, URL, data di lettura e stato `VERIFICATO`/`NON VERIFICATO`. `catalogo verifica` e i test impediscono fonti o corrispondenze inesistenti.

## Conseguenze
Si aggiorna il catalogo senza toccare il programma; l'aggiornamento richiede la lettura della fonte ufficiale.
