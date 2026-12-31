Test JMeter – Diversify
Il test plan TestPlanDiversify-latest.jmx permette di valutare le prestazioni degli endpoint del backend Diversify. Lo script PowerShell EseguiTestDiversify_LoadEnergy.ps1 automatizza l'esecuzione di 32 test e la raccolta dei risultati. Il consumo energetico viene misurato con EnergiBridge soltanto durante i Load Test.
1. Prerequisiti
- Java e Apache JMeter (5.6.3 nella configurazione di riferimento).
- Windows PowerShell 5.1 o successivo.
- Docker, con il container del backend già creato e MongoDB raggiungibile.
- MongoDB Database Tools (mongodump.exe e mongorestore.exe) e curl.exe nel PATH.
- EnergiBridge, necessario per eseguire i Load Test.
- Il file .jmx e un backup del database di test.
Avviare il backend nella versione da analizzare e verificare che sia raggiungibile su localhost.
2. Configurazione del test plan
Aprire JMeter tramite jmeter.bat e caricare il file TestPlanDiversify-latest.jmx da File > Open.

Per modificare il carico, selezionare il Thread Group desiderato:
Parametro	Significato
Number of Threads (users)	Numero di utenti virtuali.
Ramp-up period (seconds)	Tempo impiegato per avviare tutti gli utenti virtuali.
Loop Count	Numero di ripetizioni delle richieste per utente.
Duration (seconds)	Durata massima del Thread Group, se abilitata.
Un Timer consente di introdurre una pausa tra le richieste, simulando il tempo di interazione dell'utente.

I quattro profili disponibili sono:
- Load: carico rappresentativo dell'utilizzo normale.
- Stress: carico elevato per valutare il comportamento sotto pressione.
- Spike: aumento rapido del carico.
- Soak: carico prolungato per valutare la stabilità nel tempo.
Negli elementi HTTP Request verificare host, porta, endpoint, metodo HTTP, parametri e body. Adattare gli ID delle risorse ai dati del database di test.

Nell'HTTP Header Manager verificare gli header necessari, come Content-Type: application/json e, per gli endpoint protetti, Authorization: Bearer <JWT>. Utilizzare credenziali di test e non salvarle nella repository pubblica. Il token deve restare valido anche dopo il riavvio del backend; se necessario, adattare lo script per rinnovarlo dopo ogni ripristino.

Salvare le modifiche al file .jmx.
Non rinominare i Thread Group o gli HTTP Request esistenti: lo script li identifica tramite il nome. Le richieste devono essere figlie dirette del rispettivo Thread Group. Preferire percorsi assoluti per eventuali file CSV utilizzati dal piano, poiché lo script genera un JMX temporaneo.

3. Preparazione del database
Creare un backup iniziale del database di test, se non già disponibile:
New-Item -ItemType Directory -Force C:\Backup
mongodump.exe --uri="mongodb://localhost:27017" --db="diversifydb" --archive="C:\Backup\diversify_baseline.archive" --gzip
Lo script ripristina questo backup prima di ogni caso, in modo da partire dalle stesse condizioni. Il backup deve contenere almeno le collection Utenti, Paesi, Forum e Commenti, non vuote.

Attenzione: il ripristino usa l'opzione --drop, che elimina le collection interessate prima di ripristinarle. Utilizzare esclusivamente un database locale dedicato ai test, mai quello di produzione.
4. Configurazione dello script PowerShell
Aprire lo script e adattare le variabili iniziali alla propria macchina. Esempio:
$version = 'AFTER'  # BEFORE oppure AFTER
$startTest = 1
$endTest = 32

$outputRoot = 'C:\Diversify\Risultati'
$energyBridge = 'C:\Program Files\EnergiBridge\energibridge.exe'
$jmeter = 'C:\Program Files\apache-jmeter-5.6.3\bin\jmeter.bat'
$testPlan = 'C:\Diversify\TestPlanDiversify-latest.jmx'
$backup = 'C:\Backup\diversify_baseline.archive'
$database = 'diversifydb'
$backend = 'diversify-backend'
$readyUrl = 'http://127.0.0.1:8080/api/paesi'
$interval = 1000
$pauseSeconds = 10
- $version: etichetta dei risultati BEFORE/AFTER. Non cambia automaticamente il branch o il backend in esecuzione.
- $startTest e $endTest: intervallo dei casi da eseguire, estremi inclusi.
- $interval: intervallo di campionamento energetico in millisecondi.
- $pauseSeconds: attesa dopo che il backend risulta raggiungibile.
Se MongoDB non è raggiungibile su localhost:27017, modificare anche la URI di connessione nella funzione Reset-Environment.
Selezione dei test
Scenario	LOAD	STRESS	SPIKE	SOAK
Crowdfunding (2 operazioni)	1–2	3–4	5–6	7–8
Commento (3 operazioni)	9–11	12–14	15–17	18–20
Paese (3 operazioni)	21–23	24–26	27–29	30–32
Ad esempio, per eseguire soltanto i Load Test dello scenario Commento:
$startTest = 9
$endTest = 11
5. Esecuzione dei test
Aprire PowerShell nella cartella dello script ed eseguire:
.\EseguiTestDiversify_LoadEnergy.ps1
Se il file mantiene il nome originale dell'allegato:
& '.\EseguiTestDiversify_LoadEnergy(2).ps1'
Per ogni caso lo script:
1. Seleziona un singolo Thread Group e un singolo endpoint, disabilitando gli altri sampler e i listener ResultCollector.
2. Arresta il backend, ripristina il database e riavvia il container.
3. Attende che il backend sia raggiungibile.
4. Esegue JMeter in modalità non grafica, utilizzando EnergiBridge solo per i Load Test.
5. Salva i risultati e i log.
Per confrontare BEFORE e AFTER, ripetere l'esecuzione con le due effettive versioni del backend, mantenendo invariati il test plan, il backup e l'ambiente di esecuzione.
6. Risultati
I risultati sono organizzati per versione, scenario, tipo di test e operazione. Esempio:
Risultati/
└── AFTER/
    ├── piano_esecuzioni.csv
    ├── riepilogo.csv
    └── CommentoTest/
        └── LOAD/
            └── POST_AggiungiCommentoAPost/
                ├── load_results_after.jtl
                ├── load_energy_after.csv
                ├── jmeter.log
                ├── console.log
                ├── backend.log
                ├── backend_lifecycle.log
                └── restore.log
- JTL: risultati delle richieste HTTP, da utilizzare per l'analisi di tempi, throughput ed errori.
- CSV energetico: campioni raccolti da EnergiBridge (solo LOAD).
- riepilogo.csv: esito di ciascun test, numero di richieste ed errori.
- Log: utili per diagnosticare eventuali problemi.
Ripetere un caso sovrascrive i relativi risultati precedenti. Utilizzare una cartella di output diversa se si desidera conservarli.
7. Problemi comuni
Problema	Soluzione
File mancante	Verificare i percorsi definiti nello script.
HTTP 401/403	Controllare il JWT e le autorizzazioni.
Errore nel ripristino	Verificare MongoDB, backup, nome del database e collection.
Thread Group o sampler assente	Verificare i nomi e la struttura del JMX rispetto a quelli attesi dallo script.
Errore EnergiBridge	Controllare installazione, compatibilità e permessi richiesti.
Test interrotto	Consultare i log, verificare lo stato del backend e ripartire dal caso interessato impostando $startTest.
Prima di utilizzare i risultati, accertarsi che i test siano terminati correttamente e che il tasso di errori sia accettabile. Non considerare valide misurazioni ottenute da richieste tutte fallite.