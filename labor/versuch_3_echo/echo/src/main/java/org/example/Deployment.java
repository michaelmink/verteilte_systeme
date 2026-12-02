

package org.example;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.List;

import org.example.Common.Edge;

import java.nio.charset.StandardCharsets;

public class Deployment {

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
    }


}