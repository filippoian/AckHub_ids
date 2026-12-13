# HackHub

HackHub gestisce un hackathon dalla formazione dei team alla consegna del premio. Espone un’API REST e una CLI interattiva che usano gli stessi servizi Java e lo stesso database. Il progetto include il [modello UML](ProgettoIDS.vpp) e una [collection Postman](postman/HackHub.postman_collection.json) che simula una gara completa in circa un minuto.

[Avvio](#avvio) · [Account demo](#account-demo) · [Postman e Newman](#postman-e-newman) · [CLI](#cli-interattiva) · [API](#api-rest) · [Dati](#dati-e-configurazione) · [UML e test](#modello-uml-e-verifiche) · [Problemi comuni](#problemi-comuni)

## Avvio

Serve un **JDK 17 o 21** con `java` e `javac` nel `PATH`. Per riprodurre le verifiche di questo progetto usa JDK 21. Il [Maven Wrapper](.mvn/wrapper/maven-wrapper.properties) scarica Maven 3.9.12 e le dipendenze al primo utilizzo, per cui occorre accesso a Internet. H2 è incluso nel JAR. Postman, Node.js e Visual Paradigm servono solo per le rispettive verifiche.

Se hai già scaricato il progetto, apri un terminale nella cartella che contiene `pom.xml`. Per clonarlo con Git usa questi comandi.

```sh
git clone https://github.com/filippoian/AckHub_ids.git
cd AckHub_ids
```

### macOS e Linux

```sh
java -version
javac -version
sh mvnw clean verify
java -jar target/Hackhub-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1
```

### Windows PowerShell

```powershell
java -version
javac -version
.\mvnw.cmd clean verify
java -jar target/Hackhub-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1
```

Attendi `BUILD SUCCESS` prima di avviare il JAR. Quando compare `Started HackhubApplication`, apri [l’elenco degli hackathon](http://127.0.0.1:8080/api/hackathons). Con un database nuovo riceverai un array JSON con due eventi. La radice `/` può rispondere 404 perché il progetto espone servizi REST. Lascia il terminale aperto e usa **Ctrl+C** per arrestare il server.

Per sviluppare puoi anche eseguire `sh mvnw spring-boot:run` oppure `.\mvnw.cmd spring-boot:run`. In IntelliJ IDEA apri il `pom.xml` come progetto Maven, seleziona il JDK e avvia [HackhubApplication](src/main/java/it/unicam/hackhub/HackhubApplication.java) con la radice del progetto come directory di lavoro. Per limitare l’ascolto alla macchina locale usa l’argomento `--server.address=127.0.0.1`.

## Account demo

Il [bootstrap di Spring](src/main/java/it/unicam/hackhub/bootstrap/DataSeeder.java) prepara questi profili. Per tutti il tipo di login è `STAFF`. Il ruolo è assegnato per evento.

| Evento | Ruolo | Identificativo | Password |
|---|---|---|---|
| HackHub Demo 1 | Organizzatore | `organizer1` | `organizer1pass` |
| HackHub Demo 1 | Giudice | `judge1` | `judge1pass` |
| HackHub Demo 1 | Mentore | `mentor1` | `mentor1pass` |
| HackHub Demo 2 | Organizzatore | `organizer2` | `organizer2pass` |
| HackHub Demo 2 | Giudice | `judge2` | `judge2pass` |
| HackHub Demo 2 | Mentore | `mentor2` | `mentor2pass` |

Al primo avvio, **Demo 1** accetta iscrizioni per sette giorni. **Demo 2** è già in gara e termina dopo due giorni. Le date salvate restano invariate ai riavvii. Se hai un database precedente con demo scadute, puoi usare l’istanza in memoria descritta sotto.

Per partecipare crea un account `USER` con `register` nella CLI o con `POST /api/auth/register`. Conserva il `recoveryCode` restituito alla registrazione. Ogni recupero riuscito lo sostituisce con un codice nuovo.

## Postman e Newman

Per provare tutte le funzionalità senza aspettare le scadenze delle demo, usa la collection completa. Crea account, squadre ed eventi propri, modifica dati e disattiva un utente di prova. **Usa un database separato** per evitare di aggiungere dati al tuo archivio di lavoro.

### 1. Avvia un server temporaneo

Dopo la build, esegui questa riga in un terminale su macOS, Linux o Windows PowerShell. Le virgolette attorno all’URL JDBC sono necessarie. Il database sparisce quando fermi il processo.

```sh
java -jar target/Hackhub-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --server.port=18080 "--spring.datasource.url=jdbc:h2:mem:hackhub_postman;MODE=PostgreSQL;DB_CLOSE_DELAY=-1" --spring.jpa.hibernate.ddl-auto=create-drop
```

Verifica che [la porta 18080 risponda](http://127.0.0.1:18080/api/hackathons). Esegui client e server nello stesso fuso orario.

### 2. Scegli come eseguire la collection

**Postman Desktop**

1. Importa [HackHub - Full Flow](postman/HackHub.postman_collection.json) e [HackHub - Local](postman/HackHub.postman_environment.json).
2. Seleziona l’ambiente importato e imposta il valore locale di `baseUrl` a `http://127.0.0.1:18080`, senza barra finale. Il valore nel file punta alla porta 8080.
3. Apri il Collection Runner, seleziona tutte le 15 cartelle in ordine, una sola iterazione e ritardo di 0 ms. Avvia il run e lascialo terminare.
4. Controlla le asserzioni. Alcune richieste verificano intenzionalmente risposte di errore, come un secondo tentativo di prenotare la stessa call.

**Newman da terminale**

Con Node.js e npm disponibili, apri un secondo terminale nella radice del progetto. Su Windows PowerShell puoi usare `npx.cmd` al posto di `npx`.

```sh
npx --yes newman@6.2.1 run postman/HackHub.postman_collection.json -e postman/HackHub.postman_environment.json --env-var baseUrl=http://127.0.0.1:18080 --bail --timeout-script 65000
```

Il risultato atteso è **142 richieste, 315 asserzioni, 0 fallimenti**. Due script attendono l’inizio e la fine della gara. Il runner salva token e ID man mano che riceve le risposte. Se interrompi la prova, riparti dalla prima cartella. Evita pause manuali e run concorrenti sulla stessa istanza.

## CLI interattiva

Per usare anche il menu da terminale, avvia il JAR con l’opzione CLI. Se stai usando il server persistente sulla stessa porta, prima fermalo con Ctrl+C.

```sh
java -jar target/Hackhub-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --hackhub.cli.enabled=true
```

Prova questa sequenza al prompt, una riga per volta.

```text
help
list-hackathons
login
STAFF
organizer1
organizer1pass
help
logout
exit
```

`help` mostra i comandi disponibili per il profilo attivo. Durante una richiesta di input, `\` annulla l’operazione. `exit` chiude il menu e lascia attive le API. Ctrl+C arresta il processo. La CLI richiede una console interattiva e copre un sottoinsieme delle funzioni REST.

## API REST

La base locale è `http://127.0.0.1:8080/api`. Per una prima prova di autenticazione su macOS o Linux puoi usare curl.

```sh
curl -i http://127.0.0.1:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"type":"STAFF","identifier":"organizer1","password":"organizer1pass"}'
```

Copia il valore di `token` nella richiesta successiva.

```sh
curl http://127.0.0.1:8080/api/staff/me/hackathons -H 'X-Session-Token: TOKEN_RICEVUTO'
```

Su Windows PowerShell puoi passare il token direttamente tra le due chiamate.

```powershell
$base = 'http://127.0.0.1:8080/api'
$body = @{ type = 'STAFF'; identifier = 'organizer1'; password = 'organizer1pass' } | ConvertTo-Json
$login = Invoke-RestMethod -Method Post -Uri "$base/auth/login" -ContentType 'application/json' -Body $body
Invoke-RestMethod -Uri "$base/staff/me/hackathons" -Headers @{ 'X-Session-Token' = $login.token }
```

| Accesso | Percorsi relativi a `/api` | Operazioni |
|---|---|---|
| Pubblico | `/hackathons`, `/hackathons/{id}` | Elenco e dettaglio |
| Autenticazione | `/auth/register`, `/auth/login`, `/auth/recover`, `/auth/logout` | Registrazione, sessione e recupero |
| Utente | `/me/profile`, `/me/team`, `/me/invitations` | Profilo, squadra e inviti |
| Partecipante | `/me/registration`, `/me/submission`, `/me/support/requests`, `/me/calls/proposals` | Iscrizione, consegna, richieste e prenotazioni |
| Staff | `/staff/me/hackathons`, `/staff/members`, `/staff/hackathons/{id}/submissions` | Assegnazioni, anagrafica e consegne |
| Organizzatore | `/staff/organizer/…` | Eventi, mentori, fasi, segnalazioni, proclamazione e premio |
| Mentore | `/staff/mentor/…` | Supporto, proposte di call e segnalazioni |
| Giudice | `/staff/judge/…`, `/staff/hackathons/{id}/submissions/{submissionId}/evaluation` | Ammonizioni, espulsioni e valutazioni |

La [collection](postman/HackHub.postman_collection.json) contiene esempi per tutte le 68 combinazioni di metodo e percorso. I corpi sono generalmente JSON. Recupero credenziali, aggiornamento e disattivazione profilo, rinnovo del codice e modifica di una segnalazione usano `application/x-www-form-urlencoded`. Le date REST sono orari locali ISO, ad esempio `2027-05-10T09:30:00`.

### Regole della gara

| Fase | Cosa avviene |
|---|---|
| `REGISTRATION` | Il team si iscrive entro la scadenza e nel limite di capienza. Un utente appartiene a un solo team e ogni team può avere una sola iscrizione. |
| `RUNNING` | L’organizzatore avvia la gara a partire da `startDate`. La composizione dei team viene bloccata. La prima consegna usa POST, le modifiche PUT. La scadenza coincide con `endDate`. |
| `REVIEW` | Dopo `endDate` l’organizzatore apre la valutazione. Il giudice assegna un voto da 0 a 30. Le penalità riducono il voto fino a un minimo di zero. |
| `CLOSED` | Dopo le valutazioni richieste, l’organizzatore proclama un team idoneo e gestisce il premio. Il vincitore resta registrato se il pagamento va ritentato. Un premio pari a zero non richiede trasferimenti. |

Le fasi richiedono un’azione dell’organizzatore. L’orologio stabilisce quando il cambio è consentito. Calendario e pagamenti usano [servizi simulati](src/main/java/it/unicam/hackhub/external) e non creano riunioni o trasferimenti reali.

## Dati e configurazione

- La [configurazione di runtime](src/main/resources/application.properties) usa H2 su file in `./data/hackhub.mv.db`, relativo alla directory da cui avvii il processo. Hibernate aggiorna lo schema. `clean` pulisce `target/` e conserva `data/`.
- Per fare un backup, ferma il server e copia `data/`. Per ripartire da zero senza perdere lo storico, rinomina la cartella a server fermo. In alternativa usa H2 in memoria come nella prova Postman.
- Le sessioni risiedono in memoria e scadono al riavvio. Dopo un cambio di profilo o un recupero credenziali effettua nuovamente il login.
- Le nuove password e i codici di recupero usano PBKDF2-HMAC-SHA256 con sale casuale e 600.000 iterazioni. Gli hash SHA-256 precedenti restano leggibili e vengono sostituiti quando si cambia la password o si rigenera il codice. [Riferimento OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
- Gli account demo hanno credenziali pubbliche. Usa l’applicazione in locale con dati di prova. Non pubblicare token, codici di recupero o database.

## Modello UML e verifiche

Apri [ProgettoIDS.vpp](ProgettoIDS.vpp) con Visual Paradigm. Il progetto comprende **4 diagrammi dei casi d’uso, 8 schede descrittive, 4 diagrammi delle classi di analisi, 1 diagramma delle classi di progetto e 44 diagrammi di sequenza**. Le viste di analisi descrivono il dominio. Per confrontare il codice apri *Diagramma delle Classi di Progetto* e cerca il nome del tipo. Per esportarlo è preferibile SVG, date le dimensioni.

| Cartella sotto [it.unicam.hackhub](src/main/java/it/unicam/hackhub) | Responsabilità |
|---|---|
| `model/` | Entità, enumerazioni e stati della gara con il pattern State |
| `controller/` | Regole applicative e coordinamento delle operazioni |
| `web/`, `cli/` | Endpoint, DTO, sessioni HTTP e comandi CLI con il pattern Command |
| `repository/` | Contratti di persistenza, implementazioni in memoria, Spring Data JPA e adattatori |
| `bootstrap/`, `security/`, `external/` | Dati iniziali, credenziali, calendario e pagamenti |

Esegui i test dalla radice del progetto.

| Verifica | macOS e Linux | Windows PowerShell |
|---|---|---|
| Solo test Java | `sh mvnw test` | `.\mvnw.cmd test` |
| Build pulita, test e JAR | `sh mvnw clean verify` | `.\mvnw.cmd clean verify` |

I [test Java](src/test/java/it/unicam/hackhub) usano H2 in memoria. I test HTTP avviano porte locali temporanee. I rapporti sono in `target/surefire-reports/`.

## Problemi comuni

| Sintomo | Intervento |
|---|---|
| `java` o `javac` assente o versione errata | Seleziona un JDK completo, verifica `JAVA_HOME` e `PATH`, riapri il terminale e controlla la JVM con `sh mvnw -v` o `.\mvnw.cmd -v`. |
| Primo download Maven fallito | Controlla rete, proxy e accesso a Maven Central. Accertati di avere anche la cartella nascosta `.mvn/`. |
| Porta occupata o file H2 già in uso | Ferma l’altra istanza o cambia porta con `--server.port=18080` e scegli un database distinto. Aggiorna anche `baseUrl`. |
| `CLI disabled: no console` | Avvia il JAR da un terminale interattivo con `--hackhub.cli.enabled=true`. |
| HTTP 400, 401, 403 o 409 | Controlla il campo `error`, il formato del corpo, l’header `X-Session-Token`, il profilo, le assegnazioni all’evento e la fase corrente. |
| Il runner si ferma sul cambio fase | Attendi la scadenza, verifica il fuso orario e il timeout degli script. Se l’evento è scaduto, rilancia tutte le cartelle con ritardo zero. |
