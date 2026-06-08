# IDE-Unterstützung: Eclipse / Spring Tool Suite

## Voraussetzungen

- Eclipse 2024-06 oder neuer (oder Spring Tool Suite 4)
- Java 17+ (Temurin empfohlen)
- **Groovy-Eclipse Plugin** installiert
  - `Help → Eclipse Marketplace → "Groovy Development Tools"`
  - Alternativ: https://github.com/groovy/groovy-eclipse/wiki

## Projekt einrichten

### Variante 1: Projekt aus ilivalidator-desktop erstellen

1. In ilivalidator-desktop: `Zusätzliche Prüfregeln → Beispielprojekt erstellen …`
2. In Eclipse: `File → Import → Gradle → Existing Gradle Project`
3. Projektverzeichnis auswählen
4. Eclipse importiert Abhängigkeiten und konfiguriert Groovy-Support

### Variante 2: Manuell einrichten

1. Neues Gradle-Projekt anlegen
2. `build.gradle` wie im IntelliJ-Guide beschrieben
3. `Right-click → Configure → Convert to Gradle Project`
4. `Right-click → Configure → Convert to Groovy Project`

## Code Completion

Eclipse mit Groovy-Eclipse bietet grundlegende Completion durch:

- Statische DSL-API (Java-Klassen mit `@DelegatesTo`)
- `.dsld`-Datei als Ergänzung für dynamische Methoden (optional)

### Empfohlene Schreibweise

```groovy
import ch.interlis.ilivalidatordesktop.validation.groovy.api.IliObject
import ch.interlis.ilivalidatordesktop.validation.groovy.api.ValidationContext

rules {
    mandatory('title-present') {
        on 'ExampleModel.Topic.Dataset'
        message 'Der Titel muss definiert sein.'

        check { IliObject self ->
            self.text('title') != null
        }
    }
}
```

Die **explizite Typdeklaration** (`IliObject self`) ist in Eclipse besonders wichtig, da Groovy-Eclipse damit zuverlässiger Completion bietet als mit impliziten Typen.

### Mit generierter API

```groovy
import generated.ExampleModel.Topic.DatasetObject

check { DatasetObject self ->
    self.title != null  // Completion via Properties
}
```

## Bekannte Einschränkungen

- Groovy-Eclipse unterstützt nicht alle Groovy-4-Features vollständig. Empfohlen wird Groovy 4.0.22.
- Completion für Closures mit `@DelegatesTo` funktioniert, aber weniger zuverlässig als in IntelliJ
- `.dsld`-Dateien werden nur bei Bedarf empfohlen und sind kein Ersatz für statische Typen
- Eclipse kann bei grossen Gradle-Projekten langsamer sein als IntelliJ

## Alternative

Falls Groovy-Eclipse Probleme bereitet: IntelliJ IDEA Community Edition (kostenlos) bietet besseren Groovy-Support und ist für die Regelentwicklung empfohlen.
