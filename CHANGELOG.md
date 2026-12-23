# Registro delle modifiche

Tutte le modifiche rilevanti sono qui, nel formato di [Keep a Changelog](https://keepachangelog.com/it-IT/1.1.0/).

## [Non rilasciato]

### Aggiunto
- Modello di issue per richieste di funzionalità in `.github/ISSUE_TEMPLATE/`.
- Analisi SonarQube Cloud in CI con copertura JaCoCo 0.8.16 (checksum verificato).
- File di progetto: ROADMAP, FAQ, ARCHITECTURE, TROUBLESHOOTING, GLOSSARY, ADR, AUTHORS, ACKNOWLEDGMENTS, CITATION.cff, THIRD_PARTY_NOTICES, VERSION, `.env.example`, Makefile, dev container, modelli per le Discussions, etichette e loro sincronizzazione.

### Modificato
- README: badge della versione e sezioni per contribuire e per la sicurezza.
- SPEC aggiornata e verificabile contro il codice (2026-11-11).
- Dependabot: controllo settimanale, massimo 5 PR aperte, cooldown di 7 giorni.
- Refactor: caricamento del catalogo, cartella predefinita e comando `catalogo verifica` collaudabili.

### Corretto
- Validazione dei campi nei file dati; un ID incidente sconosciuto è segnalato; nessun file temporaneo residuo dopo la scrittura.
- Test estesi fino al 100% delle righe e dei rami testabili.

## 0.1.0 - 2026-10-31
Primo nucleo funzionante.
- Catalogo controlli in file dati (40 misure ACN di base, NIS2, D.Lgs. 138/2024 art. 25, CRA, NIST) con fonti, date e stato di verifica; avvertenza che non sostituisce un consulente.
- Registro di asset, rischi e incidenti con cronometri 24 h / 72 h / relazione finale.
- Rapporto in testo e HTML.
- CLI con `--help`, build con `build.ps1` e `build.sh`, test con harness nostro, CI su GitHub Actions.
