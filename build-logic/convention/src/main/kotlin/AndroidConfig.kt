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

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion

/** Shared Android settings of every uise module. Keep the numbers in one place. */
internal object UiseAndroid {
    /** android-37.1: the current AndroidX releases require it. Raising compileSdk does not change runtime behaviour. */
    const val COMPILE_SDK = 37
    const val COMPILE_SDK_MINOR = 1
    const val MIN_SDK = 24
    const val TARGET_SDK = 36
}

internal fun configureCommonAndroid(extension: CommonExtension) {
    extension.apply {
        compileSdk = UiseAndroid.COMPILE_SDK
        compileSdkMinor = UiseAndroid.COMPILE_SDK_MINOR
        defaultConfig.minSdk = UiseAndroid.MIN_SDK
        compileOptions.sourceCompatibility = JavaVersion.VERSION_17
        compileOptions.targetCompatibility = JavaVersion.VERSION_17
        testOptions.unitTests.isIncludeAndroidResources = true
    }
}
