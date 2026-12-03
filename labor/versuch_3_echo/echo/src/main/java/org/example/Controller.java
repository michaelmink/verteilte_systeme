

package org.example;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import com.google.gson.Gson;


public class Controller {

    private final Gson gson = new Gson();
    private DatagramSocket socket;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
 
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
        Common.create_processes(graph);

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
        DatagramSocket socket = new DatagramSocket(5005);
        // send start message
        new Controller().send_start(socket, ip_address, port);
        // receiver loop
        new Controller().receiver_loop(socket);
    }

    /** Receiver Loop */
    public void receiver_loop(DatagramSocket socket) throws IOException {
        byte[] buf = new byte[4096];
        // enter while loop
        while (true){
            // receive msg and decode msg_type
            DatagramPacket packet = new DatagramPacket(buf, buf.length);
            socket.receive(packet);
            // Anforderung 9: zufällige Übertragunszeit (Latenz)
            // 0 < w < 100 msec
            long w = ThreadLocalRandom.current().nextLong(1, 100);
            try {
                Thread.sleep(w);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            String json = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
            Common.Message msg = gson.fromJson(json, Common.Message.class);

            switch (msg.type()){
                case "Log" -> System.out.println(msg.txt());
                default -> System.out.println("Unbkannt: " + json);
            }
        }

    }


    /** send message to node */
    public void send_start(DatagramSocket socket, String ip_address, int port) throws SocketException{
        
        // Define Start Message
        Common.Message msg = new Common.Message("Start", 666, 0, "");
        
        try {
            byte[] data = gson.toJson(msg).getBytes(StandardCharsets.UTF_8);
            DatagramPacket p = new DatagramPacket(data, data.length, InetAddress.getByName(ip_address), port);
            socket.send(p);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}