# Domande frequenti

### Bastione sostituisce un consulente o un legale?
No. Lo dice l'avvertenza nel README e in ogni rapporto: organizza e dimostra la conformità, non ne sostituisce il parere. Il catalogo può contenere errori; ogni voce ha lo stato `VERIFICATO` o `NON VERIFICATO` e la data di lettura della fonte.

### Cosa serve per usarlo?
Solo il JDK 25. Nessuna libreria, nessun Gradle o Maven: `./build.sh` (o `./build.ps1`) produce `out/bastione.jar`.

### Dove finiscono i miei dati?
In una cartella di file di testo UTF-8 (`asset.dat`, `rischi.dat`, `incidenti.dat`): `--dir CARTELLA`, oppure la variabile `BASTIONE_DIR`, oppure `.bastione` nella cartella corrente. Sono dati dell'organizzazione: non committarli in repository pubblici.

### Come funzionano le scadenze di un incidente?
Con `incidente apri --conosciuto <data-ora ISO con fuso> --significativo si` partono i cronometri: pre-notifica entro 24 h, notifica entro 72 h dalla conoscenza, relazione finale entro un mese dalla notifica. `incidente stato` esce con codice 3 se una scadenza è superata.

### Invia le notifiche all'autorità?
No: registra le fasi inviate (`incidente invia I-001 pre`) ma l'invio resta a chi usa il programma. L'invio automatico è fuori ambito (SPEC.md).

### Posso modificare il catalogo?
Sì, `src/main/resources/catalogo/controlli.dat`, ma solo dopo aver letto la fonte ufficiale; poi `catalogo verifica`. Regole in `docs/sviluppo.md`.

### Due persone possono scrivere nello stesso registro?
Non insieme: non c'è blocco tra processi e due scritture simultanee possono perdersi (limite noto in SPEC.md).

Non trovi la risposta? Vedi [TROUBLESHOOTING.md](TROUBLESHOOTING.md) per gli errori e le [Discussions](https://github.com/LightYagami28/bastione/discussions) per il resto.
