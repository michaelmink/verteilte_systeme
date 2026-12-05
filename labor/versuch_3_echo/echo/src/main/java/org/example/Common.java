package org.example;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class Common {

    // Message Definition
    record Message(String type, int sender, long value, String txt) {}   // type: "I" (Explorer) oder "E" (Echo)

    // Log Event
    // kind: "SEND", "RECV", "STATE"
    record LogEvent(int node_id, long ts, String kind, int from, int to, String msgType, long value, boolean informed, int storage, int neigh_informed, Common.Node upward_node) {}

    // 1. Die Baupläne exakt passend zu deiner network.json
    public record Node(int id, String label, String ip, int port) {}
    record Edge(int source, int target, int weight) {}
    record GraphData(List<Node> nodes, List<Edge> edges) {}

    /**
     * Read Network Definition as per network.json
     * */
    public static GraphData read_network(){
        Gson gson = new Gson();

        // 3. Datei sauber aus src/main/resources laden
        InputStream inputStream = Common.class.getClassLoader().getResourceAsStream("network.json");

        if (inputStream == null) {
            System.err.println("Fehler: network.json wurde im resources-Ordner nicht gefunden!");
            return null;
        }

        try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
            // JSON in Java-Objekt umwandeln
            GraphData graph = gson.fromJson(reader, GraphData.class);

            // Check Anforderung 2: Kantenanzahl >=2N & <3N, [2N, 3N[
            if (graph.edges().size() >= 2*graph.nodes().size() && graph.edges().size() < 3*graph.nodes().size()){

            }
            else {
                System.out.println("WARNING: Anforderung 2 nicht erfuellt.");
            }


            return graph;

        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Create Process for Each Node with Dedicated Arguments
     * */
    public static void create_processes(GraphData graph) throws IOException {
        System.out.println("Creating Processes ...");
        List<Process> processes = new ArrayList<>();

        for (Node node : graph.nodes()){
            // create process for each node with Java ProcessBuilder
            ProcessBuilder pb = new ProcessBuilder("bash", "src/main/resources/start_node.sh", Integer.toString(node.id()), node.ip());
            pb.inheritIO(); // Optional: Leitet den ping-Output direkt in die IntelliJ-Konsole um
            processes.add(pb.start());

        }


    }
}
