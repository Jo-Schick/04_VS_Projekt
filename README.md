# GroupTime

> **Modul:** Verteilte Systeme · **Dozent/in:** Eikerling · **Semester:** SoSe 25 (4. Semester) · Medieninformatik, Hochschule Osnabrück


GroupTime ist eine Webanwendung, mit der Sie Gruppenabstimmungen und Terminfindungen schnell und unkompliziert
organisieren können.  
Die Anwendung basiert auf **Spring Boot (Java 17)**, verwendet eine **PostgreSQL 16** Datenbank und läuft vollständig in
**Docker Compose**.

---

## Voraussetzungen

Damit Sie die Anwendung starten können, benötigen Sie:

- **Docker** (Version ≥ 20.10)
- **Docker Compose** (entweder als Plugin `docker compose` oder als Standalone `docker-compose`)

Mehr müssen Sie auf Ihrem System nicht installieren. Java, Maven oder Datenbanken sind nicht notwendig.

---

## Installation und Start

Bitte gehen Sie wie folgt vor:

1. **Quellcode erhalten**  
   Entpacken oder klonen Sie das bereitgestellte Projekt.

2. **In das Projektverzeichnis wechseln**  
   Öffnen Sie eine Konsole und navigieren Sie in das Hauptverzeichnis des Projekts:
   ```bash
   cd GroupTime
   ```
3. **(Optional) Konfiguration anpassen**

   Wenn Sie eigene Einstellungen (z. B. andere Ports oder Datenbank-Passwörter) verwenden möchten, kopieren Sie die
   mitgelieferte Beispiel-Datei:

    ```bash
    cp .env.example .env
   ```
   Danach können Sie in der Datei .env die Variablen anpassen.
   Falls Sie nichts ändern, werden automatisch Standardwerte verwendet:
    - Server-Port: 9090
    - Datenbank-Name: grouptime
    - Datenbank-Benutzer: grouptime
    - Datenbank-Passwort: grouptime

4. **Anwendung starten**

   Führen sie folgenden Befehl aus:
   ```bash
   docker compose up -d --build
   ```
   Damit werden sowohl die Anwendung als auch die Datenbank automatisch gestartet.
   Beim ersten Start kann es etwas länger dauern, bis alle Container bereit sind.

5. **Anwendung aufrufen**
   Öffnen Sie Ihren Browser und rufen Sie die Seite auf:
   https://localhost:9090

---

## Dienste

Das Projekt startet zwei Container:

- app: Die Spring Boot Anwendung (läuft standardmäßig auf Port 9090)
- db: PostgreSQL 16 mit einem persistenten Volume (db-data)

Die Datenbank wird beim Start automatisch mit den in `.env` definierten Zugangsdaten initialisiert.

---

## Verwaltung und Entwicklung

- **Container stoppen:**
   ```bash
   docker compose down
   ```


- **Container stoppen und Datenbank zurücksetzen (Volume löschen):**
   ```bash
   docker compose down -v
   ```


- **Logs ansehen:**
   ```bash
   docker compose logs -f
   ```

---

## Bedienung der Anwendung

Nach dem Start erreichen Sie GroupTime im Browser über http://localhost:9090.

Die wichtigsten Schritte sind:

1. **Login / Registrierung**  
   Melden Sie sich mit einem bestehenden Konto an oder registrieren Sie einen neuen Benutzer.

   **Demo-User:**

   | Mail         | Passwort |
   |--------------|----------|
   | test@test.de | Test     |

2. **Dashboard**
   Nach dem Login gelangen Sie auf das Dashboard. Hier sehen Sie Ihre eigenen Umfragen sowie Einladungen zu anderen
   Umfragen.


3. **Neue Umfrage erstellen**
   Über den Menüpunkt „Neue Umfrage“ können Sie eine eigene Abstimmung anlegen.
    - Titel und Beschreibung festlegen
    - Vorschläge für Termine hinzufügen (mit Datum und Uhrzeiten)
    - Umfrage speichern


4. **Teilnahme an einer Umfrage**
    - Sie gelangen zu Ihrer Umfrage, wenn Sie im Dashboard bei der entsprechenden Umfrage auf `anzeigen` klicken  
      *Oder rufen Sie den Link zu einer Umfrage auf (z. B. /poll/{id}) direkt auf*
    - Stimmen Sie über die vorgeschlagenen Optionen ab
    - Als Gast können Sie einen Namen angeben oder ein automatisch generiertes Alias verwenden.
    - Gäste erhalten ein einmaliges Passwort, mit dem sie ihre Stimme später wieder ändern können.


5. **Übersicht und Ergebnisse**
    - Alle Stimmen werden tabellarisch angezeigt
    - Eigene Stimmen sind sofort sichtbar
    - Ergebnisse aktualisieren sich live über WebSockets


6. **Beispielablauf**
    - Benutzer A erstellt eine Umfrage
    - Benutzer B und Gast C stimmen ab
    - Alle sehen die Ergebnisse in Echtzeit
    - Gast C kann mit dem Einmal-Passwort seine Stimme später erneut ändern

---

## Hinweise zur Entwicklung

Falls Sie die Anwendung lieber außerhalb von Docker starten möchten:

1. Starten Sie eine PostgreSQL-Instanz, z.B. über Docker:

   ```bash
   docker run --name grouptime-db \
    -e POSTGRES_DB=grouptime \
    -e POSTGRES_USER=grouptime \
    -e POSTGRES_PASSWORD=grouptime \
    -p 5432:5432 \
    -d postgres:16
   ```
2. Bauen und starten Sie die Anwendung mit Maven:

   ```bash
   ./mvnw spring-boot:run
   ```

---

## Lizenz

Dieses Projekt wurde im Rahmen des Kurses Verteilte Systeme erstellt und dient ausschließlich zu Demonstrations- und
Abgabezwecken.