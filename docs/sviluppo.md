# Sviluppo

- JDK 25. Nessuna dipendenza esterna: non aggiungerne.
- Build e test: `./build.ps1` (Windows) o `./build.sh` (Linux/macOS). Compilazione con `-Xlint:all -Werror`.
- Test: `src/test/java/bastione/Prove.java`, harness nostro. Per aggiungere una prova: `PROVE.put("nome", () -> {...})`
  in `tutte()`, con `verifica`, `uguali`, `lancia`. Il CLI si prova con `cli(dir, istante, argomenti...)`.
- Intestazione di copyright in ogni file sorgente.
- **Aggiornare il catalogo**: modificare `src/main/resources/catalogo/controlli.dat` solo dopo aver letto la
  fonte ufficiale; aggiornare data di lettura e stato `VERIFICATO`/`NON VERIFICATO` della fonte e dei
  controlli; scrivere titoli sintetici nostri (non copiare i testi); lanciare `catalogo verifica`.
- Percorsi con `java.nio.file.Path`, fine riga `\n`, UTF-8 esplicito: stesso comportamento su
  Windows, Linux e macOS.
- Commit firmati, messaggi brevi in italiano; PR con CI verde prima dell'unione.
