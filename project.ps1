param(
    [ValidateSet('build', 'run', 'test', 'benchmark', 'generate')]
    [string]$Task = 'run',
    [Parameter(ValueFromRemainingArguments)]
    [string[]]$TaskArguments
)

$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    $library = Join-Path 'lib' 'algs4.jar'
    if (-not (Test-Path -LiteralPath $library -PathType Leaf)) {
        throw 'Missing lib/algs4.jar. Follow the setup instructions in README.md.'
    }

    $classes = Join-Path 'build' 'classes'
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    $mainSources = @(Get-ChildItem -LiteralPath 'src' -Recurse -Filter '*.java' -File |
        Select-Object -ExpandProperty FullName)
    & javac --release 17 -encoding UTF-8 -Xlint:all -classpath $library -d $classes @mainSources
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    $classPath = $classes + [IO.Path]::PathSeparator + $library
    switch ($Task) {
        'build' { Write-Output "Compiled into $classes" }
        'run' { & java -classpath $classPath mmo.social.ConsoleApp @TaskArguments }
        'benchmark' { & java -classpath $classPath mmo.social.TraversalBenchmark }
        'generate' { & java -classpath $classPath mmo.social.DatasetGenerator @TaskArguments }
        'test' {
            $testClasses = Join-Path 'build' 'test-classes'
            New-Item -ItemType Directory -Path $testClasses -Force | Out-Null
            $testSources = @(Get-ChildItem -LiteralPath 'test' -Recurse -Filter '*.java' -File |
                Select-Object -ExpandProperty FullName)
            & javac --release 17 -encoding UTF-8 -Xlint:all -classpath $classPath -d $testClasses @testSources
            if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

            $testClassPath = $testClasses + [IO.Path]::PathSeparator + $classPath
            & java -classpath $testClassPath mmo.social.SocialNetworkTest
        }
    }
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
