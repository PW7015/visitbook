/*
 * ============================================================
 *  昆电立拜访本 · 模块构建配置
 * ------------------------------------------------------------
 *  【云端打包 APK 步骤（推荐，本机零安装）】
 *  1. 把整个项目文件夹上传到 GitHub 仓库
 *  2. 仓库页面 -> Actions -> 左侧"编译APK" -> Run workflow
 *  3. 等 8-15 分钟, 页面底部 Artifacts 下载 APK
 *
 *  【本地打包（需 Android Studio Meerkat 2024.3+）】
 *  File -> Open -> 选本项目 -> 等 Sync -> Build -> Build APK(s)
 *
 *  【vivo / OriginOS 必做设置】见 App 内"设置备份"页
 * ============================================================
 */
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")          // Room 注解处理器
}

android {
    namespace = "com.kundianli.visitbook"
    compileSdk = 36                        // Android 16

    defaultConfig {
        applicationId = "com.kundianli.visitbook"
        minSdk = 29                        // Android 10
        targetSdk = 36                     // Android 16
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }

    // 云端编译不需要 Lint，关掉省时间省内存
    lint { abortOnError = false; checkReleaseBuilds = false }
}

dependencies {
    // Compose BOM 统一管理版本
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    // 已移除 ui-tooling / ui-tooling-preview：不用预览可省大量依赖下载

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")

    // Room 本地数据库（唯一持久化方案，无网络）
    val room = "2.6.1"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    // Coil：仅加载本地 file:// 图片，不产生网络请求
    implementation("io.coil-kt:coil-compose:2.7.0")
}
