package kfupm.clinic.ds;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * MaxHeap starter.
 *
 * Day-1 safety rule:
 * - Constructors must NEVER throw, so the program can start.
 * - Operations may throw UnsupportedOperationException until students implement them;
 *   the command dispatcher will catch and print [NOT SUPPORTED] instead of crashing.
 */

/**
 * MaxHeap implementation.
 */
public class MaxHeap<T> {
    private T heap[];
    private int capacity;
    private int heapSize;
    protected final Comparator<T> comparator;
    public MaxHeap(Comparator<T> comparator) {
        if (comparator == null) throw new IllegalArgumentException("comparator is null");
        this.comparator = comparator;
        this.capacity = capacity; // Default capacity
        this.heapSize = 0;
        this.heap = (T[]) new Object[capacity + 1];
    }

    public MaxHeap(int capacity, Comparator<T> comparator) {
        if (comparator == null) throw new IllegalArgumentException("comparator is null");
        this.comparator = comparator;
        this.capacity = capacity;
        this.heapSize = 0;
        this.heap = (T[]) new Object[capacity + 1];
    }

    private void buildHeapTopDown() {
        for (int i = 2; i <= heapSize; i++) {
            perUpMax(i);
        }
    }

    private void perUpMax(int idx) {
        while (idx > 1) {
            if (comparator.compare(heap[idx], heap[idx / 2]) > 0) {
                T t = heap[idx / 2];
                heap[idx / 2] = heap[idx];
                heap[idx] = t;
                idx = idx / 2;
            } else {
                break;
            }
        }
    }

    private void perDnMax(int idx) {
        while (2 * idx <= this.heapSize) {
            int node = 2 * idx; // Start with left child

            // 4. Choose the larger child by comparing right child with left child
            if (node + 1 <= this.heapSize && comparator.compare(heap[node + 1], heap[node]) > 0) {
                node++;
            }
            if (comparator.compare(heap[node], heap[idx]) > 0) {
                T temp = heap[idx];
                heap[idx] = heap[node];
                heap[node] = temp;
                idx = node;
            } else {
                break;
            }
        }
    }

    public boolean isFull() {
        return this.heapSize == this.capacity;
    }

    public void push(T item) {
        if (isFull()) return;
        this.heapSize++;
        heap[this.heapSize] = item;
        perUpMax(heapSize);
    }

    public T pop() {
        if (isEmpty()) return null;
        T maxNode = this.heap[1];
        this.heap[1] = this.heap[this.heapSize];

        // 6. Optionally clear the old last slot to help GC
        this.heap[this.heapSize] = null;
        heapSize--;

        if (heapSize > 0) {
            perDnMax(1);
        }
        return maxNode;
    }

    public T peek() {
        if (isEmpty()) return null;
        return this.heap[1];
    }

    public boolean isEmpty() {
        return this.heapSize == 0;
    }

    public List<T> toListSnapshot() {
        List<T> list = new ArrayList<>();
        // Correctly includes the last item
        for (int i = 1; i <= heapSize; i++) {
            list.add(this.heap[i]);
        }
        return list;
    }
}