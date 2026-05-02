import kfupm.clinic.ds.AVLTree;
import org.w3c.dom.Node;
import kfupm.clinic.ds.SinglyLinkedList;
import kfupm.clinic.ds.LinkedQueue;
import kfupm.clinic.ds.LinkedStack;
import kfupm.clinic.ds.HashTable;
import kfupm.clinic.ds.MaxHeap;
public class driver {
    public static void main(String[] args) {
        HashTable<String, Integer> table = new HashTable<>(2);

        table.put("A", 1);
        table.put("B", 2);
        table.put("C", 3);

        System.out.println(table.get("A")); // 1
        System.out.println(table.get("B")); // 2
        System.out.println(table.get("C")); // 3
        System.out.println(table.get("D")); // null
        System.out.println(table.size());   // 3

        table.put("A", 99);
        System.out.println(table.get("A")); // 99
        System.out.println(table.size());   // 3

        System.out.println(table.remove("B")); // 2
        System.out.println(table.get("B"));    // null
        System.out.println(table.size());      // 2
    }
}
