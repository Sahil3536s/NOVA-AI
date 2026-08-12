@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script, version 3.3.2
@REM
@REM Usage: .\mvnw.cmd [maven-goals]
@REM Example: .\mvnw.cmd spring-boot:run
@REM
@REM This script downloads Maven automatically if it is not installed.
@REM You do NOT need Maven installed on your system to use this script.
@REM ----------------------------------------------------------------------------
@IF "%__MVNW_ARG0_NAME__%"=="" (SET __MVNW_ARG0_NAME__=%~nx0)
@SET __MVNW_CMD__=
@SET __MVNW_ERROR__=
@SET __MVNW_PSMODULEP_SAVE=%PSModulePath%
@SET PSModulePath=
@FOR /F "usebackq tokens=1* delims==" %%A IN (`powershell -noprofile "& {$scriptDir=if($env:MAVEN_BASEDIR){$env:MAVEN_BASEDIR}else{Split-Path $MyInvocation.MyCommand.Definition -Parent};$properties=@{};Get-Content (Join-Path $scriptDir '.mvn/wrapper/maven-wrapper.properties')|Where-Object{$_-match'^[^#].*='}|ForEach-Object{$kv=$_-split'=',2;$properties[$kv[0].Trim()]=$kv[1].Trim()};$distributionUrl=$properties['distributionUrl'];if(!$distributionUrl){Write-Error 'No distributionUrl in maven-wrapper.properties';exit 1};$repoUrl=$env:MVNW_REPOURL;if(!$repoUrl){$repoUrl=(($distributionUrl-split'/')[0..4])-join'/'};$wrapperUrl=$properties['wrapperUrl'];if(!$wrapperUrl){$wrapperUrl=$repoUrl+'/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar'};$mavenHome=$env:M2_HOME;if(!$mavenHome){$mavenHome=Join-Path $env:USERPROFILE '.m2/wrapper/dists/'+(Split-Path $distributionUrl -Leaf).Replace('-bin.zip','')};$mvnCmd=Join-Path $mavenHome 'bin/mvn.cmd';if(!(Test-Path $mvnCmd)){Write-Host 'Downloading Maven...';$zipFile=Join-Path $env:TEMP (Split-Path $distributionUrl -Leaf);if(!(Test-Path $zipFile)){Invoke-WebRequest -Uri $distributionUrl -OutFile $zipFile -UseBasicParsing};$parentDir=Split-Path $mavenHome -Parent;if(!(Test-Path $parentDir)){New-Item -ItemType Directory -Force -Path $parentDir|Out-Null};Add-Type -AssemblyName System.IO.Compression.FileSystem;$zip=[System.IO.Compression.ZipFile]::OpenRead($zipFile);$zip.Entries|Where-Object{$_.FullName-match'^[^/]+/'}|ForEach-Object{$dest=Join-Path $parentDir ($_.FullName-replace'^[^/]+/',((Split-Path $distributionUrl -Leaf).Replace('-bin.zip',''))+'/');if($_.FullName.EndsWith('/')){New-Item -ItemType Directory -Force -Path $dest|Out-Null}else{New-Item -ItemType Directory -Force -Path (Split-Path $dest -Parent)|Out-Null;$stream=$zip.GetEntry($_.FullName).Open();$fileStream=[System.IO.File]::Create($dest);$stream.CopyTo($fileStream);$fileStream.Close();$stream.Close()}};$zip.Dispose()};'MVN_CMD='+$mvnCmd}"`) DO (
  IF "%%A"=="MVN_CMD" SET __MVNW_CMD__=%%B
)
@SET PSModulePath=%__MVNW_PSMODULEP_SAVE%
@SET __MVNW_PSMODULEP_SAVE=
@IF NOT "%__MVNW_CMD__%"=="" (
  @"%__MVNW_CMD__%" %*
  GOTO :EOF
)
@ECHO ERROR: Maven wrapper could not find or download Maven. 1>&2
@ECHO Please install Maven manually from https://maven.apache.org/download.cgi 1>&2
EXIT /B 1
