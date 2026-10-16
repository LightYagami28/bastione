# Bastione

Sistema proprietario di **controllo della conformità** di Light: NIS2 (D.Lgs.
138/2024, misure ACN), Cyber Resilience Act europeo e metodi NIST (SSDF, CSF).
Codice tutto nostro, per Windows, Linux e macOS. Prodotto indipendente al servizio
di tutti i progetti e delle società di Light.

Stato: progetto. Nessun codice ancora. Il sistema aiuta a organizzare e dimostrare
la conformità; non sostituisce il parere di un consulente o di un legale.

## Cosa fa
- **Catalogo dei controlli**: misure di base ACN (determinazione 164179 del
  14/04/2025 e successive), obblighi CRA, pratiche NIST SSDF e funzioni NIST CSF,
  con le corrispondenze tra loro e aggiornamento quando le norme cambiano.
- **Prove automatiche**: raccoglie le evidenze da Trama (audit, permessi), Vaglio
  (revisioni), Cantiere (test, build riproducibili), Sentinella (vulnerabilità,
  SBOM, segreti) e dai server (backup, aggiornamenti, accessi).
- **Inventario degli asset**: sistemi, servizi, dati, fornitori, con responsabili.
- **Registro dei rischi**: valutazione, trattamento, scadenze, riesame periodico.
- **Incidenti**: apertura, classificazione, cronometri per le notifiche (allerta 24 h,
  notifica 72 h, rapporto finale), modelli, storico.
- **Politiche e procedure**: versionate in Trama, con revisione e approvazione.
- **Continuità operativa**: piani di backup e ripristino, prove periodiche, copia
  fuori sede.
- **Formazione e responsabilità** degli organi di gestione (richiesta dalla NIS2).
- **Cruscotto e rapporti** per verifiche interne e ispezioni ACN.
- **Valutazione dell'ambito**: aiuta a capire se una società di Light rientra tra i
  soggetti essenziali o importanti.

## Collegamenti
Legge da Trama, Vaglio, Cantiere e Sentinella tramite API; scrive nel registro
d'audit; usa la memoria del progetto per decisioni e motivazioni.

## Moduli previsti
`bastione-catalogo`, `bastione-prove`, `bastione-asset`, `bastione-rischi`,
`bastione-incidenti`, `bastione-politiche`, `bastione-continuita`,
`bastione-rapporti`, `bastione-web`.

Licenza: proprietaria, tutti i diritti riservati a Light.
