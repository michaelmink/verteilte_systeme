# PreLab

## 1.
Welche Struktur ("Bauart") haben verteilte Algorithmen in der Regel? Geben Sie eine
Skizze und die Beschreibung dazu. (Suchen Sie die passende Folie aus der
Vorlesung!) 

Event - Action Modell

Ein Knoten wartet auf eine eintreffende Nachricht und führt eine entsprechende Aktion durch, abhängig vom eintreffenden Nachrichtentyp.

Der Knoten führt i.d.R. einen Zustandsübergang durch (d.h. berechne einen neuen Wert der lokalen Zustandsvariablen)

Danach versendet dieser Knoten eine oder mehrere Nachrichten mit wohldefinierten Inhalt an einen oder mehreren direkten Nachbarn

![Skizze](./skizze_frage_1.png)

## 2.
Welche allgemeinen Eigenschaften muss man für einen verteilten Algorithmus
nachweisen? 

Für einen verteilten Algorithmus muss man folgenden Eigenschaften nachweisen:
* Korrektheits-Eigenschaft: Ein verteilter Algorithmus heisst korrekt, wenn bei beliebigem Ablauf des Algorithmus nach dessen Terminierung alle Knoten den erwünschten Zustand haben.

* Terminierungs-Eigenschaft: Ein verteilter Algorithmus terminiert, wenn bei beliebigem Ablauf des Algorithmus irgendwann ein Zustand auftritt, bei dem gilt:
  * keiner der Knoten führt eine Aktion aus
  * in keinem der Kommunkationskanäle befinden sich noch Nachrichten. Diese Bedingung ist wichtig, um sicherzustellen dass durch später eintreffende Nachrichten keine nachträgliche Zustandsänderungen eintreten. Die Terminierungsfeststellung in nichtverteilten Systemen ist deshalb nicht so schwierig, weil der Nutzer den globalen Zustand jederzeit einsehen kann und sieht ob ein oder mehrere Prozesse noch aktiv sind.  

Der Flooding Algorithmus terminiert immer, weil jeder Knoten aufgrund des informed Flags eine Nachricht höchstens einmal weiterleitet. Es gibt also endlich viele Messages (höchstens 2e).
Der Initiator kann bei einem reinen Flooding Algorithmus nicht wissen wann der Algorithmus terminiert hat, weil er die Netzwerktopologie nicht kennt und auch keine Rückmeldung erhält. Dazu bräuchte er die Rückmeldung der Knoten.

* Lebendigkeits (Liveness) Eigenschaft: ein verteilter Algorithmus heisst lebendig, wenn bei beliebigem Ablauf des Algorithmus keine Verklemmungs-(Deadlock-) Zustände eintreten können.

Beispiele für Verklemmung:
  * Ein Algorithmus ist z.B. verklemmnt, wenn zum Beispiel die Annahme verletzt wird, dass keine Nachrichten verloren gehen. In diesem Fall wartet ein Kind Knoten auf die I-Nachricht von einem seiner Nachbarn und sendet somit nie sein Echo zurück. Formal gesehen ist der Algorithmus terminiert, also keine Nachrichten in den Kommunikationskanälen und kein Knoten führt mehr eine Aktion aus - trotzdem ist Zielzustand nicht erreicht.
  * ein Knoten wartet auf Bestätigung von einem anderen Knoten und blockiert dabei. Der andere Knoten wartet ebenso und blockiert. Abhilfe schafft hierbei, wenn immer auf eintreffende Nachrichten reagiert wird.

Bei einem Deadlock terminiert ein Algorithmus ohne Korrektheit.

Flooding und Echo sind unter den getroffenen Annahmen verklemmungsfrei, da der Initiator ohne vorheriges Warten startet und beim Echo nur entlang des (zyklenfreien) Spannbaums gewartet wird.

* Starvation-Freeness (kein Verhungern): Das Problem ist, dass Terminierung verhindert wird obwohl kein Deadlock vorliegt. Ein Beispiel für Starvation ist ein Knoten der auf bestimmte Resourcen nicht zugreifen kann, weil andere immer höher priorisiert werden.

* Fairness: Ein verteilter Algorithmus ist fair, wenn kein Knoten dauerhaft gegenüber anderen benachteiligt wird, d.h. jeder Knoten, der eine Aktion ausführen möchte, kommt in gerechter Reihenfolge (z.B. in der Reihenfolge der Anfragen) an die Reihe. Beispiel Round Robin bei Prozessscheduling ist fair, reine Prioritätsbasierte Verfahren unfair.

## 3.
Angenommen Sie müssten auf einem einzelnen Rechner N Knoten simulieren, die
miteinander Nachrichten austauschen. Wie würden Sie dies machen? 

das lässt sich mit dem Erstellen von mehreren Prozessen machen die unabhängig parallel laufen und IPC nur über UDP Sockets machen und keinen gemeinsamen Speicher nutzen.  

## 4.
Wie/Wo würden Sie in diesem Fall die Latenz der Nachrichten simulieren?

Die Latenz lässt sich prinzipiell an 2 Stellen simulieren: beim Nachrichtenempfang und beim Versneden einer Nachricht einen randomisierten Sleep Timer ausführen und in einem separaten Thread um den Knoten nicht zu blockieren. Die Zufallszahlen können in einer bestimmten Range [Verzögerung_min, Verzögerung_max] sein. Der Timer ist pro Nachricht individuell.

Zusätzlich gilt: Zufällige Verzögerungen können die Reihenfolge der Nachrichten pro Kanal vertauschen. Damit wird die FIFO-Annahme von Folie 4 verletzt. Für Flooding und Echo ist das unkritisch.

## 5.
Geben Sie den in der Vorlesung vorgestellten Flooding-Algorithmus als Pseudo-Code
wieder.

```pseudo
// Initiator Knoten erhält Start von Controller
if (msg_type == "Start"){
    set_informed=true;
    send I-msg to neighbors;
}

// Knoten empfängt I-msg von N
if (msg_type == "I-msg"){
    if set_informed=false:
        set_informed=true;
        send(I-msg to neighbors ecept N);
}
```


## 6.
Geben Sie den in der Vorlesung vorgestellten Echo-Algorithmus als Pseudo-Code
wieder. 

Frage: woher weiss ein Knoten ob er ein upward node von einem seiner Kinder ist? also ob er auf eine Echo Nachricht warten muss?
wenn er von seinem Kind keine I-msg bekommt.

```pseudo
// Initiator Knoten erhält Start von Controller
if (msg_type == "Start"){
    set_informed=true;
    send I-msg to neighbors;
}

// Knoten empfängt I-msg oder E-msg
if (msg_type == "I-msg" or msg_type == "E-msg"){
    if set_informed=false:
        set_informed=true;
        set_upward_node=absender;
        send(I-msg to neighbors ecept upward_node);
    neigh_inf++;

    if (neigh_inf == neigh_nodes){
        if INITIATOR:
            fertig.
        else:
            send(E-msg to upward_node)
    }
}

```

