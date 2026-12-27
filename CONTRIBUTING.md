# Contributing

Thank you for helping. All changes come in as **pull requests** from your own fork. The owner reviews every one and merges it.

## Steps
1. For anything bigger than a small repair, open an issue first, so that no work is lost.
2. Fork the repository and make a branch for one subject.
3. Read [docs/SPEC.md](docs/SPEC.md) (what the app must do) and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (how the parts fit).
4. Add tests for each new rule. Do not weaken existing tests to make a change pass.
5. Run the tests and the release build:
   ```sh
   gradle :launcher:testDebugUnitTest :radar-client:testDebugUnitTest :launcher:assembleRelease
   ```
6. Open a pull request. Say what changes and why, and what you tried on a real player. "Not tried" is a fine answer; a wrong one is not.

## Rules for this project
- **The car is only read.** Nothing may go around `ObdGate`, and its list may not grow beyond reading.
- **Honest states.** Never show an old or guessed value as a live one. No text may say that the way is clear or that driving gets safe.
- No accounts, advertising, usage statistics or recording. A new permission or web address needs an issue first, and a line in [docs/PRIVACY.md](docs/PRIVACY.md).
- No work while nothing is visible.
- Java 17, no Kotlin, no new libraries. Files below about 600 lines. The app starts at Android 8.0 (API 26).
- Texts for users go into the string resources, in plain English. Icons are drawn for this project.
- `radar-client` is a copy. Change it in [Nexus Radar](https://github.com/NexusSmartAI/nexus-radar), not here.
- No location, licence plates, vehicle numbers, names, keys or local paths in the repository.

## Licence
By sending a pull request you agree that your contribution is under the [Apache License 2.0](LICENSE), as its section 5 says.
Send only work that you may give under this licence.
