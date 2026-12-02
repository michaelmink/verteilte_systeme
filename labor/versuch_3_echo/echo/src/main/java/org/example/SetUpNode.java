package org.example;

import java.util.ArrayList;
import java.util.List;

import org.example.Common.Edge;
import org.example.Common.GraphData;

public class SetUpNode {

    private Common.GraphData graph;
    private Common.Node my_node;
    private List<Common.Node> my_neighbor_nodes = new ArrayList<>();
    private List<Common.Edge> my_edges = new ArrayList<>();

    // Constructor
    SetUpNode(Integer node_id){
        // read network.json and lookup ip, port and neighbor nodes/edges        
        this.graph = Common.read_network();
        this.my_node = get_node_from_id(node_id);
        for (Common.Edge edge : graph.edges()){
            if (edge.source() == node_id){
                this.my_edges.add(edge);
                this.my_neighbor_nodes.add(get_node_from_id(edge.target()));
            }
            if (edge.target() == node_id){
                this.my_edges.add(edge);
                this.my_neighbor_nodes.add(get_node_from_id(edge.source()));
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

    public static void main(String[] args){
        Integer node_id = Integer.parseInt(args[0]);
        SetUpNode setup_my_node = new SetUpNode(node_id);
        String log_prefix = "[" + node_id + "] -> ";
        
        // print my parameters
        System.out.println(log_prefix + "NodeId: " + setup_my_node.my_node.id() + " (" + setup_my_node.my_node.ip() + ":" + setup_my_node.my_node.port() + ")");
        System.out.println(log_prefix + "Neighbor Nodes: " + setup_my_node.my_neighbor_nodes.stream().map(Common.Node::id).toList());
        System.out.println(log_prefix + "Edges: " + setup_my_node.my_edges);


        
    }

    /** Node should receive messages */
    void receive_msg(){
        // Anforderung 9: zufällige Übertragunszeit (Latenz)
        // 0 < w < 100 msec

    }

    /** Node should broadcast messages */
    void broadcast_msg(){

    }

    /** Node send Log to Controller Node
     * mit Zeitstempel, Start-IP/Port, Ziel IP/Port, Typ der Nachricht (I oder E), ggf. Inhalte (nur E: Teilsumme)
     * */
    void send_log(){

    }
}
