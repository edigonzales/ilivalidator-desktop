# Groovy-Prufregeln fur ilivalidator-desktop

Mit Groovy-Prufregeln konnen Sie zusatzliche fachliche Validierungsregeln
definieren und zusammen mit einer normalen ilivalidator-Validierung ausfuhren –
ohne Java-Code schreiben oder ein JAR bauen zu mussen.

---

## Was ist das?

Sie schreiben eine einfache `.groovy`-Datei mit Regeln in einer DSL
(domain-specific language). Die Anwendung:

1. Kompiliert Ihre Regeldatei
2. Generiert ein zusatzliches INTERLIS-Modell
3. Fuhrt Ihre Regeln als normale ilivalidator-Constraints aus
4. Zeigt Verletzungen als normale Validierungsfehler an

```groovy
rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'Der Titel fehlt.'
        check { self -> self.text('title') != null }
    }
}
```

---

## Schnelleinstieg

5 Minuten bis zur ersten Regel:

1. [Quickstart](quickstart.md) – Schritt-fur-Schritt-Anleitung
2. [GUI-Anleitung](gui.md) – Regeldateien in der Oberflache verwalten

---

## Referenz

- [DSL-Referenz](dsl-reference.md) – Vollstandige Syntax der Regelsprache
- [Objekt-API](object-api.md) – `IliObject`: Zugriff auf Attribute, Strukturen, Referenzen
- [Kontext-API](context-api.md) – `ValidationContext`: Objekt-ubergreifende Abfragen
- [Fehlermeldungen](messages.md) – Meldungen formulieren und Platzhalter nutzen

---

## Fortgeschrittene Themen

- [Generiertes Modell](generated-model.md) – Aufbau des INTERLIS-Zusatzmodells
- [Performance](performance.md) – Grosse Datenmengen, Indizes, Optimierung
- [Sicherheit](security.md) – Vertrauensmodell und Worker-Isolation
- [Fehlerbehebung](troubleshooting.md) – Haufige Probleme und Losungen

---

## IDE-Unterstutzung

- [IntelliJ IDEA](ide-intellij.md)
- [Eclipse / Spring Tool Suite](ide-eclipse-sts.md)
- [Visual Studio Code](ide-vscode.md)

---

## Entwickler

- [Groovy-Regelwerkstatt](workshop.md) – Integrierter Editor zum Entwickeln von Regeln
- [Architektur](../development/groovy-validation-architecture.md) – Technische Architektur
- [DSL erweitern](../development/extending-the-dsl.md) – Neue Regeltypen hinzufugen
