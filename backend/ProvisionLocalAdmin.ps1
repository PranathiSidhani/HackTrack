# Run in Windows PowerShell. -VerifyOnly checks the full flow and rolls back all writes.
[CmdletBinding()]
param([switch]$VerifyOnly)

$ErrorActionPreference = "Stop"
$dev = Join-Path $env:LOCALAPPDATA "HackTrackDev"
$database = Import-Clixml -LiteralPath (Join-Path $dev "hacktrack_app.xml")
$signing = Import-Clixml -LiteralPath (Join-Path $dev "jwt.xml")
$names = @("DB_USERNAME","DB_PASSWORD","DB_URL","JWT_SECRET","PROVISION_LOCAL_ADMIN",
    "LOCAL_ADMIN_EMAIL","LOCAL_ADMIN_PASSWORD","LOCAL_ADMIN_VERIFY_ONLY")
$previous = @{}
foreach ($name in $names) { $previous[$name] = [Environment]::GetEnvironmentVariable($name) }

Push-Location -LiteralPath $PSScriptRoot
try {
    if ((git branch --show-current) -ne "member-1-auth-college") {
        throw "Switch to the assigned member-1-auth-college branch before provisioning."
    }
    if ($VerifyOnly) {
        $email = "local-check-$([guid]::NewGuid())@example.invalid"
        $plain = [guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N")
    } else {
        Write-Host "HackTrack | First local administrator (development only)"
        Write-Host "Use a new email. Existing accounts cannot be promoted by this script."
        while ($true) {
            $email = (Read-Host "Administrator email").Trim().ToLowerInvariant()
            if ($email.Length -le 255 -and $email -match '^[^\s@]+@[^\s@]+[.][^\s@]+$') {
                try {
                    if ([System.Net.Mail.MailAddress]::new($email).Address -ceq $email) { break }
                } catch [System.Management.Automation.MethodInvocationException] {
                    # Never print the submitted address.
                }
            }
            Write-Warning "Enter a valid email address with a domain and at most 255 characters."
        }
        while ($true) {
            $password = Read-Host "New password (16+ characters, maximum 72 UTF-8 bytes)" -AsSecureString
            try {
                $plain = [System.Net.NetworkCredential]::new("", $password).Password
                if ([string]::IsNullOrWhiteSpace($plain) -or $plain.Length -lt 16) {
                    Write-Warning "Password must be at least 16 characters and cannot be blank."
                    continue
                }
                if ([Text.Encoding]::UTF8.GetByteCount($plain) -gt 72) {
                    Write-Warning "Password exceeds 72 UTF-8 bytes. Some characters use multiple bytes."
                    continue
                }
                $confirm = Read-Host "Confirm new password" -AsSecureString
                try {
                    if ([string]::Equals($plain, [System.Net.NetworkCredential]::new("", $confirm).Password,
                            [StringComparison]::Ordinal)) { break }
                    Write-Warning "Passwords do not match. Try again."
                } finally { $confirm.Dispose() }
            } finally { $password.Dispose() }
        }
    }

    $env:DB_URL = "jdbc:postgresql://127.0.0.1:5432/hacktrack"
    $env:DB_USERNAME = $database.UserName
    $env:DB_PASSWORD = $database.GetNetworkCredential().Password
    $env:JWT_SECRET = $signing.GetNetworkCredential().Password
    $env:PROVISION_LOCAL_ADMIN = "yes"
    $env:LOCAL_ADMIN_EMAIL = $email
    $env:LOCAL_ADMIN_PASSWORD = $plain
    $env:LOCAL_ADMIN_VERIFY_ONLY = $VerifyOnly.IsPresent.ToString()
    $plain = $null
    Write-Host "Checking provisioning, login and administrator access. Please wait..."
    $report = Join-Path $PSScriptRoot "target\surefire-reports\TEST-com.hacktrack.LocalAdminProvisioner.xml"
    $previousWrite = [IO.File]::GetLastWriteTimeUtc($report)
    & .\mvnw.cmd -ntp "-Dtest=LocalAdminProvisioner" test | Out-Null
    $exitCode = $LASTEXITCODE
    if ([IO.File]::GetLastWriteTimeUtc($report) -le $previousWrite) {
        throw "Maven did not produce a new provisioning report. Check Java, Maven and backend compilation."
    }
    [xml]$result = Get-Content -LiteralPath $report -Raw -Encoding UTF8
    $suite = $result.testsuite
    if ($exitCode -ne 0 -or $suite.tests -ne "1" -or $suite.skipped -ne "0" -or
        $suite.errors -ne "0" -or $suite.failures -ne "0") {
        $reason = [string]$suite.testcase.error.message
        switch -Wildcard ($reason) {
            "Invalid administrator email*" { throw "Invalid email. Enter a new, valid address." }
            "Administrator password*" { throw "Password must be at least 16 characters and at most 72 UTF-8 bytes." }
            "Administrator already exists*" { throw "An administrator already exists. Sign in or use password recovery." }
            "Email already registered*" { throw "Email already registered. Choose a new email for the first administrator." }
            "Login verification failed*" { throw "Login verification failed. Provisioning was rolled back." }
            default { throw "Provisioning not confirmed. Inspect target\surefire-reports\com.hacktrack.LocalAdminProvisioner.txt locally." }
        }
    }
    if ($VerifyOnly) {
        Write-Host "Provisioning, login, admin access and logout passed. Verification writes rolled back."
    } else {
        Write-Host "Local administrator created. Login and admin access verified. Sign in at http://127.0.0.1:5173/login"
    }
} finally {
    $plain = $null
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name, $previous[$name], "Process") }
    Pop-Location
}
