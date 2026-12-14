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
    id("uise.android.library")
    id("uise.compose")
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.decfile.uise.attach"

    // The base of the screenshot tests, shared by the library modules, and the images made for tests.
    sourceSets.getByName("test").kotlin.directories += "../shared-test/kotlin"
    sourceSets.getByName("test").kotlin.directories += "../sample-images/kotlin"
}

dependencies {
    api(project(":uise"))
    // The bounded decoding of previews.
    implementation(project(":uise-image"))
    // FileProvider, for the file the camera writes to.
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
