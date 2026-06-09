# Sicherheitsmodell fur Groovy-Prufregeln

---

## Wichtiger Hinweis

**Groovy-Code ist ausfuhrbarer Programmcode, keine sichere deklarative Konfiguration.**

Eine Groovy-Regeldatei kann grundsatzlich:

- Dateien lesen und schreiben
- Netzwerkverbindungen offnen
- Prozesse starten
- Umgebungsvariablen lesen
- Beliebige Java-Klassen verwenden
- Endlosschleifen ausfuhren
- Speicher verbrauchen
- Die JVM beeinflussen (`System.exit()`, etc.)

---

## Vertrauensmodell

### MVP (Phase 1-9)

Die erste Version unterstutzt **ausschliesslich lokal ausgewahlte,
vertrauenswurdige Regeldateien**.

Vor der ersten Ausfuhrung einer neuen Datei erscheint ein Dialog:

```
Groovy-Prufregeln sind ausfuhrbarer Programmcode.
Fuhren Sie nur Dateien aus vertrauenswurdigen Quellen aus.

[ ] Diese Regeldatei als vertrauenswurdig markieren

[OK] [Abbrechen]
```

### Vertrauens-Merkmale

Die Anwendung speichert fur jede vertraute Regeldatei:

- Den kanonischen Pfad
- Einen SHA-256-Hash des Dateiinhalts
- Den Zeitstempel (als Zusatzsignal)

Bei Inhaltsanderung wird die Bestatigung erneut angefordert.

---

## In-Process vs Worker

### In-Process (Standard)

- Groovy-Regeln laufen in derselben JVM wie die GUI
- Schnellere Ausfuhrung (kein Prozess-Overhead)
- **Risiko:** `System.exit()` oder OutOfMemory beendet die gesamte Anwendung

### Worker-Prozess (empfohlen fur unsichere Regeln)

- Groovy-Regeln laufen in einer separaten JVM
- Worker kann beendet werden, ohne die GUI zu beeintrachtigen
- Konfigurierbarer Heap und GC-Algorithmus
- Konfigurierbares Timeout (Standard: 5 Minuten)

In den Einstellungen kann zwischen In-Process und Worker umgeschaltet werden.

---

## Verbotene Funktionen

### `@Grab`-Annotationen

Der Compiler ist so konfiguriert, dass `@Grab`-Downloads **nicht**
funktionieren. Es werden keine externen Abhangigkeiten zur Laufzeit
heruntergeladen.

### Netzwerkzugriffe

Die Anwendung fuhrt keine Telemetrie durch und sendet keine Regeldateiinhalte
uber das Netzwerk. Netzwerkzugriffe aus Groovy-Code sind technisch moglich,
werden aber nicht unterstutzt.

---

## Logging und Datenschutz

- Regeldateiinhalte werden nicht ungefragt in Logs geschrieben
- Dateipfade (konnen sensible Informationen enthalten) sind in Logs
  konfigurierbar
- Transferdaten werden nicht vollstandig protokolliert
- Bei Regelfehlern werden nur die benotigte Objekt-ID und relevante Werte
  protokolliert
- Stacktraces nur in der technischen Detailansicht

---

## Empfehlungen fur den Betrieb

1. **Regeldateien prufen:** Vor der ersten Ausfuhrung den Code inspizieren
2. **Worker-Modus verwenden:** Fur unbekannte oder komplexe Regeln
3. **Keine sensiblen Daten in Regeldateien:** Keine Passworter oder Tokens
   hartkodieren
4. **Regeldateien versionieren:** Anderungen nachvollziehbar dokumentieren
5. **Nur aus vertrauenswurdigen Quellen:** Keine Regeldateien aus
   ungepruften Downloads verwenden

---

## Zukunft: Prozess-Isolation (Phase 10)

Langfristiges Ziel: Der Worker-Modus wird zur Standard-Ausfuhrungsumgebung
fur Groovy-Regeln:

```
Desktop-JVM
  → Validation Request
  → separater Worker-Prozess
  → Result Events
```

Vorteile:
- Worker kann zuverlassig beendet werden
- JVM-Absturz betrifft nicht die GUI
- Speicherlimit pro Worker
- Timeout erzwungen
- Sauberere Classpath-Trennung
