# Contributing to material-mascot

Thanks for helping. Issues and pull requests are welcome.

1. Fork, then clone with submodules: `git clone --recurse-submodules <your fork>` (or `git submodule update --init --recursive`).
2. Branch from `main` (`master` in material-mascot) and keep each PR to one change.
3. Run the checks before pushing: `./gradlew :mascot:test` and `cargo test`. Add a test for new behaviour.
4. Match the surrounding code style (Kotlin official style, `cargo fmt`). Do not add dependencies without saying why in the PR.
5. By contributing you agree your work is licensed under MIT.

Anything that moves state through stages belongs in one named sealed type, not scattered booleans.
Report security problems privately, see [SECURITY.md](SECURITY.md).
