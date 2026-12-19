# AutoKit (Fabric 1.21.4)

Mod kliencki: co X sekund (domyslnie 60) wysyla na serwer komende `/kit`.

## Uzycie w grze
- **K** - wlacz/wylacz (klawisz zmienisz w Opcje > Sterowanie > AutoKit)
- `/autokit on` / `/autokit off` / `/autokit status`
- `/autokit command <tekst>` - zmiana komendy, np. `/autokit command kit daily`
- `/autokit interval <sekundy>` - zmiana interwalu
- Ustawienia zapisuja sie w `config/autokit.properties`

Mod dziala tylko gdy jestes na serwerze (w menu licznik stoi).

## Budowanie
Wymagania: JDK 21 + Gradle 8.12+ (albo wrapper).

    gradle wrapper --gradle-version 8.12
    ./gradlew build        (Windows: gradlew.bat build)

Gotowy plik: `build/libs/autokit-1.0.0.jar` -> wrzuc do `.minecraft/mods/`
razem z Fabric Loader 0.16+ i Fabric API dla 1.21.4.

Jesli zmieni sie wersja Fabric API, zaktualizuj `fabric_version` w gradle.properties
(aktualne: https://fabricmc.net/develop).
