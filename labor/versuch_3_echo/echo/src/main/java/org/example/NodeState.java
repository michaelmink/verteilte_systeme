package org.example;


public class NodeState {
    private int storage;
    private int storage_sum;
    private boolean informed;
    private int neigh_informed;
    private Common.Address upward_node_addr;
    private boolean is_initiator;

    NodeState(boolean informed, int storage){
        this.storage_sum = storage;
        this.informed = informed;
        this.neigh_informed = 0;
        this.is_initiator = false;
    }
    void add_to_storage(int n){
        this.storage_sum += n;
    }
    int get_storage_sum(){
        return this.storage_sum;
    }
    boolean is_initiator(){
        return this.is_initiator;
    }
    void set_as_initiator(){
        this.is_initiator=true;
    }
    int get_storage(){
        return this.storage;
    }
    void set_informed(boolean update){
        this.informed = update;
    }
    boolean get_informed(){
        return this.informed;
    }
    int get_neigh_informed(){
        return this.neigh_informed;
    }
    void neigh_informed_incr(){
        this.neigh_informed++;
    }
    void set_upward_node_addr(Common.Address addr){
        upward_node_addr = addr;
    }
    Common.Address get_upward_node_addr(){
        return upward_node_addr;
    }
    boolean has_upward_node_addr(){
        return upward_node_addr != null;
    }
}
