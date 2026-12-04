# Classpath e Java
$deps = (Get-Content ".\target\benchmark-classpath.txt" -Raw).Trim()
$classpath = "target\test-classes;target\classes;$deps"
$java = Join-Path $env:JAVA_HOME "bin\java.exe"

# Benchmark da eseguire
$benchmark = "^it\.unisa\.diversifybe\.Benchmark\.JMH\.DeleteCampagnaTestJMH\.deleteCampagna$"

# Cartella results, accanto al benchmark Java
$results = Join-Path (Get-Location).Path "src\test\java\it\unisa\diversifybe\Benchmark\JMH\Results\CampagnaCroudfundingService\DeleteCampagna\AFTER"
New-Item -ItemType Directory -Force -Path $results | Out-Null

# Dataset e modalità
$datasets = @("SMALL", "MEDIUM", "LARGE")

$modes = @(
    @{ name = "average-time"; mode = "avgt"; unit = "us" },
    @{ name = "throughput";   mode = "thrpt"; unit = "s"  }
)

foreach ($dataset in $datasets) {
    foreach ($m in $modes) {
	  $state = "POST"
        $file = Join-Path $results "$($state)_$($dataset)_$($m.name).json"

        & $java -cp $classpath org.openjdk.jmh.Main $benchmark `
            -p "datasetSize=$dataset" `
            -bm $m.mode `
            -tu $m.unit `
            -wi 5 -w 3s `
            -i 10 -r 3s `
            -f 3 -t 1 `
            -prof gc `
            -foe true `
            -rf json `
            -rff $file

        if ($LASTEXITCODE -ne 0) {
            throw "Benchmark fallito: $dataset / $($m.mode)"
        }
    }
}
