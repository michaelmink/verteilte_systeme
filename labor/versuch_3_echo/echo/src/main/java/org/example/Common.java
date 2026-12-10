package org.example;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;


public class Common {

    // Address Definition
    record Address(String ip, int port) {
        static Address parse(String str){
            String[] p = str.split(":");
            return new Address(p[0], Integer.parseInt(p[1]));
        }
    }

    // Storage key:value
    record StorageKey(Integer storage, Integer node_id){};

    // Message Definition
    record Message(String type, Common.Address sender_addr, int value, String txt, Vector<StorageKey> top5) {}   // type: "I" (Explorer) oder "E" (Echo)

    // Log Event
    // kind: "SEND", "RECV", "STATE"
    record LogEvent(int node_id, long ts, String kind, Address from, Address to, String msgType, long value, boolean informed, int storage, int neigh_informed, Address upward_node, int storage_sum, Vector<StorageKey> top5) {}

    // Definitions in mynet.json
    public record Node(int id, String label, String ip, int port, int storage) {}
    record Edge(int source, int target, int weight) {}
    record GraphData(Node controller, List<Node> nodes, List<Edge> edges) {}

    /**
     * Read Network Definition from network.json
     * */
    public static GraphData read_network(){
        Gson gson = new Gson();

        // 3. Datei sauber aus src/main/resources laden
        InputStream inputStream = Common.class.getClassLoader().getResourceAsStream("mynet.json");

        if (inputStream == null) {
            System.err.println("Fehler: mynet.json wurde im resources-Ordner nicht gefunden!");
            return null;
        }

        try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
            // JSON in Java-Objekt umwandeln
            GraphData graph = gson.fromJson(reader, GraphData.class);

            // Check Anforderung 2: Kantenanzahl >=2N & <3N, [2N, 3N[
            if (!(graph.edges().size()/2 >= 2*graph.nodes().size() && graph.edges().size()/2 <= 3*graph.nodes().size())){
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
    public void create_processes(GraphData graph) throws IOException {
        
        List<Process> processes = new ArrayList<>();
        ArrayList<String> cmd;

        System.out.println("Creating Processes ...");

        // Get neighbors and edges for this node
        for (Node node : graph.nodes()){
            cmd = new ArrayList<String>();
            cmd.add("bash");
            cmd.add("src/main/resources/start_node.sh");
            cmd.add(String.valueOf(node.id()));
            cmd.add(node.ip() + ":" + node.port());
            cmd.add(Integer.toString(node.storage()));
            cmd.add(graph.controller().ip() + ":" + graph.controller().port());
            
            for (Edge edge : graph.edges()){
                if (edge.source() == node.id()){
                    cmd.add(get_node_from_id(graph, edge.target()).ip() + ":" + String.valueOf(get_node_from_id(graph, edge.target()).port()));
                }
            }

            // create process for each node with Java ProcessBuilder
            System.out.println("Deployment: " + cmd);
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.inheritIO();
            processes.add(pb.start());
        }
    }

    public Node get_node_from_id(GraphData graph, Integer node_id){
        for (Node node : graph.nodes()){
            if (node.id() == node_id){
                return node;
            }
        }
        System.out.println("Node " + node_id + " could not be found.");
        return null;
    }

    
}
