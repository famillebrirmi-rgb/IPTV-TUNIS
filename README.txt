1. Ouvrir le dossier dans Android Studio (Hedgehog ou plus récent), attendre la synchro Gradle.
2. Renseigner les URL dans app/src/main/assets/channels.json
   - "type": "hls"  -> flux .m3u8 / mp4 lu dans l'appli
   - "type": "web"  -> ouvre le lien (site officiel, YouTube live...) dans le navigateur/YouTube
3. Build > Build APK(s), ou Run sur un téléphone.
