# Optional offline Persian voice recognition

The speech dialog asks the user to select the existing system recognizer or the
experimental Vosk engine each time. No automatic online fallback occurs. Vosk
uses microphone input on-device; results still require normal application review.
The first offline use extracts the model to app-private storage; uninstalling the
app removes it. Extraction and inference can be slow on older phones.

For a local build, run `python3 scripts/prepare_vosk_model.py` before Gradle.
The script downloads the official `vosk-model-small-fa-0.42.zip` to app/build,
verifies SHA-256, and the archive is embedded in the APK. Both CI workflows do
this before Gradle; a missing or changed archive fails the build rather than
shipping a broken offline option. There is no model download on the user's phone.
The Vosk toolkit and model are Apache-2.0; see the included license and notice.

This implementation needs real-device tests: clean install and model extraction,
airplane mode, live partials, Farsi colloquial and financial numbers, low storage,
permission denial, five-second silence, cancellation/reopen, rotation, background,
and return to the system engine. Verify both 32-bit and 64-bit ARM release APKs.
