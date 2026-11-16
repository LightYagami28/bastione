# ADR 0003: Orologio iniettato nei cronometri

- Stato: accettata
- Data: 2026-10-31

## Contesto
Le scadenze 24 h / 72 h / un mese vanno provate senza attendere.

## Decisione
`Main.esegui` riceve un `java.time.Clock`; `Cronometri` è una funzione pura.

## Conseguenze
I test fissano l'ora e verificano le scadenze e il codice d'uscita 3.
