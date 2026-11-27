plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
android {
    namespace = "com.shiftrovia.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.shiftrovia.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        fun literal(value:String)="\""+value.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n")+"\""
        val approvedSku=providers.gradleProperty("amazonSku").orElse("").get()
        val verifierUrl=providers.gradleProperty("receiptVerifierUrl").orElse("").get()
        buildConfigField("String","AMAZON_SKU",literal(approvedSku))
        buildConfigField("String","RECEIPT_VERIFIER_URL",literal(verifierUrl))
        buildConfigField("boolean","RECEIPT_SANDBOX","false")
    }
    buildFeatures { compose = true; buildConfig = true }
    sourceSets["androidTest"].assets.srcDir("$projectDir/schemas")
    bundle { language { enableSplit = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildTypes {
        debug { buildConfigField("boolean","RECEIPT_SANDBOX",(providers.gradleProperty("receiptSandbox").orNull?.toBooleanStrictOrNull() ?: false).toString()) }
        release { isMinifyEnabled = false;buildConfigField("boolean","RECEIPT_SANDBOX","false") }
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
}
