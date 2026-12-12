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

import com.diffplug.gradle.spotless.SpotlessExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * `uise.spotless` (root project only): every Kotlin and Gradle script must start with the licence header
 * from `config/license-header.txt`. `./gradlew spotlessCheck` verifies, `./gradlew spotlessApply` fixes.
 */
class UiseSpotlessPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.diffplug.spotless")
            val header = rootProject.file("config/license-header.txt")
            extensions.configure<SpotlessExtension> {
                kotlin {
                    target("**/*.kt")
                    targetExclude("**/build/**")
                    licenseHeaderFile(header)
                    trimTrailingWhitespace()
                    endWithNewline()
                }
                kotlinGradle {
                    target("**/*.gradle.kts")
                    targetExclude("**/build/**")
                    // Scripts must start with one of these tokens right after the header.
                    licenseHeaderFile(
                        header,
                        "(import |plugins|pluginManagement|dependencyResolutionManagement|rootProject)",
                    )
                    trimTrailingWhitespace()
                    endWithNewline()
                }
            }
        }
    }
}
