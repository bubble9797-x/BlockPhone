# Contributing

Use JDK 25 and the checked-in Gradle wrapper. No system Gradle install is needed. Build the current matrix sequentially from a clean checkout.

```bash
while IFS='=' read -r mc api; do
  ./gradlew "-Pmc=$mc" build && python3 tools/verify.py "$mc" || exit 1
done < versions.properties
```

```powershell
foreach ($row in Get-Content versions.properties) {
    $game = $row.Split('=')[0]
    .\gradlew.bat "-Pmc=$game" build
    if ($LASTEXITCODE) { throw "Build failed for $game" }
    py tools/verify.py $game
    if ($LASTEXITCODE) { throw "Verification failed for $game" }
}
```

After every target passes, run `python3 tools/bundle.py` to collect verified JARs, test counts and checksums under build/verified. It performs no network operations.

Run `./gradlew -Pmc=26.4 -Psmoke runClient` on a computer with a supported graphics driver. This starts a temporary local game and writes test screenshots in run-smoke. See [testing](docs/testing.md) for the optional dedicated test. Test output uses a separate build path. Never run two Gradle builds at the same time in one checkout.

Shared server and networking code lives in src/main. All screens, Java2D, camera, key and renderer code belongs in src/client or a client-specific adapter. The legacy source set uses the remapping Loom plugin. The modern, summer and winter adapters cover the later rendering APIs. Keep version changes in these directories. Avoid dependencies on game classes in business logic.

## New game versions

1. Check the official game manifest, Fabric Meta, Fabric API Maven index and Fabric migration notes. Confirm the runtime JDK and resource formats.
2. Add the exact game and API version to versions.properties. Check the plugin and adapter selection in build.gradle. Add a separate adapter for new API breaks.
3. Extend the build and Modrinth workflow matrices, compatibility table and draft listing. Check the expected artifact count in the release job.
4. Exercise both the previous and new game versions. Inspect item models, GUI scales, recipe gating, networking, persistence, camera, reconnects and client-only fallback. Record the results and known limitations.
5. Bump modVersion, add a changelog entry and tag the tested commit with v followed by that version. Review the resulting GitHub draft before release.

To regenerate original model and sound resources run tools/assets.py with Python, Pillow, NumPy and SoundFile. The outputs are checked in. Normal builds require none of those packages. The Ogg encoder may generate a different stream serial on each run.

Keep commits focused. Include tests for changes to permissions, protocol parsing, migrations and gameplay logic. Never submit a real save, credentials, screenshots containing private chat or logs with account details.
