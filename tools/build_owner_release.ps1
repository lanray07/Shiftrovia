param(
    [Parameter(Mandatory=$true)][string]$SigningMetadata,
    [Parameter(Mandatory=$true)][string]$Output,
    [string]$Config
)
$ErrorActionPreference='Stop'
$taskNames=@('SHIFTROVIA_KEYSTORE_FILE','SHIFTROVIA_KEY_ALIAS','SHIFTROVIA_STORE_PASSWORD','SHIFTROVIA_KEY_PASSWORD','SHIFTROVIA_CERT_SHA256')
$taskPrevious=@{}
foreach($taskName in $taskNames){$taskPrevious[$taskName]=[Environment]::GetEnvironmentVariable($taskName,'Process')}
$taskBytes=$null
try {
    # Existing owner metadata only. Never create a key or overwrite credentials.
    $taskMetadata=Get-Content -LiteralPath $SigningMetadata -Raw | ConvertFrom-Json
    if($taskMetadata.protection -ne 'Windows DPAPI CurrentUser' -or !(Test-Path -LiteralPath $taskMetadata.storePath -PathType Leaf)){throw 'Existing owner signing metadata is unavailable'}
    $taskBytes=[Security.Cryptography.ProtectedData]::Unprotect([Convert]::FromBase64String($taskMetadata.passwordCiphertext),$null,[Security.Cryptography.DataProtectionScope]::CurrentUser)
    $env:SHIFTROVIA_KEYSTORE_FILE=$taskMetadata.storePath
    $env:SHIFTROVIA_KEY_ALIAS=$taskMetadata.alias
    $env:SHIFTROVIA_STORE_PASSWORD=[Text.Encoding]::UTF8.GetString($taskBytes)
    $env:SHIFTROVIA_KEY_PASSWORD=$env:SHIFTROVIA_STORE_PASSWORD
    $taskKeytool=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin/keytool.exe'}else{'keytool'}
    $taskPublicPem=(& $taskKeytool -exportcert -rfc -keystore $env:SHIFTROVIA_KEYSTORE_FILE -alias $env:SHIFTROVIA_KEY_ALIAS '-storepass:env' SHIFTROVIA_STORE_PASSWORD 2>$null) -join "`n"
    if($LASTEXITCODE -ne 0){throw 'Unable to read existing owner certificate'}
    $taskCertificate=[Security.Cryptography.X509Certificates.X509Certificate2]::CreateFromPem($taskPublicPem)
    try {$env:SHIFTROVIA_CERT_SHA256=$taskCertificate.GetCertHashString([Security.Cryptography.HashAlgorithmName]::SHA256).ToLowerInvariant()}finally{$taskCertificate.Dispose()}
    $taskArguments=@((Join-Path $PSScriptRoot 'production_release.py'),'build','--output',$Output)
    if($Config){$taskArguments+=@('--config',$Config)}else{$taskArguments+='--sign-only'}
    & python @taskArguments
    if($LASTEXITCODE -ne 0){throw 'Owner release preparation failed; no submission performed'}
}finally{
    if($taskBytes){[Array]::Clear($taskBytes,0,$taskBytes.Length)}
    foreach($taskName in $taskNames){[Environment]::SetEnvironmentVariable($taskName,$taskPrevious[$taskName],'Process')}
    $taskPublicPem=$null;$taskMetadata=$null
}
