# Music Timeline – Android prototyp 0.1.0

Detta är en första UI-/spel-flödesprototyp, inte en färdig musikapp.

## Innehåll
- Kotlin + Jetpack Compose
- Kategorival och val av individuellt/lag
- Grundflöde: redo → spela → avslöja
- Accelerometerhändelser för skärm nedåt/uppåt
- Demo-kort med tydligt fiktiva metadata
- Enkel manuell poängräkning
- Inställning för tänkt låtlängd

## Viktiga begränsningar
- Ingen kommersiell musik eller streamingkälla är ansluten.
- Demo-kortet är fiktivt.
- Låtlängdsreglaget är ännu inte kopplat till en ljudspelare.
- Rörelsedetekteringen behöver testas på den faktiska telefonen och kalibreras.
- Ingen APK har byggts i detta projekt.

## Bygg
1. Installera Android Studio.
2. Öppna projektmappen.
3. Låt Gradle synkronisera.
4. Anslut en Android-telefon med USB-felsökning aktiverad eller använd emulator.
5. Kör appen från Android Studio.

## Nästa utvecklingssteg
1. Lägg till licensierad musikkatalog med uttryckligt godkännande för musikquiz.
2. Implementera provider-gränssnitt och riktig ljuduppspelning med AndroidX Media3.
3. Lägg till databas för låtar, kategorier, egna spellistor och spelhistorik.
4. Förbättra sensorernas orienteringslogik med debouncing och kalibrering.
5. Bygg och testa APK på fysisk enhet.
