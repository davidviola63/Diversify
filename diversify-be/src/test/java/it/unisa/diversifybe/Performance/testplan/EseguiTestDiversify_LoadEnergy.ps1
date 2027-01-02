#requires -Version 5.1
# CONFIGURAZIONE: modificare solo versione e intervallo dei casi.
$version = 'AFTER'   # BEFORE oppure AFTER (deve corrispondere al backend avviato)
$startTest = 1
$endTest = 32

$outputRoot = 'C:\Users\Davide\OneDrive\Desktop\Risultati'
if ($version -notin @('BEFORE','AFTER')) { throw 'Versione non valida: usare BEFORE o AFTER.' }
$version = $version.ToUpperInvariant()
$versionSuffix = $version.ToLowerInvariant()
$output = Join-Path $outputRoot $version

$energyBridge = 'C:\Program Files\EnergiBridge\energibridge.exe'
$jmeter = 'C:\Program Files\apache-jmeter-5.6.3\bin\jmeter.bat'
$testPlan = 'C:\Users\Davide\OneDrive\Desktop\testplan\TestPlanDiversify-latest.jmx'
$backup = 'C:\Backup\diversify_baseline.archive'
$database = 'diversifydb'
$backend = 'diversify-backend'
$readyUrl = 'http://127.0.0.1:8080/api/paesi'
$interval = 1000
$pauseSeconds = 10
$ErrorActionPreference = 'Stop'

# Ordine fisso dei 32 casi; stesso ordine e cartelle dello script precedente.
$operations = @{
    CROWDFUNDING = @('GET - CampagnaByIdCampagna','PUT - UpdateCampagna')
    COMMENTO = @('POST - AggiungiCommentoAPost','POST - AggiungiSubcommentoACommento','GET - TrovaCommentiPerPost')
    PAESE = @('GET - findPaesiByBenchmark','GET - findPaesiByCampagna','PUT - updateBenchmarkByPaese')
}
$folders = @{ CROWDFUNDING='CrowdfundingTest'; COMMENTO='CommentoTest'; PAESE='PaeseTest' }

# Esegue un programma nativo, conserva il log e restituisce il suo exit code.
function Run-Logged($exe, [string[]]$arguments, $log) {
    $ErrorActionPreference = 'Continue'
    & $exe @arguments 2>&1 | ForEach-Object { $_.ToString() } |
        Tee-Object -FilePath $log -Append | Out-Host
    return $LASTEXITCODE
}

function Get-Group($doc, $name) {
    $found = @($doc.SelectNodes('/jmeterTestPlan/hashTree/hashTree/ThreadGroup') | Where-Object {
        ($_.GetAttribute('testname').Trim() -replace '\s+', ' ') -eq $name
    })
    if ($found.Count -ne 1) { throw "Thread Group assente o ambiguo: $name" }
    return ,$found[0]
}
function Get-Sampler($group, $name) {
    $found = @($group.SelectNodes('following-sibling::*[1][self::hashTree]/HTTPSamplerProxy') | Where-Object {
        $_.GetAttribute('testname') -eq $name
    })
    if ($found.Count -ne 1) { throw "Sampler assente o ambiguo: $name" }
    return ,$found[0]
}

function Reset-Environment($dir) {
    $lifeLog = Join-Path $dir 'backend_lifecycle.log'
    $restoreLog = Join-Path $dir 'restore.log'
    Write-Host 'Arresto backend e ripristino database...'
    if ((Run-Logged docker.exe @('stop','-t','10',$backend) $lifeLog) -ne 0) { throw 'Arresto backend fallito.' }
    $restoreArgs = @('--uri=mongodb://localhost:27017',"--archive=$backup",'--gzip','--drop',"--nsInclude=$database.*",'--stopOnError')
    if ((Run-Logged mongorestore.exe $restoreArgs $restoreLog) -ne 0) { throw 'Ripristino MongoDB fallito.' }
    $log = Get-Content -LiteralPath $restoreLog -Raw
    if ($log -notmatch '([1-9]\d*) document\(s\) restored successfully\.\s+0 document\(s\) failed to restore') { throw 'Ripristino vuoto o incompleto.' }
    foreach ($collection in @('Utenti','Paesi','Forum','Commenti')) {
        $namespace = [regex]::Escape("$database.$collection")
        if ($log -notmatch ('finished restoring `' + $namespace + '` \([1-9]\d* documents?, 0 failures?\)')) { throw "Collection non ripristinata: $collection" }
    }
    Write-Host 'Avvio backend e attesa HTTP...'
    if ((Run-Logged docker.exe @('start',$backend) $lifeLog) -ne 0) { throw 'Avvio backend fallito.' }
    $clock = [Diagnostics.Stopwatch]::StartNew()
    do {
        $http = & curl.exe --noproxy '*' --silent --output NUL --write-out '%{http_code}' --connect-timeout 2 --max-time 5 $readyUrl
        $code = $LASTEXITCODE
        if ($code -eq 0 -and $http -match '^(2\d\d|401|403)$') {
            Add-Content -LiteralPath $lifeLog -Value "Backend raggiungibile: HTTP $http"
            Start-Sleep -Seconds $pauseSeconds
            return
        }
        Start-Sleep -Seconds 2
    } while ($clock.Elapsed.TotalSeconds -lt 120)
    throw 'Backend non disponibile entro circa 120 secondi.'
}

# Verifiche prima di modificare database e risultati.
if ($startTest -isnot [int] -or $endTest -isnot [int] -or $startTest -lt 1 -or $endTest -gt 32 -or $startTest -gt $endTest) { throw 'Intervallo non valido (1-32).' }
foreach ($path in @($jmeter,$testPlan,$backup)) {
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) { throw "File mancante: $path" }
}
Get-Command docker.exe,mongorestore.exe,curl.exe -CommandType Application | Out-Null
& docker.exe inspect --type container $backend --format '{{.Name}}' | Out-Null
if ($LASTEXITCODE -ne 0) { throw "Container non disponibile: $backend" }

$original = New-Object System.Xml.XmlDocument
$original.PreserveWhitespace = $true
$original.Load($testPlan)
$cases = @(foreach ($scenario in @('CROWDFUNDING','COMMENTO','PAESE')) {
    foreach ($profile in @('LOAD','STRESS','SPIKE','SOAK')) {
        $groupName = "$scenario - $profile TEST"
        $group = Get-Group $original $groupName
        foreach ($sampler in $operations[$scenario]) {
            $null = Get-Sampler $group $sampler
            $folder = $sampler -replace ' - ', '_'
            if ($scenario -eq 'CROWDFUNDING') { $folder = ($sampler -split ' - ')[0] }
            [pscustomobject]@{
                Scenario=$scenario; Profile=$profile; Group=$groupName; Sampler=$sampler
                RelativePath=(Join-Path (Join-Path $folders[$scenario] $profile) $folder)
                Threads=$group.SelectSingleNode('*[@name="ThreadGroup.num_threads"]').InnerText
                RampUp=$group.SelectSingleNode('*[@name="ThreadGroup.ramp_time"]').InnerText
                Duration=$group.SelectSingleNode('*[@name="ThreadGroup.duration"]').InnerText
            }
        }
    }
})
if ($cases.Count -ne 32) { throw 'Attesi 32 casi di test.' }
$selectedCases = @($cases | Select-Object -Skip ($startTest - 1) -First ($endTest - $startTest + 1))
if (@($selectedCases | Where-Object { $_.Profile -eq 'LOAD' }).Count -gt 0) {
    if (-not (Test-Path -LiteralPath $energyBridge -PathType Leaf)) { throw "File mancante: $energyBridge" }
}
New-Item -ItemType Directory -Path $output -Force | Out-Null
$manifest = Join-Path $output 'riepilogo.csv'
$cases | Export-Csv -LiteralPath (Join-Path $output 'piano_esecuzioni.csv') -NoTypeInformation -Encoding UTF8
$tempPlan = Join-Path ([IO.Path]::GetTempPath()) ('Diversify_' + [guid]::NewGuid().ToString('N') + '.jmx')

try {
    for ($i = $startTest - 1; $i -lt $endTest; $i++) {
        $case = $cases[$i]
        Write-Host "`n[$($i+1)/32] $($case.Scenario) | $($case.Profile) | $($case.Sampler)" -ForegroundColor Green
        # Copia JMX: solo un Thread Group e una richiesta attivi, nessun listener.
        $doc = $original.CloneNode($true)
        $group = Get-Group $doc $case.Group
        $sampler = Get-Sampler $group $case.Sampler
        foreach ($node in $doc.SelectNodes('//ThreadGroup | //HTTPSamplerProxy | //ResultCollector')) { $node.SetAttribute('enabled','false') }
        $group.SetAttribute('enabled','true'); $sampler.SetAttribute('enabled','true')
        $doc.Save($tempPlan)

        $dir = Join-Path $output $case.RelativePath
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
        $profileSuffix = $case.Profile.ToLowerInvariant()
        $measureEnergy = $case.Profile -eq 'LOAD'
        $resultName = "${profileSuffix}_results_${versionSuffix}.jtl"
        $energyName = "${profileSuffix}_energy_${versionSuffix}.csv"
        # Sovrascrive solo i risultati del caso selezionato, inclusi i vecchi nomi.
        foreach ($file in @($resultName,$energyName,'energy.csv','results.jtl','jmeter.log','restore.log','console.log','backend.log','backend_lifecycle.log')) {
            $path = Join-Path $dir $file
            if (Test-Path -LiteralPath $path -PathType Leaf) { Remove-Item -LiteralPath $path -Force }
        }
        # Rimuove dal riepilogo solo la precedente esecuzione del caso corrente.
        if (Test-Path -LiteralPath $manifest) {
            $previous = @(Import-Csv -LiteralPath $manifest | Where-Object { [int]$_.Numero -ne ($i+1) })
            if ($previous.Count) { $previous | Export-Csv -LiteralPath $manifest -NoTypeInformation -Encoding UTF8 }
            else { Remove-Item -LiteralPath $manifest -Force }
        }
        $start = Get-Date
        $since = $start.ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ss.fffZ')
        $status = 'FAILED'; $samples = 0; $errors = 0; $authErrors = 0; $exitCode = $null; $detail = ''
        $energy = Join-Path $dir $energyName
        $jtl = Join-Path $dir $resultName
        $jlog = Join-Path $dir 'jmeter.log'
        try {
            Reset-Environment $dir
            $jmeterArgs = @('-n','-t',$tempPlan,'-l',$jtl,'-j',$jlog,
                '-Jjmeter.save.saveservice.output_format=csv',
                '-Jjmeter.save.saveservice.print_field_names=true',
                '-Jjmeter.save.saveservice.successful=true',
                '-Jjmeter.save.saveservice.response_code=true')
            $consoleLog = Join-Path $dir 'console.log'

            if ($measureEnergy) {
                Write-Host 'Avvio EnergiBridge + JMeter (solo LOAD)...'
                $runnerArgs = @('--summary','--interval',"$interval",'-o',$energy,'--','cmd.exe','/c',$jmeter) + $jmeterArgs
                $exitCode = Run-Logged $energyBridge $runnerArgs $consoleLog
                if ($exitCode -ne 0) { throw "EnergiBridge/JMeter fallito (exit $exitCode)." }
                if (-not (Test-Path -LiteralPath $energy -PathType Leaf) -or (Get-Item -LiteralPath $energy).Length -eq 0) {
                    throw "$energyName mancante o vuoto."
                }
                # Un CSV con la sola intestazione non contiene misurazioni.
                if (@(Get-Content -LiteralPath $energy -TotalCount 2).Count -lt 2) { throw "$energyName senza campioni." }
            } else {
                Write-Host "Avvio JMeter ($($case.Profile), senza EnergiBridge)..."
                $exitCode = Run-Logged $jmeter $jmeterArgs $consoleLog
                if ($exitCode -ne 0) { throw "JMeter fallito (exit $exitCode)." }
            }
            if (-not (Test-Path -LiteralPath $jtl -PathType Leaf)) { throw "$resultName mancante." }
            # Conta i campioni in streaming, senza caricare tutto il JTL in RAM.
            Import-Csv -LiteralPath $jtl | ForEach-Object {
                if ($null -eq $_.PSObject.Properties['success']) { throw 'Colonna success mancante nel JTL.' }
                $samples++
                if ($_.success -ne 'true') { $errors++ }
                if ($_.responseCode -in @('401','403')) { $authErrors++ }
            }
            if ($samples -eq 0) { throw 'Nessun campione JMeter registrato.' }
            if ($authErrors -eq $samples) { $status = 'FAILED_AUTH'; throw 'Tutti i campioni HTTP 401/403.' }
            $status = if ($errors -gt 0) { 'HTTP_ERRORS' } else { 'OK' }
        } catch { $detail = $_.Exception.Message; throw }
        finally {
            # Conserva i log anche in caso di crash applicativo.
            try {
                $oldPreference = $ErrorActionPreference
                $ErrorActionPreference = 'Continue'
                & docker.exe logs --timestamps --since $since $backend 2>&1 | ForEach-Object { $_.ToString() } |
                    Set-Content -LiteralPath (Join-Path $dir 'backend.log') -Encoding UTF8
            } finally { $ErrorActionPreference = $oldPreference }
            [pscustomobject]@{
                Numero=($i+1); Scenario=$case.Scenario; Tipo=$case.Profile; Operazione=$case.Sampler
                Threads=$case.Threads; RampUp=$case.RampUp; DurataConfigurata=$case.Duration
                Inizio=$start.ToString('o'); Fine=(Get-Date).ToString('o'); Campioni=$samples; Errori=$errors
                Stato=$status; ExitCode=$exitCode; Dettaglio=$detail; Cartella=$dir
            } | Export-Csv -LiteralPath $manifest -NoTypeInformation -Append -Encoding UTF8
        }
    }
} finally {
    if (Test-Path -LiteralPath $tempPlan) { Remove-Item -LiteralPath $tempPlan -Force }
}
Write-Host "Completati i casi $startTest-$endTest." -ForegroundColor Green
