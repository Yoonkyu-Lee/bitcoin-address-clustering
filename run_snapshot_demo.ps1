$ErrorActionPreference = "Stop"

$classpath = ".;.\libs\api-1.2.0.jar;.\libs\gson-2.2.jar"
$outdir = ".\bin"

if (!(Test-Path $outdir)) {
    New-Item -ItemType Directory -Path $outdir | Out-Null
}

javac -classpath $classpath -d $outdir .\src\main\*.java .\src\runner\*.java
Copy-Item -LiteralPath ".\data\snapshots\transactions_2013-10-25.txt" -Destination ".\transactions.txt" -Force
java -classpath ".;$outdir;.\libs\api-1.2.0.jar;.\libs\gson-2.2.jar" runner.ClusterAnalysisReport
