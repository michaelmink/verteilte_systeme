package org.example;

import com.google.gson.Gson;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.ArrayList;
import java.util.List;

import org.example.Common.LogEvent;


public class SetUpNode {

    private final Gson gson = new Gson();
    private DatagramSocket socket;
    private Common.GraphData graph;
    private Common.Node my_node;
    private List<Common.Node> my_neighbor_nodes = new ArrayList<>();
    private List<Common.Edge> my_edges = new ArrayList<>();
    public NodeState node_state = new NodeState(false);
    private Common.Node controller_node = new Common.Node(100, "ControllerNode", "127.0.0.1", 5005);

    // Constructor
    SetUpNode(Integer node_id){
        // read network.json and lookup ip, port and neighbor nodes/edges
        // Assumption: edges are unidirectional but are always defined as two opposite edges yielding both direction
        this.graph = Common.read_network();
        this.my_node = get_node_from_id(node_id);
        for (Common.Edge edge : graph.edges()){
            if (edge.source() == node_id){
                this.my_edges.add(edge);
                this.my_neighbor_nodes.add(get_node_from_id(edge.target()));
            }
        }
    }

    public Common.Node get_node_from_id(Integer node_id){
        for (Common.Node node : this.graph.nodes()){
            if (node.id() == node_id){
                return node;
            }
        }
        System.out.println("Node " + node_id + " could not be found.");
        return null;
    }

    public static void main(String[] args) throws IOException{
        Integer node_id = Integer.parseInt(args[0]);
        SetUpNode node = new SetUpNode(node_id);
        node.run();
    }

    public void run() throws IOException
    {
        String log_prefix = "[" + my_node.id() + "] -> ";
        
        // print my parameters
        System.out.println(log_prefix + "NodeId: " + my_node.id() + " (" + my_node.ip() + ":" + my_node.port() + ")");
        System.out.println(log_prefix + "Neighbor Nodes: " + my_neighbor_nodes.stream().map(Common.Node::id).toList());
        System.out.println(log_prefix + "Edges: " + my_edges);

        // create UDP socket
        socket = new DatagramSocket(my_node.port());
        System.out.println(log_prefix + " lausche auf UDP-Port " + my_node.port());
        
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
                case "I" -> handleExplorer(msg);
                case "E" -> handleEcho(msg);
                case "Start" -> handleStart(msg);
                case "Result" -> handleResult(msg);
                default -> System.out.println("Unbkannt: " + json);
            }
        }
    }

    /** receive messages of type I*/
    void handleExplorer(Common.Message msg){
        // recv event
        send(new LogEvent(my_node.id(), System.currentTimeMillis(), "RECV", msg.sender(), my_node.id(), "I", 0, node_state.get_informed(), node_state.get_storage(), node_state.get_neigh_informed(), node_state.get_upward_node()), controller_node);
        
        // set upward_node (if neigh_informed = 0)
        if (node_state.get_neigh_informed() == 0){
            node_state.set_upward_node(get_node_from_id(msg.sender()));
            send(new LogEvent(my_node.id(), System.currentTimeMillis(), "STATE", -1, my_node.id(), "", 0, node_state.get_informed(), node_state.get_storage(), node_state.get_neigh_informed(), node_state.get_upward_node()), controller_node);
        }

        // state event: incr neigh_informed
        node_state.neigh_informed_incr();
        send(new LogEvent(my_node.id(), System.currentTimeMillis(), "STATE", -1, my_node.id(), "", 0, node_state.get_informed(), node_state.get_storage(), node_state.get_neigh_informed(), node_state.get_upward_node()), controller_node);

        // decide if echo can be sent back to upward_node
        if (node_state.get_neigh_informed() == my_neighbor_nodes.size()){
            Common.Message echo_msg = new Common.Message("E", my_node.id(), 0, null);
            send(echo_msg, node_state.get_upward_node());
        }

        // skip if node is already informed
        if (node_state.get_informed()){
            return;
        }

        // update state
        node_state.set_informed(true);
        send(new LogEvent(my_node.id(), System.currentTimeMillis(), "STATE", -1, my_node.id(), "", 0, node_state.get_informed(), node_state.get_storage(), node_state.get_neigh_informed(), node_state.get_upward_node()), controller_node);
        // forward I message
        Common.Message outgoing_msg = new Common.Message("I", my_node.id(), 0, null);
        broadcast_msg(outgoing_msg);
    }

    /** Node should receive messages */
    void handleEcho(Common.Message msg){
        send(new LogEvent(my_node.id(), System.currentTimeMillis(), "RECV", msg.sender(), my_node.id(), "E", 0, node_state.get_informed(), node_state.get_storage(), node_state.get_neigh_informed(), node_state.get_upward_node()), controller_node);
        
    }

    /** handle start messages */
    void handleStart(Common.Message incoming_msg){
        // send log to controller
        send(new LogEvent(my_node.id(), System.currentTimeMillis(), "RECV", incoming_msg.sender(), my_node.id(), "Start", 0, node_state.get_informed(), node_state.get_storage(), node_state.get_neigh_informed(), node_state.get_upward_node()), controller_node);

        // update state
        node_state.set_informed(true);
        send(new LogEvent(my_node.id(), System.currentTimeMillis(), "STATE", -1, my_node.id(), "", 0, node_state.get_informed(), node_state.get_storage(), node_state.get_neigh_informed(), node_state.get_upward_node()), controller_node);
        
        // forward I message
        Common.Message outgoing_msg = new Common.Message("I", my_node.id(), 0, null);
        broadcast_msg(outgoing_msg);
    }

    /** Node should receive messages */
    void handleResult(Common.Message msg){

        
    }

    /** send message to node */
    void send(Common.Message msg, Common.Node target){
        try {
            byte[] data = gson.toJson(msg).getBytes(StandardCharsets.UTF_8);
            DatagramPacket p = new DatagramPacket(data, data.length, InetAddress.getByName(target.ip()), target.port());
            socket.send(p);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** send message to node */
    void send(Common.LogEvent msg, Common.Node target){
        try {
            byte[] data = gson.toJson(msg).getBytes(StandardCharsets.UTF_8);
            DatagramPacket p = new DatagramPacket(data, data.length, InetAddress.getByName(target.ip()), target.port());
            socket.send(p);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Node should broadcast messages */
    void broadcast_msg(Common.Message msg){
        for (Common.Node node : my_neighbor_nodes){
            send(msg, node);
            send(new LogEvent(my_node.id(), System.currentTimeMillis(), "SEND", my_node.id(), node.id(), msg.type(), 0, node_state.get_informed(), node_state.get_storage(), node_state.get_neigh_informed(), node_state.get_upward_node()), controller_node);
        }
    }

    /** Node should broadcast messages except original sender*/
    void broadcast_msg(Common.Message msg, int sender){
        for (Common.Node node : my_neighbor_nodes){
            if (sender == node.id()){
                continue;
            }
            send(msg, node);
        }
    }

    /** Node send Log to Controller Node
     * mit Zeitstempel, Start-IP/Port, Ziel IP/Port, Typ der Nachricht (I oder E), ggf. Inhalte (nur E: Teilsumme)
     * */
    void send_log(NodeState node_state){
        String txt = "[" + System.currentTimeMillis() + "] Node " + my_node.id() + ": " + node_state;
        Common.Message msg = new Common.Message("Log", my_node.id(), 0, txt);
        send(msg, controller_node);
    }
}
