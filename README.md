# gocfl-java

Moderne Java-Variante der [`gocfl`](https://github.com/ocfl-archive/gocfl)-Bibliothek für das **Oxford Common File Layout (OCFL)**.

Dieses Modul bietet eine typsichere, performante und idiomatische Java-Implementierung des OCFL-Standards (Java 21+ / Java 25).

---

## Modul: `org.gocfl` (`org.gocfl.ocfl.version`)

Das Paket `org.gocfl.ocfl.version` verwaltet die unterstützten Versionen des Oxford Common File Layout (OCFL) Standards und portiert das Paket `pkg/ocfl/version` aus `gocfl`.

### Funktionen

- **OCFL-Versionsdefinitionen:** Typsicheres `OcflVersion` Enum für `1.0`, `1.1` und `2.0` (inklusive Go-kompatibler Aliase wie `V10`, `V11`, `V20`).
- **Validierung:** Prüfung von Versions-Objekten und Zeichenketten (`"1.0"`, `"1.1"`, `"v1.1"`, `"ocfl_1.1"`).
- **Vergleichsoperationen:** Numerischer und semantischer Versionsvergleich (`isLessThan`, `isGreaterThan`, `isAtLeast`, `compareTo`, `less`).
- **Eingebettete OCFL-Spezifikationen:** Vollständige Markdown-Texte der Original-Spezifikationen OCFL 1.0 und OCFL 1.1 zur Laufzeit über Classpath-Ressourcen abrufbar (`OcflVersion.OCFL_SPEC_1_0`, `OcflVersion.OCFL_SPEC_1_1`, `version.getSpec()`).
- **Namaste-Dateien:** Generierung und Extraktion von Namaste-Identifikatoren für Storage Roots (`0=ocfl_1.1`) und Object Roots (`0=ocfl_object_1.1`).

---

## Konstanten

| Java Enum / Konstante | Wert | Float | Spezifikation | Beschreibung |
|-----------------------|------|-------|---------------|--------------|
| `OcflVersion.V1_0` (`V10`) | `"1.0"` | `1.0` | `ocfl_spec_1.0.md` | OCFL Standard Version 1.0 |
| `OcflVersion.V1_1` (`V11`) | `"1.1"` | `1.1` | `ocfl_spec_1.1.md` | OCFL Standard Version 1.1 |
| `OcflVersion.V2_0` (`V20`) | `"2.0"` | `2.0` | - | Zukünftige OCFL Version |
| `OcflVersion.DEFAULT` | `V1_1` | `1.1` | `ocfl_spec_1.1.md` | Standardversion für neue Objekte |

---

## Verwendung

### 1. Version prüfen & parsen

```java
import org.gocfl.ocfl.version.OcflVersion;

// Validierung über String
if (OcflVersion.isValidVersion("1.1")) {
    System.out.println("OCFL Version 1.1 wird unterstützt");
}

// Parsen
OcflVersion version = OcflVersion.from("1.1");
System.out.println("Version: " + version.getVersion()); // "1.1"
```

### 2. Versionen vergleichen

```java
OcflVersion v10 = OcflVersion.V1_0;
OcflVersion v11 = OcflVersion.V1_1;

if (v10.isLessThan(v11)) {
    System.out.println("1.0 ist älter als 1.1");
}

if (OcflVersion.less(v10, v11)) {
    // Go-kompatible statische Methode
}
```

### 3. Namaste-Dateinamen verarbeiten

```java
// Erzeugung des Storage-Root Namaste-Namens
String storageRootNamaste = OcflVersion.V1_1.getStorageRootNamasteFileName();
// Ergibt: "0=ocfl_1.1"

// Erkennung und Extraktion
Optional<OcflVersion> detected = OcflVersion.extractFromStorageRootNamaste("0=ocfl_1.1");
detected.ifPresent(v -> System.out.println("Storage Root Version: " + v));
```

### 4. OCFL-Spezifikation abrufen

```java
// Über Instanzmethode
OcflVersion.V1_1.getSpec().ifPresent(specMarkdown -> {
    System.out.println("Länge der OCFL 1.1 Spec: " + specMarkdown.length());
});

// Über statische Konstanten
String spec10 = OcflVersion.OCFL_SPEC_1_0;
String spec11 = OcflVersion.OCFL_SPEC_1_1;
```

---

## Original OCFL-Spezifikationen

Die originalen OCFL-Spezifikationsdokumente sind im Modul enthalten:
- `src/main/resources/org/gocfl/ocfl/version/ocfl_spec_1.0.md`
- `src/main/resources/org/gocfl/ocfl/version/ocfl_spec_1.1.md`

---

## Bauen & Testen

Voraussetzung: Java 21 oder neuer (kompatibel mit Java 25).

```powershell
.\mvnw.cmd clean test
```
