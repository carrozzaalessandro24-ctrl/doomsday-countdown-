# Compilare l'APK da telefono con GitHub Actions

1. Crea un nuovo repository su GitHub, per esempio `doomsday-countdown`.
2. Carica **tutto il contenuto di questa cartella** nel repository.
   È importante che `app`, `build.gradle.kts`, `settings.gradle.kts` e `.github`
   siano direttamente nella radice del repository.
3. Apri il repository su GitHub.
4. Vai su **Actions**.
5. Apri **Build Doomsday APK**.
6. Premi **Run workflow** e conferma.
7. Attendi il segno verde della build.
8. Apri la build completata e, in fondo alla pagina, scarica
   l'artifact **DoomsdayCountdown-APK**.
9. Estrai lo ZIP scaricato: dentro troverai `app-debug.apk`.
10. Apri l'APK sul Redmi e autorizza l'installazione da questa origine se richiesto.

Nota: GitHub Actions compila l'APK su un server Linux x86_64, quindi evita
i problemi ARM64 incontrati con Gradle/aapt2 direttamente in Termux.
