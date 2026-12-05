package org.example;

import java.util.concurrent.ThreadLocalRandom;

public class NodeState {
    private int storage;
    private boolean informed;
    private int neigh_informed;
    private Common.Node upward_node;

    NodeState(boolean informed){
        this.storage = ThreadLocalRandom.current().nextInt(1, 101); // 1..100 inklusive
        this.informed = informed;
        this.neigh_informed = 0;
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
    void set_upward_node(Common.Node node){
        upward_node = node;
    }
    Common.Node get_upward_node(){
        return upward_node;
    }
}
