# ADR 0004: Formato a righe invece di JSON o XML

- Stato: accettata
- Data: 2026-10-31

## Contesto
Il JDK non ha un parser JSON; un parser proprio sarebbe superficie in più.

## Decisione
File di testo UTF-8, un record per riga, campi separati da `|`, scrittura atomica.

## Conseguenze
Diff leggibili in git e nessun parser esterno; un campo non può contenere `|` né andare a capo: in scrittura `|` diventa `/` e gli a capo diventano spazi.
