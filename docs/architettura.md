# Architettura

```
Main (CLI, codici d'uscita)
 |-- Catalogo   <- catalogo/controlli.dat (nel jar, sola lettura)
 |-- Registro   <-> asset.dat, rischi.dat, incidenti.dat (cartella --dir)
 |-- Cronometri (pura: incidente + istante -> scadenze)
 |-- Rapporto   (Registro + Catalogo + istante -> sezioni -> testo | HTML)
 `-- Dati       (righe con '|', scrittura atomica)
```

Scelte:
- **Solo JDK**: nessuna dipendenza, nessun Gradle/Maven; `javac` e `jar` da script.
- **Orologio iniettato** (`java.time.Clock`) in `Main.esegui`: i test fissano l'ora e verificano 24 h, 72 h,
  un mese e il codice d'uscita 3 senza attese.
- **Catalogo come dato, non come codice**: si aggiorna il file senza toccare il programma; `catalogo
  verifica` e i test impediscono fonti o corrispondenze inesistenti.
- **Formato a righe** invece di JSON/XML: nessun parser esterno, diff leggibili in git.
- **Rapporto da un solo modello** reso in due formati, per non far divergere testo e HTML.
- Il nucleo è un unico programma; i moduli `bastione-*` del README nasceranno quando servirà separarli.
