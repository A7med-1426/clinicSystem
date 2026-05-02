package kfupm.clinic.ds;

import java.util.ArrayList;
import java.util.List;

/** Students implement. */
public class LinkedQueue<T> {
    private class Queuenode<T> {
        private T data;
        private Queuenode<T> next;

        public Queuenode() {
            this(null,null);
        }

        public Queuenode(T e) {
            this(e,null);
        }

        public Queuenode(T e, Queuenode<T> p) {
            data = e; next = p;
        }
    }
   private Queuenode<T> front,rear;
    public void enqueue(T item) {
        Queuenode<T> node = new Queuenode<>(item);
        if(isEmpty()) {
            front = node;
            rear = node;
        }
        else{
            rear.next=node;
            rear=node;
        }

    }
    public T dequeue() {

        if(isEmpty()) {
            return null;
        }
        T e = front.data;
         if(front==rear){
            front=null;
            rear=null;
            return e;
        }
        front=front.next;
        return e;
    }
    public boolean isEmpty() {
        return front ==null;
    }

    /** Non-destructive view for printing. */
    public List<T> toList() {
        List<T> list = new ArrayList<>();
        Queuenode<T> node=front;
        while(node !=null){
            list.add(node.data);
            node=node.next;
        }
        return list;
    }
}