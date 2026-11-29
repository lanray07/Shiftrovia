param(
    [Parameter(Mandatory=$true)][string]$SecretDirectory,
    [string]$AmazonSecretPath,
    [switch]$CreateIdentity,
    [switch]$UploadSecrets
)
$ErrorActionPreference='Stop'
$taskRoot=Split-Path -Parent $PSScriptRoot
$taskPrivate=Join-Path $SecretDirectory 'verifier-private.dpapi'
$taskPublic=Join-Path $taskRoot 'production/public/receipt-verifier-public.pem'
$taskPointers=@()
try {
    if($CreateIdentity){
        if((Test-Path -LiteralPath $taskPrivate) -or (Test-Path -LiteralPath $taskPublic)){throw 'Identity already exists; restore it instead of rotating it'}
        [IO.Directory]::CreateDirectory($SecretDirectory)|Out-Null
        $taskOwner=[Security.Principal.WindowsIdentity]::GetCurrent().Name
        & icacls $SecretDirectory /inheritance:r /grant:r "${taskOwner}:(OI)(CI)F" 'SYSTEM:(OI)(CI)F' | Out-Null
        if($LASTEXITCODE -ne 0){throw 'Unable to restrict secret directory'}
        [IO.Directory]::CreateDirectory((Split-Path -Parent $taskPublic))|Out-Null
        $taskRsa=[Security.Cryptography.RSA]::Create(2048)
        try {
            $taskPem=$taskRsa.ExportPkcs8PrivateKeyPem()
            [IO.File]::WriteAllText($taskPrivate,(ConvertFrom-SecureString (ConvertTo-SecureString $taskPem -AsPlainText -Force)))
            [IO.File]::WriteAllText($taskPublic,$taskRsa.ExportSubjectPublicKeyInfoPem()+"`n")
        }finally{$taskRsa.Dispose();$taskPem=$null}
    }
    if($UploadSecrets){
        if(!(Test-Path -LiteralPath $taskPrivate) -or !(Test-Path -LiteralPath $AmazonSecretPath)){throw 'Protected verifier key and existing Amazon account secret are required'}
        $taskValues=@{}
        foreach($taskEntry in @(@('ENTITLEMENT_SIGNING_KEY',$taskPrivate),@('AMAZON_SHARED_SECRET',$AmazonSecretPath))){
            $taskSecure=(Get-Content -LiteralPath $taskEntry[1] -Raw).Trim()|ConvertTo-SecureString
            $taskPointer=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($taskSecure);$taskPointers+=$taskPointer
            $taskValues[$taskEntry[0]]=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($taskPointer)
        }
        $taskRsa=[Security.Cryptography.RSA]::Create()
        try {
            $taskRsa.ImportFromPem($taskValues.ENTITLEMENT_SIGNING_KEY)
            $taskDerived=$taskRsa.ExportSubjectPublicKeyInfoPem().Trim()
            if($taskDerived -ne ([IO.File]::ReadAllText($taskPublic)).Trim()){throw 'Protected identity does not match public pin'}
            $taskValues.ENTITLEMENT_PUBLIC_KEY_SHA256=[Convert]::ToHexString([Security.Cryptography.SHA256]::HashData($taskRsa.ExportSubjectPublicKeyInfo())).ToLowerInvariant()
        }finally{$taskRsa.Dispose()}
        # JSON is piped through stdin. No plaintext credential file or command-line secret.
        $taskCli=Join-Path $taskRoot 'backend/receipt-verifier/node_modules/wrangler/bin/wrangler.js'
        $taskConfig=Join-Path $taskRoot 'backend/receipt-verifier/wrangler.jsonc'
        $taskValues|ConvertTo-Json -Compress|& node $taskCli secret bulk --config $taskConfig
        if($LASTEXITCODE -ne 0){throw 'Cloudflare secret upload failed'}
    }
}finally{
    foreach($taskPointer in $taskPointers){[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($taskPointer)}
    $taskValues=$null;$taskSecure=$null
}
