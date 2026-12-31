# Music Timeline – Android-app 0.2.0

Music Timeline är ett musikquiz där spelarna placerar låtar i rätt tidsordning.

## Nuvarande funktioner
- Kotlin + Jetpack Compose.
- Kategorival och val av individuellt spel eller lag.
- Spelflöde: redo → spela → avslöja.
- Rörelsestyrning med telefonens accelerometer.
- Sökning efter låtmetadata via MusicBrainz.
- Visning av låttitel, artist och första utgivningsår när uppgiften finns.
- Öppna en Spotify-sökning för vald låt.

## Musik och licenser
- MusicBrainz används för metadata, inte ljudfiler. Den publika webbtjänsten är kostnadsfri för icke-kommersiell användning och kräver en identifierande User-Agent.
- Appen begränsar MusicBrainz-anrop till högst ett per sekund.
- Spotify öppnas externt. Appen använder inte Spotifys API för att strömma musik och spelar inte upp kommersiella inspelningar själv.
- En Spotify-sökning kan visa flera versioner av en låt; kontrollera rätt inspelning innan uppspelning.
- Kommersiell användning av MusicBrainz-tjänsten behöver utredas separat.

## Bygg
Projektet använder Android Gradle Plugin 8.7.3, Kotlin 2.0.21 och Java 17.

1. Öppna projektets rotmapp i Android Studio.
2. Använd Gradle 8.9 eller generera en Gradle Wrapper med version 8.9.
3. Låt Gradle synkronisera och bygg appens debug-variant.

GitHub Actions kör också `gradle assembleDebug` för pushar och pull requests.

## Kända begränsningar
- MusicBrainz ger metadata, inte ljud eller garanterad träffsäkerhet för kommersiella låtar.
- Låtuppspelning sker manuellt i Spotify eller annan godkänd musiktjänst.
- Kategorier och lagläge är ännu inte kopplade till filtrering respektive separat poängsättning.
- Låtlängdsinställningen är ännu inte kopplad till uppspelning.
- Accelerometerbeteendet behöver verifieras på fysisk telefon.
