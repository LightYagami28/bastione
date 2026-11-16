# Risoluzione dei problemi

I messaggi sono quelli stampati dal programma (Bastione); cerca il testo nel sorgente con `grep -rn "<testo>" src/main/java`.

## Prima di tutto
- `java -version` deve riportare 25 (provato con Temurin 25.0.5).
- `./build.sh` (Linux, macOS, Git Bash) o `./build.ps1` (Windows PowerShell) dalla radice del repository: compila con `-Xlint:all -Werror`, quindi anche un avviso blocca la build.

### `comando sconosciuto: ... (usa --help)`
Comando o sottocomando scritto male. `java -jar out/bastione.jar --help` elenca tutto.

### `manca --<opzione>  /  manca il valore di --<opzione>`
Un'opzione obbligatoria non c'è (es. `--nome`, `--tipo`, `--responsabile` per `asset aggiungi`).

### `data e ora non valide (serve formato ISO con fuso, es. 2026-10-31T10:00:00Z)`
`--conosciuto` e le date d'invio vogliono data, ora e fuso: `2026-10-31T09:00:00Z`. Le date semplici (`--scadenza`) sono `AAAA-MM-GG`.

### `probabilita e impatto devono essere da 1 a 5  /  criticita: bassa, media o alta`
Valori fuori dall'intervallo ammesso.

### `asset sconosciuto: ...  /  controllo sconosciuto nel catalogo: ...  /  incidente sconosciuto: ...`
L'ID non esiste nel registro o nel catalogo. Elenchi: `asset elenco`, `catalogo mostra <ID>`, `incidente stato`.

### `la relazione finale segue la notifica: registra prima la notifica`
Le fasi vanno in ordine: `pre`, poi `notifica`, poi `finale`. Una fase già registrata non si ripete.

### `<file>: riga N con X campi invece di Y`
Un file dati (`*.dat`) è stato modificato a mano e una riga è rovinata. Correggi la riga N: i campi sono separati da `|`.

### `Errore: ... non trovato nel programma`
Il jar non contiene `catalogo/controlli.dat`: ricostruisci con `./build.sh`.

### `Codice d'uscita 3 da `incidente stato``
Non è un errore del programma: indica una scadenza di notifica superata.
