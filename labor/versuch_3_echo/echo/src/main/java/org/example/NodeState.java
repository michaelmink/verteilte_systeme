package org.example;


import java.util.Collections;
import java.util.Comparator;
import java.util.TreeSet;
import java.util.Vector;
import java.util.stream.Collectors;

import org.example.Common.StorageKey;


public class NodeState {
    private int storage;
    private int storage_sum;
    private boolean informed;
    private int neigh_informed;
    private Common.Address upward_node_addr;
    private boolean is_initiator;
    private Vector<StorageKey> top5;

    NodeState(boolean informed, int storage, int node_id){
        this.storage = storage;
        this.storage_sum = storage;
        this.informed = informed;
        this.neigh_informed = 0;
        this.is_initiator = false;
        this.top5 = new Vector<StorageKey>();
        this.top5.add(new StorageKey(storage, node_id)); // add own storage to top5
    }
    void merge_top5(Vector<StorageKey> other_top5){
        // concat
        Vector<StorageKey> merged = new Vector<>(this.top5);
        if (other_top5 != null) {
            merged.addAll(other_top5);
        }
        // take first 5
        merged.sort(Comparator.comparing(StorageKey::storage).reversed()
                            .thenComparing(StorageKey::node_id));
        // take first 5
        this.top5 = merged.stream().limit(5).collect(Collectors.toCollection(Vector::new));
    }
    Vector<StorageKey> get_top5(){
        return this.top5;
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
