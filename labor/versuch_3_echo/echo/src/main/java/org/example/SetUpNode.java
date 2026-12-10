package org.example;

import com.google.gson.Gson;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.ArrayList;
import java.util.List;

import org.example.Common.Address;
import org.example.Common.LogEvent;


public class SetUpNode {

    private final Gson gson = new Gson();
    private DatagramSocket socket;
    public NodeState node_state;
    private int my_node_id;
    private Common.Address my_node_addr;
    private Common.Address controller_addr;
    private List<Common.Address> my_neighbor_nodes;
    

    // Constructor
    SetUpNode(int my_node_id, Common.Address my_node_addr, int my_storage, Common.Address controller_addr, List<Common.Address> my_neighbor_nodes){
        this.my_node_id = my_node_id;
        this.my_node_addr = my_node_addr;
        this.controller_addr = controller_addr;
        this.my_neighbor_nodes = my_neighbor_nodes;
        node_state = new NodeState(false, my_storage, my_node_id);
    }

    public static void main(String[] args) throws IOException{
        Integer my_node_id = Integer.parseInt(args[0]);
        Common.Address my_node_addr = Common.Address.parse(args[1]);
        int my_storage = Integer.parseInt(args[2]);
        Common.Address controller_addr = Common.Address.parse(args[3]);
        List<Common.Address> my_neighbor_nodes = new ArrayList<>();
        for (int i=4; i<args.length; i++){
            my_neighbor_nodes.add(Common.Address.parse(args[i]));
        }

        SetUpNode node = new SetUpNode(my_node_id, my_node_addr, my_storage, controller_addr, my_neighbor_nodes);
        node.run();
    }

    public void run() throws IOException
    {
        String log_prefix = "[" + my_node_id + "] -> ";
        
        // print my parameters
        System.out.println(log_prefix + "NodeId: " + my_node_id + " (" + my_node_addr.ip() + ":" + my_node_addr.port() + ")");
        System.out.println(log_prefix + "Neighbor Nodes: " + my_neighbor_nodes.stream().map(Common.Address::port).toList());

        // create UDP socket
        socket = new DatagramSocket(my_node_addr.port());
        System.out.println(log_prefix + " lausche auf UDP-Port " + my_node_addr.port());
        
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
                case "I" -> handleIE(msg);
                case "E" -> handleIE(msg);
                case "Start" -> handleStart(msg);
                default -> System.out.println("Unbkannt: " + json);
            }
        }
    }

    /** receive messages of type I and E*/
    void handleIE(Common.Message msg){
        // recv event
        send_log("RECV", msg.sender_addr(), my_node_addr, msg.type(), msg.value());
        
        // set upward_node (if not informed)
        if (node_state.get_informed() == false){
            node_state.set_upward_node_addr(msg.sender_addr());
            send_log("STATE", my_node_addr, null, "", 0);
        }

        // state event: incr neigh_informed
        node_state.neigh_informed_incr();
        send_log("STATE", my_node_addr, null, "", 0);
        
        // state event: add storage from echo sender
        if (msg.type().equals("E")){
            node_state.add_to_storage(msg.value());
            send_log("STATE", my_node_addr, null, "", 0);
        }

        // state event: merge top5 from echo sender
        if (msg.type().equals("E")){
            node_state.merge_top5(msg.top5());
            send_log("STATE", my_node_addr, null, "", 0);
        }

        // decide if echo can be sent back to upward_node
        if (node_state.get_neigh_informed() == my_neighbor_nodes.size()){
            if (node_state.is_initiator()){
                Common.Message echo_msg = new Common.Message("RESULT", my_node_addr, node_state.get_storage_sum(), null, node_state.get_top5());
                send(echo_msg, controller_addr);
                send_log("SEND", my_node_addr, controller_addr, "RESULT", echo_msg.value());
            }
            else {
                Common.Message echo_msg = new Common.Message("E", my_node_addr, node_state.get_storage_sum(), null, node_state.get_top5());
                send(echo_msg, node_state.get_upward_node_addr());
                send_log("SEND", my_node_addr, node_state.get_upward_node_addr(), "E", echo_msg.value());
            }
        }

        // skip if node is already informed
        if (node_state.get_informed()){
            return;
        }

        // update state
        node_state.set_informed(true);
        send_log("STATE", my_node_addr, null, "", 0);

        // forward I message
        Common.Message outgoing_msg = new Common.Message("I", my_node_addr, 0, null, null);
        broadcast_msg(outgoing_msg, msg.sender_addr());
    }


    /** handle start messages */
    void handleStart(Common.Message incoming_msg){
        // send log to controller
        send_log("RECV", incoming_msg.sender_addr(), my_node_addr, "Start", 0);
        // update state
        node_state.set_as_initiator();
        node_state.set_informed(true);
        send_log("STATE", my_node_addr, null, "", 0);

        // forward I message
        Common.Message outgoing_msg = new Common.Message("I", my_node_addr, 0, null, null);
        broadcast_msg(outgoing_msg, incoming_msg.sender_addr());
    }

    /** send message to node */
    void send(Common.Message msg, Common.Address target_addr){
        try {
            byte[] data = gson.toJson(msg).getBytes(StandardCharsets.UTF_8);
            DatagramPacket p = new DatagramPacket(data, data.length, InetAddress.getByName(target_addr.ip()), target_addr.port());
            socket.send(p);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** send message to node */
    void send(Common.LogEvent msg, Common.Address target){
        try {
            byte[] data = gson.toJson(msg).getBytes(StandardCharsets.UTF_8);
            DatagramPacket p = new DatagramPacket(data, data.length, InetAddress.getByName(target.ip()), target.port());
            socket.send(p);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    /** Node should broadcast messages except original sender and upward_node*/
    void broadcast_msg(Common.Message msg, Common.Address sender_addr){
        for (Common.Address node_addr : my_neighbor_nodes){
            if (node_addr.ip().equals(sender_addr.ip()) && node_addr.port() == sender_addr.port()){
                continue;
            }
            if (node_state.has_upward_node_addr()){
                if (node_addr.ip().equals(node_state.get_upward_node_addr().ip()) && node_addr.port() == node_state.get_upward_node_addr().port()){
                    continue;
                }
            }
            send(msg, node_addr);
            send_log("SEND", my_node_addr, node_addr, msg.type(), msg.value());
        }
    }

    /** Node send Log to Controller Node
     * mit Zeitstempel, Start-IP/Port, Ziel IP/Port, Typ der Nachricht (I oder E), ggf. Inhalte (nur E: Teilsumme)
     * */
    void send_log(String kind, Common.Address from, Common.Address to, String msg_type, int msg_value){
        
        Common.LogEvent log = new Common.LogEvent(
            my_node_id,
            System.currentTimeMillis(),
            kind,
            from,
            to,
            msg_type,
            msg_value,
            node_state.get_informed(), 
            node_state.get_storage(), 
            node_state.get_neigh_informed(), 
            node_state.get_upward_node_addr(), 
            node_state.get_storage_sum(),
            node_state.get_top5()
        );
        send(log, controller_addr);
    }
}
