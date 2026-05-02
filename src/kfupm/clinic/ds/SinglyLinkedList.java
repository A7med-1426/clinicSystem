package kfupm.clinic.ds;

import java.util.ArrayList;
import java.util.List;

/** Students implement. */
public class SinglyLinkedList<T> {
    private class Snode<T> {
        private T data;
        private Snode<T> next;

        public Snode() {
            this(null,null);
        }

        public Snode(T e) {
            this(e,null);
        }

        public Snode(T e,Snode<T> ptr) {
            data = e; next = ptr;
        }
    }
   private Snode<T> head,tail;
    public SinglyLinkedList(){
        head=null;
        tail=null;
    }
    public boolean isEmpty() {
        return head == null;
    }
    public void addLast(T item) {
        Snode<T> node = new Snode<>(item);
        if (isEmpty()){
            head=node;
            tail=node;
        }
        else{
            tail.next=node;
            tail=node;
        }


    }
    public List<T> toList() {
        List<T> list = new ArrayList<>();
        Snode<T> e = head;
        while(e !=null){
            list.add(e.data);
            e=e.next;
        }
        return list;
    }
}