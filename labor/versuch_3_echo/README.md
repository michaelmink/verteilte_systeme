# Versuch 3 – Echo-Algorithmus (Verteilte Summenbildung + Top-5)

Simulation eines verteilten Netzwerks, in dem per Probe/Echo-Algorithmus die
Gesamtmenge des verfügbaren Speicherplatzes aller Knoten berechnet wird
(ohne zentralen Koordinator, ohne Topologie-Kenntnis der Knoten).
Zusätzlich ermittelt der Initiator die **Top-5 der Speicherplatzverbraucher**
(Heimarbeit) – bei beschränkter Nachrichtenlänge (max. 5 Einträge pro Echo).

Das Projekt liegt im Unterordner [`echo/`](./echo).

## Komponenten

| Komponente | Datei | Aufgabe |
|---|---|---|
| Controller + Deployment | `echo/src/main/java/org/example/Controller.java` | Liest `mynet.json`, startet die Knoten-Prozesse, schickt START, sammelt Logs/RESULT, zählt I/E-Nachrichten, bedient die Visualisierung |
| Node | `echo/src/main/java/org/example/SetUpNode.java` | Ein Prozess pro Knoten; Echo-Algorithmus mit Teilsummen- und Top-5-Aggregation |
| Zustand | `echo/src/main/java/org/example/NodeState.java` | informed, neigh_informed, upward_node, storage_sum, Top-5-Liste |
| Netzdefinition | `echo/src/main/resources/mynet.json` | 10 Knoten, 22 ungerichtete Kanten (je zweimal gerichtet eingetragen), storage 1..N, Controller-Adresse |
| Start-Wrapper | `echo/src/main/resources/start_node.sh` | Startet das Fat-Jar lokal oder remote (ssh/scp) |
| Visualisierung | `echo/vis.html` | Live-Ansicht im Browser (SSE) mit Zeitleiste, Einzelschritt, Legende, Node-State-Tabelle |

## Starten

```bash
cd echo
./gradlew build        # baut auch das Fat-Jar build/libs/vs-lab3.jar
./gradlew run          # startet Controller + alle Knoten-Prozesse
```

Danach im Browser: **http://localhost:8080/**

Der Controller fragt den Initiator-Knoten ab (Format `IP:Port`, Enter =
Default `127.0.0.1:5000`) und sendet ihm die START-Nachricht. Nach
Terminierung meldet der Initiator Summe und Top-5 per RESULT an den
Controller.

### Erwartete Ausgabe (storage 1..10)

```
FINAL RESULT: 55
Anzahl I-Nachrichten: 35        # = 2*Kanten - (N-1) = 44 - 9
Anzahl E-Nachrichten: 9         # = N - 1 (Spannbaum)
TOP-5 Speicherplatzverbraucher:
  Node 9: 10
  Node 8: 9
  Node 7: 8
  Node 6: 7
  Node 5: 6
```

## Nachrichten & Schnittstellen

- Transport: **UDP**, Payload JSON (Gson)
- `Message {type, sender_addr, value, txt, top5}` – type: `Start`, `I`, `E`, `RESULT`;
  `value`/`top5` nur bei E/RESULT gefüllt (I-Nachrichten tragen keine Daten)
- `LogEvent {node_id, ts, kind, from, to, msgType, value, …, storage_sum, top5}` –
  kind: `SEND`, `RECV`, `STATE`, `RESULT`; wird nach jedem Empfang an den
  Controller geschickt und in `events.jsonl` sowie per SSE an den Browser geloggt
- Knoten-Prozess-Argumente (ssh-sicher, keine Semikolons):
  `<id> <ip:port> <storage> <controller-ip:port> <nachbar1-ip:port> …`
- Latenz-Simulation (Anforderung 9): `sleep(w)` mit zufälligem 0 < w < 100 ms
  nach jedem Receive

## Top-5-Algorithmus (Heimarbeit)

Jeder Knoten trägt sich selbst als `(storage, node_id)` in seine Top-5-Liste
ein. Beim Empfang eines Echos wird die Liste des Kindes eingemergt (absteigend
nach storage sortiert, Tie-Break über node_id, auf 5 gekappt). Da jeder global
Top-5-Knoten erst recht Top-5 seines Teilbaums ist, geht beim Kappen nie ein
relevanter Eintrag verloren – korrekt für beliebige Topologien, Nachrichtenlänge
konstant (≤ 5 Einträge).

## Aufräumen nach abgebrochenen Läufen

```bash
pkill -f vs-lab3.jar
fuser -k 5050/udp
```
