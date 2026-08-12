# run-backend.ps1
# NOVA - Auto-downloads Maven and starts the Spring Boot backend.
# No Maven installation required. Java is all you need.
# Run from the backend/ folder: .\run-backend.ps1

$MavenVersion = "3.9.9"
$MavenUrl     = "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$MavenVersion/apache-maven-$MavenVersion-bin.zip"
$MavenHome    = "$env:USERPROFILE\.nova-maven\apache-maven-$MavenVersion"
$MavenCmd     = "$MavenHome\bin\mvn.cmd"

# Download Maven if not already cached
if (-not (Test-Path $MavenCmd)) {
    Write-Host "Maven not found. Downloading Maven $MavenVersion (one-time setup)..." -ForegroundColor Cyan
    Write-Host "This takes about 30 seconds..." -ForegroundColor Gray

    $ZipPath = "$env:TEMP\apache-maven-$MavenVersion-bin.zip"

    try {
        Invoke-WebRequest -Uri $MavenUrl -OutFile $ZipPath -UseBasicParsing
    } catch {
        Write-Host "ERROR: Failed to download Maven. Check your internet connection." -ForegroundColor Red
        exit 1
    }

    $InstallDir = "$env:USERPROFILE\.nova-maven"
    if (-not (Test-Path $InstallDir)) {
        New-Item -ItemType Directory -Force -Path $InstallDir | Out-Null
    }

    Write-Host "Extracting Maven..." -ForegroundColor Cyan
    Expand-Archive -Path $ZipPath -DestinationPath $InstallDir -Force
    Remove-Item $ZipPath
    Write-Host "Maven $MavenVersion is ready!" -ForegroundColor Green
}

# Start Spring Boot
Write-Host "Starting NOVA backend on http://localhost:8080 ..." -ForegroundColor Cyan
Write-Host "First build downloads dependencies and may take 2-3 minutes." -ForegroundColor Gray

& $MavenCmd spring-boot:run
