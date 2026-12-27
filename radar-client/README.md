# radar-client

The small helper library of [Nexus Radar](https://github.com/NexusSmartAI/nexus-radar), our separate camera app. With it, NexusDrive shows the live
panel of an installed Radar in a home screen card. It holds no camera code, asks for no permission and uses no other library.

- **Source:** the folder `radar-client` of the Nexus Radar project, Apache License 2.0, by Hades Vault. The interface is described there in
  `docs/LAUNCHER_API.md`.
- **Copied:** version 2 of the interface (`RadarContract.VERSION`), December 2026, before the first public release of Radar.
- **Do not edit it here.** Change it in Nexus Radar, then copy it again.

## Update
1. Replace `src/` and `build.gradle` here with those of the Nexus Radar release. Keep this README.
2. Update "Copied" above.
3. Look for new `STATE_` values in `RadarContract` and `RadarPanel`, and give each one a text in `RadarSign` of the launcher.
4. Run `gradle :radar-client:testDebugUnitTest :launcher:testDebugUnitTest :launcher:assembleRelease`.

Older and newer versions of Radar and of this library work together: the interface only grows.
