package com.hospital.queue.dsa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.function.Function;

/**
 * A hand-written binary MIN-HEAP stored in a plain array (no java.util.PriorityQueue used).
 *
 * <h2>Heap rules</h2>
 * <ul>
 *   <li><b>Shape:</b> a complete binary tree stored level by level in an array.
 *       For the node at index i: parent = (i-1)/2, left child = 2i+1, right child = 2i+2.</li>
 *   <li><b>Order:</b> every parent is "smaller or equal" (according to the comparator)
 *       than both of its children, so the smallest element is always at index 0 (the root).</li>
 * </ul>
 * In this project "smaller" means "more urgent", so the root is always the most critical patient.
 *
 * <h2>Extra feature: position map</h2>
 * A normal heap cannot find an arbitrary element quickly (that would take O(n)).
 * We therefore keep a HashMap  key -> array index  that is updated on every swap.
 * That makes {@link #update(String)} and {@link #removeByKey(String)} O(log n)
 * instead of O(n) - this is exactly what "change a patient's priority" needs.
 *
 * <h2>Complexity</h2>
 * insert O(log n) | peek O(1) | extractMin O(log n) | update O(log n) | removeByKey O(log n) | space O(n)
 *
 * @param <T> type of the stored element (Patient in this project)
 */
public class MinHeap<T> {

    private static final int DEFAULT_CAPACITY = 16;

    /** The heap itself: a complete binary tree flattened into an array. */
    private Object[] heap;
    /** Number of elements currently stored (array slots 0..size-1 are valid). */
    private int size;

    private final Comparator<? super T> comparator;
    private final Function<? super T, String> keyExtractor;

    /** key -> current array index of that element (kept in sync by swap()). */
    private final Map<String, Integer> positionByKey = new HashMap<>();

    /** Human-readable log of the steps of the LAST mutating operation (used by the visualization). */
    private final List<String> trace = new ArrayList<>();
    /** Keys of elements that moved/were touched by the LAST mutating operation. */
    private final Set<String> touchedKeys = new LinkedHashSet<>();

    public MinHeap(Comparator<? super T> comparator, Function<? super T, String> keyExtractor) {
        if (comparator == null || keyExtractor == null) {
            throw new IllegalArgumentException("comparator and keyExtractor are required");
        }
        this.comparator = comparator;
        this.keyExtractor = keyExtractor;
        this.heap = new Object[DEFAULT_CAPACITY];
    }

    /** Private copy-constructor used by {@link #drainInOrder()}. */
    private MinHeap(MinHeap<T> other) {
        this.comparator = other.comparator;
        this.keyExtractor = other.keyExtractor;
        this.heap = Arrays.copyOf(other.heap, other.heap.length);
        this.size = other.size;
        this.positionByKey.putAll(other.positionByKey);
    }

    // =====================================================================
    //  PUBLIC OPERATIONS
    // =====================================================================

    /**
     * INSERT: put the new element in the first free slot (bottom of the tree)
     * and let it "bubble up" until the heap order is restored.   Time: O(log n)
     */
    public void insert(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Cannot insert null into the heap");
        }
        String key = keyOf(item);
        if (positionByKey.containsKey(key)) {
            throw new IllegalArgumentException("Heap already contains key '" + key + "'");
        }
        startTrace();
        ensureCapacity();
        heap[size] = item;
        positionByKey.put(key, size);
        trace.add("insert(" + key + ") -> placed at the next free slot, index " + size);
        touchedKeys.add(key);
        size++;
        int finalIndex = heapifyUp(size - 1);
        trace.add(key + " settled at index " + finalIndex);
    }

    /** PEEK: look at the most urgent element without removing it.   Time: O(1) */
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("Heap is empty");
        }
        return at(0);
    }

    /**
     * EXTRACT-MIN: remove and return the root (most urgent element).
     * The last element is moved to the root and "sinks down" until order is restored.
     * Time: O(log n)
     */
    public T extractMin() {
        if (isEmpty()) {
            throw new NoSuchElementException("Heap is empty");
        }
        startTrace();
        T root = at(0);
        String rootKey = keyOf(root);
        touchedKeys.add(rootKey);
        trace.add("extractMin() -> root " + rootKey + " removed");
        removeAtIndex(0);
        return root;
    }

    /**
     * UPDATE: call this AFTER the priority of an element inside the heap has been changed.
     * The element is moved up or down from its current position.   Time: O(log n)
     *
     * @return the new array index of the element
     */
    public int update(String key) {
        Integer index = positionByKey.get(key);
        if (index == null) {
            throw new NoSuchElementException("Key '" + key + "' is not in the heap");
        }
        startTrace();
        touchedKeys.add(key);
        trace.add("update(" + key + ") -> priority changed, re-positioning from index " + index);
        int newIndex = heapifyUp(index);
        if (newIndex == index) {
            // did not move up -> maybe it must move down
            newIndex = heapifyDown(index);
        }
        trace.add(key + " settled at index " + newIndex);
        return newIndex;
    }

    /**
     * REMOVE an arbitrary element by key (e.g. a patient leaves the queue).   Time: O(log n)
     *
     * @return the removed element or null when the key is not in the heap
     */
    public T removeByKey(String key) {
        Integer index = positionByKey.get(key);
        if (index == null) {
            return null;
        }
        startTrace();
        T item = at(index);
        touchedKeys.add(key);
        trace.add("remove(" + key + ") from index " + index);
        removeAtIndex(index);
        return item;
    }

    public boolean contains(String key) {
        return positionByKey.containsKey(key);
    }

    /** Current array index of a key, or -1 when absent.   Time: O(1) */
    public int indexOf(String key) {
        Integer index = positionByKey.get(key);
        return index == null ? -1 : index;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    /** Remove everything.   Time: O(n) (to release references) */
    public void clear() {
        Arrays.fill(heap, 0, size, null);
        size = 0;
        positionByKey.clear();
        startTrace();
        trace.add("clear() -> heap is now empty");
    }

    /** The heap array exactly as stored (index 0 = root). Used to draw the tree and the array. */
    @SuppressWarnings("unchecked")
    public List<T> toList() {
        List<T> copy = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            copy.add((T) heap[i]);
        }
        return copy;
    }

    /**
     * All elements in priority order WITHOUT modifying this heap.
     * It works on a COPY of the heap and extracts repeatedly (heap-sort style).
     * Time: O(n log n) - only used to display the whole queue, never to pick the next patient.
     */
    public List<T> drainInOrder() {
        MinHeap<T> copy = new MinHeap<>(this);
        List<T> ordered = new ArrayList<>(size);
        while (!copy.isEmpty()) {
            ordered.add(copy.extractMin());
        }
        return ordered;
    }

    public List<String> getTrace() {
        return Collections.unmodifiableList(new ArrayList<>(trace));
    }

    public List<String> getTouchedKeys() {
        return new ArrayList<>(touchedKeys);
    }

    // =====================================================================
    //  CORE HEAP ALGORITHMS
    // =====================================================================

    /**
     * HEAPIFY-UP (a.k.a. bubble-up / sift-up):
     * while the element is "smaller" than its parent, swap them and move up.
     *
     * @return the final index of the element
     */
    private int heapifyUp(int index) {
        while (index > 0) {
            int parentIndex = (index - 1) / 2;
            if (compare(index, parentIndex) < 0) {
                trace.add("heapify-up: " + keyAt(index) + " (index " + index + ") is more urgent than parent "
                        + keyAt(parentIndex) + " (index " + parentIndex + ") -> swap");
                swap(index, parentIndex);
                index = parentIndex;
            } else {
                break;   // heap order already satisfied
            }
        }
        return index;
    }

    /**
     * HEAPIFY-DOWN (a.k.a. bubble-down / sift-down):
     * while a child is "smaller" than the element, swap with the SMALLER child and move down.
     *
     * @return the final index of the element
     */
    private int heapifyDown(int index) {
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int smallest = index;

            if (left < size && compare(left, smallest) < 0) {
                smallest = left;
            }
            if (right < size && compare(right, smallest) < 0) {
                smallest = right;
            }
            if (smallest == index) {
                break;   // both children are larger -> heap order satisfied
            }
            trace.add("heapify-down: " + keyAt(index) + " (index " + index + ") has a more urgent child "
                    + keyAt(smallest) + " (index " + smallest + ") -> swap");
            swap(index, smallest);
            index = smallest;
        }
        return index;
    }

    /** Removes the element at an arbitrary index and repairs the heap. */
    private void removeAtIndex(int index) {
        int lastIndex = size - 1;
        T removed = at(index);
        positionByKey.remove(keyOf(removed));

        if (index == lastIndex) {
            // removing the last slot needs no repair
            heap[lastIndex] = null;
            size--;
            return;
        }

        // Move the last element into the hole, shrink, then repair in the correct direction.
        T last = at(lastIndex);
        heap[index] = last;
        positionByKey.put(keyOf(last), index);
        heap[lastIndex] = null;
        size--;
        String lastKey = keyOf(last);
        touchedKeys.add(lastKey);
        trace.add("last element " + lastKey + " moved into index " + index + " to fill the gap");

        int newIndex = heapifyUp(index);
        if (newIndex == index) {
            newIndex = heapifyDown(index);
        }
        trace.add(lastKey + " settled at index " + newIndex);
    }

    // =====================================================================
    //  SMALL HELPERS
    // =====================================================================

    private int compare(int i, int j) {
        return comparator.compare(at(i), at(j));
    }

    private void swap(int i, int j) {
        T first = at(i);
        T second = at(j);
        heap[i] = second;
        heap[j] = first;
        // keep the key -> index map in sync
        positionByKey.put(keyOf(second), i);
        positionByKey.put(keyOf(first), j);
        touchedKeys.add(keyOf(first));
        touchedKeys.add(keyOf(second));
    }

    /** Doubles the array when it is full (amortized O(1) per insert). */
    private void ensureCapacity() {
        if (size == heap.length) {
            heap = Arrays.copyOf(heap, heap.length * 2);
        }
    }

    @SuppressWarnings("unchecked")
    private T at(int index) {
        return (T) heap[index];
    }

    private String keyOf(T item) {
        return keyExtractor.apply(item);
    }

    private String keyAt(int index) {
        return keyOf(at(index));
    }

    private void startTrace() {
        trace.clear();
        touchedKeys.clear();
    }
}
