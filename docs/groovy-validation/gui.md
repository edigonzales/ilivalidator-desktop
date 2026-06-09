# GUI-Anleitung: Groovy-Prufregeln verwalten

---

## Regeldatei hinzufugen

1. Im Hauptfenster im Bereich **Zusatzliche Prufregeln** auf **Verwalten ...** klicken
2. Im Dialog auf **Hinzufugen ...** klicken
3. Eine oder mehrere `.groovy`-Dateien auswahlen
4. Die Dateien erscheinen in der Tabelle

---

## Der Dialog "Zusatzliche Prufregeln"

| Spalte | Bedeutung |
|--------|-----------|
| Aktiv | Checkbox: Regeldatei aktivieren/deaktivieren |
| Regeldatei | Dateiname und Pfad |
| Status | `gultig`, `noch nicht gepruft`, `deaktiviert`, oder Fehler |
| Regeln | Anzahl definierter Regeln in der Datei |

### Aktionen

- **Hinzufugen ...** – Neue Regeldatei(en) auswahlen
- **Entfernen** – Ausgewahlte Regeldatei aus der Liste entfernen
- **Prufen** – Regeldatei kompilieren und validieren (ohne Datenvalidierung)
- **Datei offnen** – Regeldatei im System-Editor offnen
- **Im Dateimanager anzeigen** – Ordner mit der Regeldatei im Dateimanager offnen
- **Beispiel erstellen ...** – Eine neue Beispiel-Regeldatei erzeugen

---

## Prufung ohne Datenvalidierung

Mit dem Button **Prufen** konnen Sie Ihre Regeldateien validieren lassen,
ohne eine vollstandige Datenvalidierung durchzufuhren:

1. Die `.groovy`-Datei wird kompiliert
2. Die DSL wird validiert (fehlende `check`, doppelte IDs, etc.)
3. Optional: Zielklassen werden gegen das Modell gepruft
4. Das generierte INTERLIS-Modell wird kompiliert

Das Ergebnis sehen Sie im Diagnosebereich.

---

## Aktivieren/Deaktivieren

Uber die Checkbox in der Tabelle konnen Sie einzelne Regeldateien aktivieren
oder deaktivieren, ohne sie aus der Liste zu entfernen. Deaktivierte Dateien
werden bei der Validierung ignoriert.

---

## Vertrauenswurdigkeit

Beim ersten Hinzufugen einer Regeldatei erscheint ein Sicherheitshinweis:

> Groovy-Prufregeln sind ausfuhrbarer Programmcode.
> Fuhren Sie nur Dateien aus vertrauenswurdigen Quellen aus.

Bestatigen Sie den Dialog und setzen Sie optional den Haken
**Diese Regeldatei als vertrauenswurdig markieren**. Bei Inhaltsanderungen
der Datei wird die Bestatigung erneut angefordert.

---

## Generiertes Modell anzeigen

Nach einer erfolgreichen Prufung konnen Sie das generierte INTERLIS-Modell
einsehen. Klicken Sie dafur im Diagnosebereich auf **Generiertes Modell**.

---

## Persistenz

Die Auswahl und Konfiguration der Regeldateien wird in der
Desktop-Konfiguration gespeichert und beim nachsten Start wiederhergestellt.

---

## Tastaturbedienung

Der Dialog ist vollstandig mit der Tastatur bedienbar:

- `Tab` / `Shift+Tab` – Zwischen Elementen wechseln
- `Leertaste` – Checkboxen umschalten
- `Enter` – Aktion ausfuhren
- `Esc` – Dialog schliessen
