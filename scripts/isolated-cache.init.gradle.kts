// Points the local build cache at -Pshipit.cacheDir=<dir> so a
// measurement starts from an empty cache and never touches the one
// in the Gradle user home.
val cacheDir = gradle.startParameter.projectProperties["shipit.cacheDir"]

settingsEvaluated {
    if (cacheDir != null) {
        buildCache {
            local {
                directory = File(cacheDir)
            }
        }
    }
}
