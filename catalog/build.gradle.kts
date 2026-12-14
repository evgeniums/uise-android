/*
 * Copyright 2026 Evgeny Sidorov (decfile.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

plugins {
    id("uise.android.application")
    id("uise.compose")
}

android {
    namespace = "com.decfile.uise.catalog"

    defaultConfig {
        applicationId = "com.decfile.uise.catalog"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    // The image viewer screen makes its large PNG and animated GIF in code, as the tests do.
    sourceSets.getByName("main").kotlin.directories += "../sample-images/kotlin"
}

dependencies {
    implementation(project(":uise"))
    implementation(project(":uise-qr"))
    implementation(project(":uise-markdown"))
    implementation(project(":uise-image"))
    implementation(project(":uise-emoji"))
    implementation(project(":uise-attach"))
    implementation(project(":uise-editor"))
    implementation(project(":uise-voice"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    // The cropper screen writes a sample picture with an EXIF orientation.
    implementation(libs.androidx.exifinterface)
}
