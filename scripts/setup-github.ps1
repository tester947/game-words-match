# Sets up everything the Release workflow needs, from Windows.
# Creates the signing key if there is none, then stores the settings in GitHub variables and secrets.
# Run: powershell -ExecutionPolicy Bypass -File setup-github.ps1
$ErrorActionPreference = 'Stop'
$repo = 'tester947/game-words-match'
$backup = Join-Path ([Environment]::GetFolderPath('MyDocuments')) 'WordHuntSigning'
# Windows PowerShell can otherwise put invisible characters in front of text it passes to gh.
$OutputEncoding = New-Object System.Text.ASCIIEncoding

function Stop-Setup($message) { Write-Host $message -ForegroundColor Red; exit 1 }

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    Stop-Setup 'Install the GitHub CLI with "winget install GitHub.cli", open a new window and run this again.'
}
gh api user --silent
if ($LASTEXITCODE -ne 0) {
    gh auth login --hostname github.com --web
    if ($LASTEXITCODE -ne 0) { Stop-Setup 'GitHub sign-in did not finish.' }
}
$secrets = @(gh secret list --repo $repo --json name --jq '.[].name')
if ($LASTEXITCODE -ne 0) { Stop-Setup "This GitHub account cannot change the settings of $repo." }

function Set-Secret($name, $value) {
    $value | gh secret set $name --repo $repo
    if ($LASTEXITCODE -ne 0) { Stop-Setup "Could not store $name. Run this again." }
}

# 1. Signing key. An existing key is never replaced, because Google Play needs the same one for every update.
$store = Join-Path $backup 'upload-keystore.jks'
$passwordFile = Join-Path $backup 'github-secrets.txt'
$names = 'ANDROID_KEYSTORE_BASE64', 'KEYSTORE_PASSWORD', 'KEY_ALIAS', 'KEY_PASSWORD'
$missing = @($names | Where-Object { $secrets -notcontains $_ })
if ($missing.Count -eq 0) {
    Write-Host 'The signing secrets are already set, so they were left alone.'
} else {
    if ($secrets -contains 'ANDROID_KEYSTORE_BASE64' -and -not (Test-Path $store)) {
        Stop-Setup "GitHub already has a signing key, but these are missing: $($missing -join ', '). Add them by hand from your own records."
    }
    if (-not (Test-Path $store)) {
        $keytool = @(
            (Get-Command keytool -ErrorAction SilentlyContinue).Source
            "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe"
            "$env:JAVA_HOME\bin\keytool.exe"
        ) | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
        if (-not $keytool) { Stop-Setup 'Install Android Studio or Java first. The signing key is made with its keytool program.' }

        New-Item -ItemType Directory -Force $backup | Out-Null
        $bytes = New-Object byte[] 24
        $random = [Security.Cryptography.RandomNumberGenerator]::Create()
        $random.GetBytes($bytes)
        $env:WORDHUNT_KEY_PASSWORD = [BitConverter]::ToString($bytes).Replace('-', '').ToLower()
        # Saved before the key exists, so a key can never be left without its password.
        Set-Content -Path $passwordFile -Encoding ASCII -Value @(
            'Word Hunt signing secrets. Private: do not share or upload this file.'
            'ANDROID_KEYSTORE_BASE64=(copy everything in ANDROID_KEYSTORE_BASE64.txt)'
            "KEYSTORE_PASSWORD=$env:WORDHUNT_KEY_PASSWORD"
            'KEY_ALIAS=wordhunt'
            "KEY_PASSWORD=$env:WORDHUNT_KEY_PASSWORD"
        )
        & $keytool -genkeypair -keystore $store -storetype PKCS12 -alias wordhunt -keyalg RSA -keysize 4096 -validity 10000 `
            -dname 'CN=Word Hunt' -storepass:env WORDHUNT_KEY_PASSWORD -keypass:env WORDHUNT_KEY_PASSWORD
        $made = $LASTEXITCODE
        Remove-Item Env:WORDHUNT_KEY_PASSWORD
        if ($made -ne 0) { Stop-Setup 'The signing key could not be created.' }
    }
    if (-not (Test-Path $passwordFile)) { Stop-Setup "Found $store but not its github-secrets.txt. Put that file back and run this again." }
    $line = Get-Content $passwordFile | Where-Object { $_ -match '^KEYSTORE_PASSWORD=.' } | Select-Object -First 1
    if (-not $line) { Stop-Setup "There is no KEYSTORE_PASSWORD line in $passwordFile." }
    $password = $line.Substring('KEYSTORE_PASSWORD='.Length).Trim()
    $base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($store))
    Set-Content -Path (Join-Path $backup 'ANDROID_KEYSTORE_BASE64.txt') -Value $base64 -Encoding ASCII
    Set-Secret 'ANDROID_KEYSTORE_BASE64' $base64
    Set-Secret 'KEYSTORE_PASSWORD' $password
    Set-Secret 'KEY_ALIAS' 'wordhunt'
    Set-Secret 'KEY_PASSWORD' $password
    Write-Host "Signing key stored in GitHub. Your own copy is in $backup" -ForegroundColor Green
}

# 2. Values from AdMob and your website. They are public inside any published app, so they are variables.
function Set-Variable-From-Prompt($name, $label, $pattern) {
    while ($true) {
        $value = (Read-Host "$label (Enter to skip)").Trim()
        if (-not $value) { return }
        if ($value -like '*3940256099942544*') { Write-Host 'That is a Google test ID. Use your own from AdMob.'; continue }
        if ($value -notmatch $pattern) { Write-Host 'That does not look right. Copy it again.'; continue }
        gh variable set $name --repo $repo --body $value
        if ($LASTEXITCODE -ne 0) { Stop-Setup "Could not store $name. Run this again." }
        return
    }
}
$unit = '^ca-app-pub-\d{16}/\d{10}$'
Write-Host "`nAdMob IDs, from https://apps.admob.com"
Set-Variable-From-Prompt 'ADMOB_APP_ID' 'App ID, contains ~' '^ca-app-pub-\d{16}~\d{10}$'
Set-Variable-From-Prompt 'ADMOB_BANNER_ID' 'Banner ad unit ID, contains /' $unit
Set-Variable-From-Prompt 'ADMOB_INTERSTITIAL_ID' 'Interstitial ad unit ID, contains /' $unit
Set-Variable-From-Prompt 'ADMOB_REWARDED_ID' 'Rewarded ad unit ID, contains /' $unit
Set-Variable-From-Prompt 'PRIVACY_POLICY_URL' 'Privacy policy link, https://...' '^https://\S+$'

Write-Host "`nVariables now in GitHub:"; gh variable list --repo $repo
Write-Host "`nSecrets now in GitHub (names only):"; gh secret list --repo $repo
if (Test-Path $store) {
    Write-Host "`nBack up the folder $backup somewhere private, such as a password manager." -ForegroundColor Yellow
    Write-Host 'Do not share it or add it to the repository. Every update of the game needs this same key.' -ForegroundColor Yellow
}
