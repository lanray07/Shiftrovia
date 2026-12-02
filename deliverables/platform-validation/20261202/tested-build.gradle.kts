import java.security.KeyStore
import java.security.MessageDigest
import java.security.KeyFactory
import java.security.interfaces.RSAPublicKey
import java.security.spec.X509EncodedKeySpec
import java.security.cert.X509Certificate
import java.util.Base64
import java.net.URI
import javax.inject.Inject
import org.gradle.api.configuration.BuildFeatures

plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
val ownerSigning = providers.gradleProperty("signRelease").orNull == "true"
val amazonManagedUpload = providers.gradleProperty("amazonManagedUpload").orNull == "true"
require(!(ownerSigning&&amazonManagedUpload)){"Choose either owner signing or an unsigned Amazon-managed upload"}
val productionBilling = providers.gradleProperty("productionBilling").orNull == "true"
// Opt-in validation builds only; keep the uploaded production target unchanged.
val api36Candidate=providers.gradleProperty("api36Candidate").orNull
require(api36Candidate in listOf(null,"true","false")){"api36Candidate must be true or false"}
require(!(productionBilling && api36Candidate=="true")){"API 36 production billing awaits Android 16 runtime validation"}
val validationSdk=if(api36Candidate=="true")36 else 35
// Approved feature mapping is implemented; core and isolated Fire access-policy checks pass.
val commercialFeatureGatesImplemented=true
abstract class ReleaseBuildFeatures { @get:Inject abstract val features:BuildFeatures }
fun requiredEnvironment(name:String)=providers.environmentVariable(name).orNull?.takeIf{it.isNotBlank()}
    ?:error("Missing owner environment variable: $name")
fun fingerprint(bytes:ByteArray)=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){(it.toInt() and 255).toString(16).padStart(2,'0')}
fun publicFingerprint(file:File):String{
    require(file.isFile&&file.length()<=16384){"Missing or oversized production public asset"}
    val pem=file.readText()
    require(!pem.contains("PRIVATE KEY")){"Private keys cannot be packaged in the app"}
    val data=Base64.getDecoder().decode(pem.replace("-----BEGIN PUBLIC KEY-----","").replace("-----END PUBLIC KEY-----","").replace(Regex("\\s"),""))
    val key=KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(data)) as RSAPublicKey
    require(key.modulus.bitLength()>=2048){"Production public keys must use RSA 2048 bits or stronger"}
    return fingerprint(key.encoded)
}
val ownerStore=if(ownerSigning)file(requiredEnvironment("SHIFTROVIA_KEYSTORE_FILE"))else null
val ownerAlias=if(ownerSigning)requiredEnvironment("SHIFTROVIA_KEY_ALIAS")else ""
val ownerStorePassword=if(ownerSigning)requiredEnvironment("SHIFTROVIA_STORE_PASSWORD")else ""
val ownerKeyPassword=if(ownerSigning)requiredEnvironment("SHIFTROVIA_KEY_PASSWORD")else ""
if(ownerSigning){
    require(!objects.newInstance(ReleaseBuildFeatures::class.java).features.configurationCache.active.get()){"Owner signing requires configuration cache disabled"}
    require(ownerStore!!.isFile){"Owner keystore does not exist"}
    val expected=requiredEnvironment("SHIFTROVIA_CERT_SHA256").replace(":","").lowercase()
    require(expected.matches(Regex("[0-9a-f]{64}"))){"Expected owner certificate SHA-256 is invalid"}
    val store=KeyStore.getInstance(ownerStore,ownerStorePassword.toCharArray())
    require(store.isKeyEntry(ownerAlias)&&ownerAlias!="androiddebugkey"){"Owner signing alias must be a private release key"}
    val cert=store.getCertificate(ownerAlias) as X509Certificate
    cert.checkValidity()
    require(!cert.subjectX500Principal.name.contains("Android Debug",ignoreCase=true)){"Debug certificates cannot sign owner releases"}
    require((cert.publicKey as? RSAPublicKey)?.modulus?.bitLength()?.let{it>=2048}==true){"Owner signing requires RSA 2048 bits or stronger"}
    require(fingerprint(cert.encoded)==expected){"Owner certificate fingerprint differs from the approved certificate"}
    require(store.getKey(ownerAlias,ownerKeyPassword.toCharArray()) is java.security.PrivateKey){"Owner signing key cannot be opened"}
}
val productionSku=providers.gradleProperty("amazonSku").orElse("").get()
val productionUrl=providers.gradleProperty("receiptVerifierUrl").orElse("").get()
val productionAssets=providers.gradleProperty("productionAssetsDir").orNull?.let{file(it)}
if(productionBilling){
    require(ownerSigning||amazonManagedUpload){"Production billing requires an explicit release-signing route"}
    require(commercialFeatureGatesImplemented){"Paid feature gates are not implemented; production billing activation is blocked"}
    require(productionSku.matches(Regex("[A-Za-z0-9_.-]{1,150}"))&&!productionSku.contains("sandbox",ignoreCase=true)&&!productionSku.contains("pagination.probe")){"An approved commercial entitlement SKU is required"}
    val uri=URI(productionUrl);val host=uri.host?.lowercase().orEmpty()
    require(uri.scheme=="https"&&host.contains('.')&&!host.matches(Regex("[0-9.]+"))&&uri.userInfo==null&&uri.query==null&&uri.fragment==null&&uri.path=="/verify"&&listOf("localhost",".local",".test",".invalid",".example","example.com","example.org","example.net").none{host==it||host.endsWith(it)}){"A public production HTTPS /verify endpoint is required"}
    require(productionAssets?.isDirectory==true&&productionAssets.listFiles()?.map{it.name}?.toSet()==setOf("AppstoreAuthenticationKey.pem","receipt-verifier-public.pem")){"Production assets must contain exactly the two approved public keys"}
    for((name,property) in listOf("AppstoreAuthenticationKey.pem" to "amazonPublicKeySha256","receipt-verifier-public.pem" to "receiptVerifierKeySha256")){
        val expected=providers.gradleProperty(property).orNull?.lowercase()
        require(expected!=null&&expected.matches(Regex("[0-9a-f]{64}"))&&publicFingerprint(File(productionAssets,name))==expected){"Production public-key fingerprint does not match: $property"}
    }
}else require(productionSku.isEmpty()&&productionUrl.isEmpty()&&productionAssets==null){"Billing properties require the explicit productionBilling release path"}
android {
    namespace = "com.shiftrovia.app"
    compileSdk = validationSdk
    defaultConfig {
        applicationId = "com.shiftrovia.app"
        minSdk = 26
        targetSdk = validationSdk
        versionCode = 8
        versionName = "0.4.4"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String","AMAZON_SKU","\"\"")
        buildConfigField("String","RECEIPT_VERIFIER_URL","\"\"")
        buildConfigField("boolean","RECEIPT_SANDBOX","false")
    }
    buildFeatures { compose = true; buildConfig = true }
    testBuildType = if (providers.gradleProperty("billingSandboxTests").orNull == "true") "sandbox" else "debug"
    sourceSets["androidTest"].assets.srcDir("$projectDir/schemas")
    bundle { language { enableSplit = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    if(ownerSigning)signingConfigs.create("ownerRelease"){
        storeFile=ownerStore;storePassword=ownerStorePassword;keyAlias=ownerAlias;keyPassword=ownerKeyPassword
    }
    buildTypes {
        debug { buildConfigField("boolean","RECEIPT_SANDBOX",(providers.gradleProperty("receiptSandbox").orNull?.toBooleanStrictOrNull() ?: false).toString()) }
        release {
            isMinifyEnabled=false;isDebuggable=false;buildConfigField("boolean","RECEIPT_SANDBOX","false")
            if(ownerSigning)signingConfig=signingConfigs.getByName("ownerRelease")
            if(productionBilling){
                buildConfigField("String","AMAZON_SKU","\"$productionSku\"")
                buildConfigField("String","RECEIPT_VERIFIER_URL","\"$productionUrl\"")
            }
        }
        create("sandbox") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".sandbox"
            versionNameSuffix = "-sandbox"
            matchingFallbacks += listOf("debug")
            buildConfigField("String", "AMAZON_SKU", "\"com.shiftrovia.premium.sandbox\"")
            buildConfigField("String", "RECEIPT_VERIFIER_URL", "\"https://localhost:8443/verify\"")
            buildConfigField("boolean", "RECEIPT_SANDBOX", "true")
        }
    }
    if(productionBilling)sourceSets.getByName("release").assets.srcDir(requireNotNull(productionAssets))
    // Generated local test keys never enter main/debug/release assets or system trust.
    providers.gradleProperty("billingSandboxDir").orNull?.let { directory ->
        sourceSets.getByName("sandbox").assets.srcDir("$directory/assets")
        sourceSets.getByName("sandbox").res.srcDir("$directory/res")
    }
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
dependencies {
    implementation(project(":core"))
    implementation("com.amazon.device:amazon-appstore-sdk:3.0.9")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    // AndroidX Test calls forceEnableAppTracing, absent from the transitive tracing 1.0.0.
    debugImplementation("androidx.tracing:tracing:1.2.0")
    add("sandboxImplementation", "androidx.tracing:tracing:1.2.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    add("sandboxImplementation", "androidx.compose.ui:ui-test-manifest")
}
