# Doomsday Countdown Live Wallpaper

Live wallpaper Android con countdown aggiornato ogni secondo fino al
**18 dicembre 2026, ore 00:00, fuso Europe/Rome**.

## Come compilare
1. Apri questa cartella con Android Studio.
2. Attendi il completamento del Gradle Sync.
3. Collega il Redmi Note 15 con Debug USB attivo oppure usa "Build > Build APK(s)".
4. Installa l'APK generato sul telefono.
5. Apri l'app "Doomsday Countdown".
6. Tocca "IMPOSTA COME SFONDO LIVE".
7. Nella schermata di sistema seleziona la destinazione consentita da HyperOS.

## Schermata di blocco su HyperOS
Android permette al live wallpaper di essere selezionato tramite il picker di sistema.
La disponibilità di "solo schermata di blocco" dipende dalla versione di HyperOS:
alcuni firmware consentono "Home e blocco", altri non permettono il live wallpaper
esclusivamente sulla lock screen.

## Countdown
Il timer viene disegnato direttamente dal wallpaper e si aggiorna ogni secondo.
Non richiede internet.


## V4 finale
La V4 aggiunge un orologio live e una data live configurabili da `remote/config.json`.
Dopo aver installato questa versione, le normali modifiche grafiche e di layout
possono essere fatte dal repository GitHub senza reinstallare l'APK.
