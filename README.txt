TunisiaTV - V1 00.01.00

CONFIGURER LES CHAINES (app/src/main/assets/channels.json)
  [{"name": "Nom", "type": "hls" | "web", "url": "https://..."}]
  "hls" : flux .m3u8 autorisé, lu dans l'appli (Media3 / ExoPlayer, paysage plein écran)
  "web" : lien officiel (site de la chaîne ou direct YouTube), ouvert dans le navigateur / YouTube
  Une URL vide = chaîne désactivée (message à l'écran). Une URL doit commencer par http:// ou https://.
  N'utilisez que des sources officielles ou autorisées.

COMPILER
  A. GitHub Actions : onglet Actions > "Build APK" > Run workflow, puis télécharger
     l'artefact "TunisiaTV-V1-00.01.00-debug-apk" (app-debug.apk).
  B. Android Studio : ouvrir le dossier, synchro Gradle, Build > Build APK(s).
  C. Terminal (JDK 17 + SDK Android) : ./gradlew assembleDebug
     APK : app/build/outputs/apk/debug/app-debug.apk

INSTALLER
  adb install -r app-debug.apk
  ou copier l'APK sur le téléphone et autoriser « Installer des applis inconnues ».
