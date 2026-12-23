# Bastione
![License](https://img.shields.io/github/license/LightYagami28/bastione) ![Stars](https://img.shields.io/github/stars/LightYagami28/bastione) ![Versione](https://img.shields.io/badge/versione-0.1.0-blue)

Sistema proprietario di **controllo della conformità** di Light: NIS2 (D.Lgs.
138/2024, misure ACN), Cyber Resilience Act europeo e metodi NIST (SSDF, CSF).
Codice tutto nostro, per Windows, Linux e macOS, nessuna libreria di terzi.

> **Avvertenza.** Bastione aiuta a organizzare e dimostrare la conformità. **Non
> sostituisce il parere di un consulente o di un legale**, né la lettura delle fonti
> ufficiali. Il catalogo può contenere errori, omissioni o testi superati: ogni voce
> dichiara se è stata verificata su una fonte ufficiale e quando.

## Stato (versione 0.1.0, primo nucleo)

Funzionante e testato:

- **Catalogo dei controlli** in file dati nostri (`src/main/resources/catalogo/controlli.dat`):
  40 misure di base ACN (Determinazione 164179 del 14/04/2025, Allegato 2, soggetti
  essenziali), NIS2 art. 20/21/23, D.Lgs. 138/2024 art. 25, CRA art. 14, NIST SSDF e CSF 2.0,
  con corrispondenze tra norme, URL ufficiale, data di lettura (2026-10-31) e stato
  `VERIFICATO` / `NON VERIFICATO` per ogni voce.
- **Registro** di asset, rischi (probabilità × impatto, scadenza di riesame, controlli collegati)
  e incidenti, con i **cronometri di notifica**: pre-notifica 24 h, notifica 72 h (da quando si
  ha conoscenza dell'incidente significativo), relazione finale entro un mese dalla notifica.
- **Rapporto** in testo o HTML (con avvertenza, rischi, incidenti, misure ACN, fonti).

Non ancora fatto (vedi `SPEC.md`, roadmap): prove automatiche da Trama/Vaglio/Cantiere/Sentinella,
politiche, continuità, formazione, valutazione dell'ambito, cruscotto web, misure per i soggetti
importanti (Allegato 1) e testo ACN modificato dalla Determinazione 379907/2025.

## Requisiti

JDK 25 (sviluppato con Temurin 25.0.5 LTS). Nessun'altra dipendenza.

## Build e test

```
./build.ps1        # Windows (PowerShell)
./build.sh         # Linux e macOS
./build.ps1 build  # solo compilazione
```

Produce `out/bastione.jar` e lancia i test (harness nostro, `src/test/java/bastione/Prove.java`).

## Uso

```
java -jar out/bastione.jar --help
java -jar out/bastione.jar catalogo verifica
java -jar out/bastione.jar catalogo mostra ACN-PR.DS-11
java -jar out/bastione.jar asset aggiungi --nome "Server posta" --tipo server --responsabile Light --criticita alta
java -jar out/bastione.jar rischio aggiungi --asset A-001 --descrizione "Disco guasto" --probabilita 3 --impatto 4 --controlli ACN-PR.DS-11
java -jar out/bastione.jar incidente apri --titolo "Accesso anomalo" --conosciuto 2026-10-31T09:00:00Z --significativo si
java -jar out/bastione.jar incidente stato        # codice d'uscita 3 se una scadenza è superata
java -jar out/bastione.jar incidente invia I-001 pre
java -jar out/bastione.jar rapporto --formato html --out rapporto.html
```

## Configurazione

- `--dir CARTELLA` oppure la variabile d'ambiente `BASTIONE_DIR`: cartella del registro
  (default `.bastione`). Contiene `asset.dat`, `rischi.dat`, `incidenti.dat` (testo UTF-8).

I dati del registro sono dati dell'organizzazione: non vanno committati in repository pubblici.

## Documentazione

`SPEC.md` (architettura, formati, CLI, sicurezza, limiti, roadmap), `docs/architettura.md`,
`docs/sviluppo.md`, `SECURITY.md`, `CHANGELOG.md`.

## Moduli previsti

`bastione-catalogo`, `bastione-prove`, `bastione-asset`, `bastione-rischi`,
`bastione-incidenti`, `bastione-politiche`, `bastione-continuita`,
`bastione-rapporti`, `bastione-web`. Nel nucleo 0.1.0 catalogo, asset, rischi, incidenti e
rapporti sono un unico programma.

## Altri documenti
[ROADMAP.md](ROADMAP.md), [FAQ.md](FAQ.md), [ARCHITECTURE.md](ARCHITECTURE.md), [TROUBLESHOOTING.md](TROUBLESHOOTING.md), [GLOSSARY.md](GLOSSARY.md), [docs/adr/](docs/adr/README.md), [SUPPORT.md](SUPPORT.md), [AUTHORS.md](AUTHORS.md), [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Con `make` (vedi `Makefile`) si richiamano gli stessi script di build e test.

## Contribuire

Vedi [CONTRIBUTING.md](CONTRIBUTING.md) e il [codice di comportamento](CODE_OF_CONDUCT.md): branch dedicato, commit firmati GPG, build e test verdi prima della pull request.

## Sicurezza

Per una vulnerabilità non aprire una issue pubblica: segui [SECURITY.md](SECURITY.md).

## Licenza

Proprietaria, tutti i diritti riservati a Light (Alessandro Maule). Vedi `LICENSE`.

L'indice completo della documentazione è in [docs/README.md](docs/README.md).
