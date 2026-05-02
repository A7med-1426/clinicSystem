package kfupm.clinic.ds;

import java.util.function.BiConsumer;

public class AVLTree<K extends Comparable<K>, V> {
    public class Node {
        K key;
        V value;
        Node left, right;
        int height;

        Node(K key, V value) {
            this.key = key;
            this.value = value;
            this.height = 0;
        }
    }
    private Node root;

    public AVLTree() {
        this.root = null;
    }

    public boolean isEmpty() {
        return this.root == null;
    }

    private int height(Node n) {
        return n == null ? -1 : n.height;
    }

    private int getBalance(Node n) {
        return n == null ? 0 : height(n.right) - height(n.left);
    }

    private void updateHeight(Node n) {
        if (n != null) {
            n.height = 1 + Math.max(height(n.left), height(n.right));
        }
    }

    private Node rotateRight(Node y) {
        Node x = y.left;
        Node T2 = x.right;
        x.right = y;
        y.left = T2;
        updateHeight(y);
        updateHeight(x);

        return x;
    }

    private Node rotateLeft(Node x) {
        Node y = x.right;
        Node T2 = y.left;
        y.left = x;
        x.right = T2;
        updateHeight(x);
        updateHeight(y);

        return y;
    }

    public void put(K key, V value) {
        root = put(root, key, value);
    }

    private Node put(Node node, K key, V value) {
        if (node == null) return new Node(key, value);

        int cmp = key.compareTo(node.key);
        if (cmp < 0)
            node.left = put(node.left, key, value);
        else if (cmp > 0)
            node.right = put(node.right, key, value);
        else {
            node.value = value;
            return node;
        }

        return rebalance(node);
    }

    private Node rebalance(Node z) {
        updateHeight(z);
        int balance = getBalance(z);
        if (balance < -1) {
            if (getBalance(z.left) > 0) {
                z.left = rotateLeft(z.left); // Left-Right case
            }
            return rotateRight(z);
        }
        if (balance > 1) {
            if (getBalance(z.right) < 0) {
                z.right = rotateRight(z.right); // Right-Left case
            }
            return rotateLeft(z);
        }
        return z;
    }
    public void remove(K key) {
        root = remove(root, key);
    }

    private Node remove(Node node, K key) {
        if (node == null) return null;

        int cmp = key.compareTo(node.key);
        if (cmp < 0)
            node.left = remove(node.left, key);
        else if (cmp > 0)
            node.right = remove(node.right, key);
        else {
            if (node.left == null || node.right == null) {
                node = (node.left == null) ? node.right : node.left;
            } else {
                Node temp = minValueNode(node.right);
                node.key = temp.key;
                node.value = temp.value;
                node.right = remove(node.right, temp.key);
            }
        }

        if (node == null) return null;
        return rebalance(node);
    }

    private Node minValueNode(Node node) {
        Node current = node;
        while (current.left != null) current = current.left;
        return current;
    }
    public void inOrder(BiConsumer<K, V> visitor) {
        inOrder(root,visitor);
    }

    private void inOrder(Node node, BiConsumer<K, V> visitor) {
        if (node == null) return;
        inOrder(node.left,visitor);
        visitor.accept(node.key,node.value);
        inOrder(node.right, visitor);
    }

    public Entry<K, V> minEntry() {
        if (root == null) return null;
        Node min = minValueNode(root);
        return new Entry<>(min.key, min.value);
    }

    public V get(K key) {
        Node p = root;
        while (p != null) {
            int cmp = key.compareTo(p.key);
            if (cmp == 0) return p.value;
            p = (cmp < 0) ? p.left : p.right;
        }
        return null;
    }

    public record Entry<K, V>(K key, V value) { }
}