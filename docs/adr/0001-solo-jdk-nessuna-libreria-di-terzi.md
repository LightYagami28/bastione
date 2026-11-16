# ADR 0001: Solo JDK, nessuna libreria di terzi

- Stato: accettata
- Data: 2026-10-31

## Contesto
Bastione tratta dati sensibili di conformità e deve essere verificabile da chi lo usa.

## Decisione
Nessuna dipendenza: `javac` e `jar` da script, nessun Gradle o Maven. La copertura si misura solo in CI con JaCoCo, strumento di sviluppo.

## Conseguenze
Superficie di attacco e catena di fornitura minime; tutto il codice è leggibile. Serve scrivere in proprio ciò che altrove è in una libreria.
