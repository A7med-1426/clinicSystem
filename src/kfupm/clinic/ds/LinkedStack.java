package kfupm.clinic.ds;

/** Students implement. */
public class LinkedStack<T> {
    private class StackNode<T> {
        private T data;
        private StackNode<T> next;

        public StackNode() {
            this(null,null);
        }

        public StackNode(T e) {
            this(e,null);
        }

        public StackNode(T e,StackNode<T> p) {
            data = e; next = p;
        }
    }
    private StackNode<T> top;



    public void push(T item) {
        StackNode<T> node = new StackNode<>(item);
        if(isEmpty())
            top = node;
        else{
            node.next=top;
            top=node;
        }
    }
    public T pop() {
        if(isEmpty())
            return null;
        else{
            T e =top.data;
            top=top.next;
            return e;
        }
    }
    public T peek() {
        if (isEmpty())
            return null;
        return top.data;
    }
    public boolean isEmpty() {
        return top==null;
    }
}