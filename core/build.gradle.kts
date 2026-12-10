import groovy.json.JsonOutput
import groovy.json.JsonSlurper

plugins {
    id("com.android.library")
    id("kotlinx-serialization")
}

/**
 * Сборка ядра своими руками (D-84).
 *
 * Раньше этим занимался плагин `golang-android`. Он вышел один раз, больше не обновлялся
 * и держится за классы AGP, которых в девятой ветке нет вовсе, — то есть однажды
 * заблокировал бы нас независимо от Compose. Делает он немного: ставит переменные
 * окружения кросс-компиляции и зовёт `go build`. Это и воспроизведено ниже.
 */

/** Как ABI Android называется в Go и в тулчейне NDK. */
data class GoAbi(val arch: String, val triple: String, val arm: String? = null)

val goAbis = mapOf(
    "arm64-v8a" to GoAbi("arm64", "aarch64-linux-android"),
    "armeabi-v7a" to GoAbi("arm", "armv7a-linux-androideabi", arm = "7"),
    "x86" to GoAbi("386", "i686-linux-android"),
    "x86_64" to GoAbi("amd64", "x86_64-linux-android"),
)

/** Which of them this build compiles — decided in the root script. */
val abis: List<String> by rootProject.extra

/** Главный модуль сборки — `foss`; пакет `cfa/native` приходит в него через `replace`. */
val goModuleDir = file("src/foss/golang")
val golangSource = file("src/main/golang/native")
val goPackage = "cfa/native"
val goTags = listOf("foss", "with_gvisor", "cmfa")

val singTunPatch = file("sing-tun/system-listener.patch")
val singTunDnsPatch = file("sing-tun/stale-fakeip.patch")
val mihomoDnsPatch = file("mihomo/dns-transition.patch")
val mihomo = goModuleDir.resolve("clash")
/** The mihomo commit the DNS transition patch was reviewed against. */
val mihomoPin = "1c21c52d13d294a7b1346c9a6b18261417f550f2"
val mihomoHead = providers.exec {
    commandLine("git", "-C", mihomo.absolutePath, "rev-parse", "HEAD")
}.standardOutput.asText.map { it.trim() }
val mihomoDnsFiles = listOf(
    "component/fakeip/pool.go",
    "component/resolver/enhancer.go",
    "dns/middleware.go",
    "hub/executor/executor.go",
    "listener/sing_tun/dns.go",
    "listener/sing_tun/server.go",
    "tunnel/tunnel.go",
)
val patchedGo = layout.buildDirectory.dir("intermediates/patched-go")
val patchedGoMod = patchedGo.map { it.file("foss.mod") }
val patchedMihomoOverlay = patchedGo.map { it.file("mihomo-overlay.json") }

/** Patches private copies of sing-tun and of the mihomo files in [mihomoDnsFiles] for the Go build. */
val preparePatchedGo by tasks.registering {
    inputs.files(singTunPatch, singTunDnsPatch, mihomoDnsPatch)
    inputs.files(mihomoDnsFiles.map(mihomo::resolve))
    inputs.files(goModuleDir.resolve("go.mod"), goModuleDir.resolve("go.sum"))
    // A new mihomo commit can change what the patch relies on without touching its context lines.
    inputs.property("mihomoHead", mihomoHead)
    outputs.dir(patchedGo)

    doLast {
        val go = file("toolchain/go.sh")
        val moduleJson = providers.exec {
            workingDir(goModuleDir)
            commandLine(go, "mod", "download", "-json", "github.com/metacubex/sing-tun")
        }.standardOutput.asText.get()
        val module = JsonSlurper().parseText(moduleJson) as Map<*, *>
        check(module["Version"] == "v0.4.29") { "Review the system listener patch for the new sing-tun pin" }
        check(mihomoHead.get() == mihomoPin) { "Review mihomo/dns-transition.patch for the new mihomo pin" }

        // Go refuses overlays within the module cache. Patch a private build copy instead.
        val output = patchedGo.get().asFile
        val patched = output.resolve("sing-tun")
        File(module["Dir"] as String).copyRecursively(patched, overwrite = true)
        for (changes in listOf(singTunPatch, singTunDnsPatch)) {
            providers.exec {
                commandLine("patch", "--batch", "--forward", "-s", "-F", "0", "-p1", "-d", patched, "-i", changes)
            }.result.get().assertNormalExitValue()
        }

        val overlaySources = output.resolve("mihomo")
        val replacements = mihomoDnsFiles.associate { path ->
            val original = mihomo.resolve(path)
            val replacement = overlaySources.resolve(path)
            original.copyTo(replacement, overwrite = true)
            original.absolutePath to replacement.absolutePath
        }
        providers.exec {
            commandLine("patch", "--batch", "--forward", "-s", "-F", "0", "-p1", "-d", overlaySources, "-i", mihomoDnsPatch)
        }.result.get().assertNormalExitValue()
        patchedMihomoOverlay.get().asFile.writeText(JsonOutput.toJson(mapOf("Replace" to replacements)))

        val modfile = patchedGoMod.get().asFile
        goModuleDir.resolve("go.mod").copyTo(modfile, overwrite = true)
        goModuleDir.resolve("go.sum").copyTo(output.resolve("foss.sum"), overwrite = true)
        // Go embeds replacement paths in the native library's build info.
        val replacement = patched.relativeTo(goModuleDir).invariantSeparatorsPath
        providers.exec {
            workingDir(goModuleDir)
            commandLine(go, "mod", "edit", "-modfile=${modfile.absolutePath}",
                "-replace=github.com/metacubex/sing-tun=$replacement")
        }.result.get().assertNormalExitValue()
    }
}

/** The pinned, patched Go (D-330): its version and patches are files of this directory. */
val goToolchain = file("toolchain")

// Тег `debug` ядру не ставим никогда. Для него это не «побольше логов», а другое
// поведение: в библиотеке sing он включает проверку утечек, и Buffer.Leak() вместо
// возврата буфера в пул вызывает panic("leaking buffer") — ядро падало через несколько
// секунд работы, на первой же проверке задержки узла (F-48).
val goOutputBase = layout.buildDirectory.dir("outputs/golang")

/** Имя задачи сборки ядра: его же ждут CMake, дымовой тест и docs/ARCHITECTURE.md. */
fun golangTaskName(variant: String, abi: String) =
    "externalGolangBuild" + variant.replaceFirstChar { it.uppercase() } +
        abi.split("-", "_").joinToString("") { part ->
            part.replaceFirstChar { it.uppercase() }
        }

android {
    productFlavors {
        all {
            externalNativeBuild {
                cmake {
                    arguments("-DGO_SOURCE:STRING=${golangSource}")
                    arguments("-DGO_OUTPUT:STRING=${goOutputBase.get().asFile}")
                    arguments("-DFLAVOR_NAME:STRING=$name")
                }
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    // Собранное ядро надо не только дать линковщику, но и положить в apk: `libbridge.so`
    // слинкован с `libclash.so` и без него не загрузится. Раньше это делал плагин;
    // теперь каталог сборки подкладывается в jniLibs варианта руками (D-84).
    //
    // Раскладка совпадает с той, что ждёт jniLibs: <вариант>/<abi>/libclash.so.
    sourceSets {
        // Флейвор у нас один (`meta`), поэтому набор исходников типа сборки и есть набор
        // варианта: `debug` — это `metaDebug`. Объединённых наборов вида «metaDebug»
        // в AGP 9 не существует, а варианты в DSL недоступны вовсе.
        mapOf("debug" to "metaDebug", "release" to "metaRelease").forEach { (buildType, variant) ->
            getByName(buildType).jniLibs.srcDir(
                layout.buildDirectory.dir("outputs/golang/$variant").get().asFile
            )
        }
    }
}

dependencies {
    implementation(project(":common"))

    implementation(libs.androidx.core)
    implementation(libs.kotlin.coroutine)
    implementation(libs.kotlin.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
}

// Компилятор для cgo берём у NDK. Путь спрашиваем один раз и снаружи задач: внутри
// регистрации задачи обращение к `android.sdkComponents` заставляет AGP собрать свою
// внутреннюю реализацию раньше времени и падает.
val ndkDirectory = androidComponents.sdkComponents.ndkDirectory.map { it.asFile.absolutePath }
val androidMinSdk = 26

androidComponents.onVariants { variant ->
    val cmakeName = if (variant.buildType == "debug") "Debug" else "RelWithDebInfo"

    goAbis.filterKeys { it in abis }.forEach { (abi, spec) ->
        val taskName = golangTaskName(variant.name, abi)
        val outputDir = goOutputBase.map { it.dir(variant.name).dir(abi) }

        val build = tasks.register<Exec>(taskName) {
            group = "build"
            description = "Собирает libclash.so для $abi (${variant.name})"

            workingDir = goModuleDir
            dependsOn(preparePatchedGo)

            // Профильная оптимизация (D-79): файла нет — флаг не ставится.
            val pgoProfile = file("src/main/golang/native/default.pgo")

            // Сборка для съёма профиля поднимает pprof на петле. Отдельный тег, а не
            // готовый `debug`: тот роняет ядро проверкой утечек (F-48).
            val tags = if (project.hasProperty("pgo")) goTags + "pgo" else goTags

            val output = outputDir.get().asFile

            commandLine(
                buildList {
                    add(File(goToolchain, "go.sh").absolutePath)
                    add("build")
                    add("-buildmode"); add("c-shared")
                    add("-trimpath")
                    add("-modfile=${patchedGoMod.get().asFile.absolutePath}")
                    add("-overlay=${patchedMihomoOverlay.get().asFile.absolutePath}")
                    add("-o"); add(File(output, "libclash.so").absolutePath)
                    add("-tags"); add(tags.joinToString(","))
                    if (!project.hasProperty("pgo") && pgoProfile.isFile) {
                        add("-pgo=${pgoProfile.absolutePath}")
                    }
                    add(goPackage)
                }
            )

            environment("GOOS", "android")
            environment("GOARCH", spec.arch)
            environment("CGO_ENABLED", "1")
            spec.arm?.let { environment("GOARM", it) }

            doFirst {
                output.mkdirs()

                val host = if (System.getProperty("os.name").startsWith("Mac")) "darwin-x86_64"
                else "linux-x86_64"

                environment(
                    "CC",
                    "${ndkDirectory.get()}/toolchains/llvm/prebuilt/$host/bin/" +
                        "${spec.triple}$androidMinSdk-clang",
                )
            }

            // Без явных входов смена пина ядра или uTLS в go.mod/go.sum не считается
            // изменением, задача остаётся UP-TO-DATE и .so молча остаётся старым.
            // Проверено: после добавления replace для utls сборка прошла за 5 секунд,
            // а `go version -m libclash.so` показывал прежнюю версию модуля.
            inputs.dir(golangSource)
            inputs.file(singTunPatch)
            inputs.dir(patchedGo)
            // Своя копия sing-mux (D-105) и подмодуль ядра — тоже исходники .so. Без них
            // правка только в мультиплексе не пересобирала ядро: 0.4.6–0.4.8 ушли без двух
            // строк журнала, добавленных после первой сборки (D-110).
            inputs.dir(file("src/foss/golang/sing-mux"))
            inputs.dir(file("src/foss/golang/clash"))
            // uTLS — тоже подмодуль с 27.09.2026 (D-132).
            inputs.dir(file("src/foss/golang/utls"))
            inputs.file(file("src/foss/golang/go.mod"))
            inputs.file(file("src/foss/golang/go.sum"))
            inputs.file(file("src/main/golang/go.mod"))
            inputs.file(file("src/main/golang/go.sum"))
            // A new Go version or patch must rebuild the core as well.
            inputs.dir(goToolchain)
            if (pgoProfile.isFile) inputs.file(pgoProfile)

            outputs.dir(outputDir)
        }

        val variantName = variant.name.replaceFirstChar { it.uppercase() }

        tasks.configureEach {
            // CMake линкуется с собранным ядром…
            if (name.startsWith("buildCMake$cmakeName[$abi]")) {
                dependsOn(build)
            }

            // …а упаковщик берёт его же файлом в apk. Обоим нужна явная зависимость:
            // без неё Gradle законно ругается, что задача читает чужой вывод вслепую.
            if (name == "merge${variantName}JniLibFolders") {
                dependsOn(build)
            }
        }
    }
}
