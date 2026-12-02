package org.akuatech.ksupatcher.data

object UpdateConfig {
    // Point these at your fork if you distribute a modified build.
    const val appOwner = "akuatech"
    const val appRepo = "ksupatcher"

    // Official KernelSU release whose ksud is bundled in jniLibs. The bundled
    // binary embeds the matching LKM for every supported KMI, so patching
    // works offline. Update app/src/main/jniLibs/arm64-v8a/libksud.so when
    // bumping this tag.
    const val ksuTag = "v3.3.1"

    // KernelSU-Next keeps its own LKM source.
    const val ksunLkmOwner = "cyberknight777"
    const val ksunLkmRepo = "ksu-lkm"
    const val ksunModuleAsset = "kernelsu_next.ko"

    val supportedKmis = listOf(
        "android12-5.10",
        "android13-5.10",
        "android13-5.15",
        "android14-5.15",
        "android14-6.1",
        "android15-6.6",
        "android16-6.12",
        "android17-6.18",
    )
}
