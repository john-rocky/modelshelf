# Model Shelf

Model Shelf is an Android app that downloads AI models to your phone and runs them there.
You pick a model from the shelf: the [LiteRT-LM](https://github.com/google-ai-edge/LiteRT-LM) chat models of the [litert-community](https://huggingface.co/litert-community) organization on Hugging Face, listed in the app under "From litert-community on Hugging Face".
Models from Google AI Edge Gallery's model list are shown too.
Once a model file is on your phone, the app runs it without an internet connection.
Model Shelf is a fork of Google AI Edge Gallery 1.0.23 and is not made or endorsed by Google.

Model Shelf needs a 64-bit phone with Android 12 or later.

## Get the app

Build Model Shelf from source; see [Build from source](#build-from-source).

## When it does not work

- Until the app has loaded the shelf or Google AI Edge Gallery's model list once, it needs an internet connection each time you open it; without one it shows "Failed to load model list".
- A model that needs more memory than your phone has can make the app crash. The app shows no memory warning for files on the shelf, so start with a small one.
- Model Shelf has no Hugging Face sign-in, so gated repos on the shelf only link to their Hugging Face page. Other models that need a sign-in download only with a Hugging Face access token you enter in Settings.

## Privacy

The privacy policy is at <https://john-rocky.github.io/modelshelf/privacy.html>.

## License and upstream

Model Shelf is released under the Apache License 2.0 ([LICENSE](LICENSE)).
For Google AI Edge Gallery's own documentation, see [google-ai-edge/gallery](https://github.com/google-ai-edge/gallery).

## Main changes from Google AI Edge Gallery 1.0.23

- **Package name.** Model Shelf has its own package name, `io.github.johnrocky.modelshelf`, so it installs as a separate app next to Google AI Edge Gallery ([app/build.gradle.kts](Android/src/app/build.gradle.kts)). The app's source code keeps upstream's Kotlin package, `com.google.ai.edge.gallery`.
- **The shelf.** The app loads the shelf from Hugging Face when you open it, and shows the last saved copy when Hugging Face does not answer ([LiveList.kt](Android/src/app/src/main/java/com/google/ai/edge/gallery/huggingface/LiveList.kt)). The settings the app uses for a file come from the `litert_lm:` block of its model card, or from the `litertlm_manifest.json` in its repository when the card has no such block; a block without a `variants` list takes each file's entries from the manifest. A file is on the main shelf only when its model card or manifest has a `checked` entry for Android with at least 3 runs and the same `top_k`, `top_p` and `temperature` that the app will use. Other files that the app lists for your phone are under "Folded: not checked on a phone".
- **Local API.** Other apps on the phone can use your downloaded models through a local API at `http://127.0.0.1:11434`, which accepts Ollama-style and OpenAI-style requests ([ApiServer.kt](Android/src/app/src/main/java/com/google/ai/edge/gallery/server/ApiServer.kt)). An app gets access after it asks and you tap Allow ([ConnectActivity.kt](Android/src/app/src/main/java/com/google/ai/edge/gallery/server/ConnectActivity.kt)). Settings > Local API can also copy a token for a computer you control ([LocalApiActivity.kt](Android/src/app/src/main/java/com/google/ai/edge/gallery/server/LocalApiActivity.kt)). The [caller sample](Android/samples/caller/README.md) shows how an app connects.
- **Download check.** For every file on the shelf, folded or not, the app checks each download against the size and SHA-256 that Hugging Face publishes for the file, or else those in the repository's `litertlm_manifest.json` ([DownloadIntegrity.kt](Android/src/app/src/main/java/com/google/ai/edge/gallery/worker/DownloadIntegrity.kt)). A value that neither source gives is not checked. A file that does not match is deleted, and the download fails.
- **Report.** Each text answer from a model has a Report button, which sends a report to the developer only when you tap Send ([ReportAnswerDialog.kt](Android/src/app/src/main/java/com/google/ai/edge/gallery/ui/common/ReportAnswerDialog.kt)).
- **Analytics and usage logs.** The app has no analytics: the analytics calls kept from upstream send nothing ([Analytics.kt](Android/src/app/src/main/java/com/google/ai/edge/gallery/Analytics.kt)). Two libraries from Google inside the app, MediaPipe Tasks and datatransport, still try to send usage logs. In the app's network security configuration, the hosts they send to are pinned to a key that no certificate has, so each connection fails before any log is sent ([network_security_config.xml](Android/src/app/src/main/res/xml/network_security_config.xml)).
- **Features left out.** Instant Media Search (Smart Album in the source), Tiny Garden and Mobile Actions do not appear in the app. The permissions that Instant Media Search needed to read the photo and video library are removed ([AndroidManifest.xml](Android/src/app/src/main/AndroidManifest.xml)). The built-in mood tracker skill is removed.

## Build from source

You need JDK 17 or JDK 21 and the Android SDK. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to the Android SDK folder. The app compiles against SDK Platform 37.

```sh
cd Android/src
./gradlew :app:assembleDebug
```

It writes `Android/src/app/build/outputs/apk/debug/app-debug.apk`: a debuggable APK of Model Shelf 1.0.23.1 with native code for arm64-v8a and x86_64.
