

package org.example;

import java.io.IOException;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.CopyOnWriteArrayList;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;


public class Controller {

    private final Gson gson = new Gson();
    
    // offene SSE-Verbindungen + Backlog für Browser, die später verbinden
    private final List<OutputStream> sseClients = new CopyOnWriteArrayList<>();
    private final List<String> eventBacklog = new CopyOnWriteArrayList<>();
 
    public static void main(String[] args) throws IOException {
        System.out.println("Deployment of Simulation of Distributed Network.");
        Common.GraphData graph = Common.read_network();

        // Knoten ausgeben
        System.out.println("Anzahl Knoten: " + graph.nodes().size());
        for (Common.Node node : graph.nodes()) {
            System.out.println("Knoten " + node.id() + ": " + node.label() + " (" + node.ip() + ":" + node.port() + ")");
        }

        // Kanten ausgeben
        for (Common.Edge edge : graph.edges()) {
            System.out.println("Kante: " + edge.source() + " -> " + edge.target() + " (Gewicht: " + edge.weight() + ")");
        }
        
        // create processes
        Common common = new Common();
        common.create_processes(graph);

        Controller controller = new Controller();
        controller.start_web_server(8080);
        System.out.println("Visualisierung: http://localhost:8080/");

        // Frage nach Initiator Knoten
        Scanner scanner = new Scanner(System.in);
        String ip_address;
        int port;
        System.out.println("Gib den Initiator-Knoten an (IP und Port):");
        System.out.println("IP Address: ");
        ip_address = scanner.next();
        System.out.println("Port: ");
        port = scanner.nextInt();
        scanner.close();
        
        // TODO: 
        // use hard coded values for now
        ip_address = "127.0.0.1";
        port = 5000;

        // create UDP socket
        DatagramSocket socket = new DatagramSocket(graph.controller().port());
        // send start message
        controller.send_start(socket, ip_address, port);
        // receiver loop
        controller.receiver_loop(socket);
    }

    /** Receiver Loop */
    public void receiver_loop(DatagramSocket socket) throws IOException {
        byte[] buf = new byte[4096];
        try (var out = Files.newBufferedWriter(Path.of("events.jsonl"), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)){
            // enter while loop
            while (true){
                // receive msg and decode msg_type
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                socket.receive(packet);

                String json = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                
                JsonObject obj = JsonParser.parseString(json).getAsJsonObject();

                if (obj.has("kind")) {
                    // LogEvent
                    Common.LogEvent log = gson.fromJson(obj, Common.LogEvent.class);
                    // to console
                    System.out.println(log);
                    // to file
                    out.write(json);
                    out.newLine();
                    out.flush();
                    // Browser SSE
                    broadcast_event(json);
                } else if (obj.has("type") && "RESULT".equals(obj.get("type").getAsString())) {
                    Common.Message res = gson.fromJson(obj, Common.Message.class);
                    System.out.println("FINAL RESULT: " + res.value());
                } else {
                    System.out.println("Unbekannte Nachricht: " + json);
                }
            }
        }
    }

    /** HTTP-Server: vis.html, /network (JSON), /events (SSE) */
    void start_web_server(int http_port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(http_port), 0);

        server.createContext("/", exchange -> {
            byte[] body = Files.readAllBytes(Path.of("vis.html"));
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(body); }
        });

        server.createContext("/network", exchange -> {
            byte[] body;
            try (var in = Common.class.getClassLoader().getResourceAsStream("network.json")) {
                body = in.readAllBytes();
            }
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(body); }
        });

        server.createContext("/events", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.sendResponseHeaders(200, 0); // 0 = chunked, Verbindung bleibt offen
            OutputStream os = exchange.getResponseBody();
            // Backlog nachspielen, damit späte Browser den bisherigen Verlauf sehen
            for (String json : eventBacklog) {
                os.write(("data: " + json + "\n\n").getBytes(StandardCharsets.UTF_8));
            }
            os.flush();
            sseClients.add(os);
            // Stream offen lassen – wird in broadcast_event() bei Fehler entfernt
        });

        server.setExecutor(null);
        server.start();
    }

    /** Event an alle verbundenen Browser pushen */
    void broadcast_event(String json) {
        eventBacklog.add(json);
        byte[] frame = ("data: " + json + "\n\n").getBytes(StandardCharsets.UTF_8);
        for (OutputStream os : sseClients) {
            try {
                os.write(frame);
                os.flush();
            } catch (IOException e) {
                sseClients.remove(os); // Browser hat Verbindung geschlossen
            }
        }
    }


    /** send message to node */
    public void send_start(DatagramSocket socket, String ip_address, int port) throws SocketException{
        
        // Define Start Message
        Common.Message msg = new Common.Message("Start", 100, 0, "");
        
        try {
            byte[] data = gson.toJson(msg).getBytes(StandardCharsets.UTF_8);
            DatagramPacket p = new DatagramPacket(data, data.length, InetAddress.getByName(ip_address), port);
            socket.send(p);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}