package com.hospital.queue.dsa;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the hand-written MinHeap (no Spring needed). */
class MinHeapTest {

    /** Tiny element type: smaller priority first, then smaller sequence (FIFO). */
    static final class Item {
        final String key;
        int priority;
        final int sequence;

        Item(String key, int priority, int sequence) {
            this.key = key;
            this.priority = priority;
            this.sequence = sequence;
        }
    }

    private MinHeap<Item> heap;

    private static final Comparator<Item> ORDER =
            Comparator.<Item>comparingInt(i -> i.priority).thenComparingInt(i -> i.sequence);

    @BeforeEach
    void setUp() {
        heap = new MinHeap<>(ORDER, i -> i.key);
    }

    /** Verifies the heap property on the raw array and the position map. */
    private void assertValidHeap() {
        List<Item> array = heap.toList();
        for (int i = 1; i < array.size(); i++) {
            assertTrue(ORDER.compare(array.get((i - 1) / 2), array.get(i)) <= 0, "heap property broken at index " + i);
        }
        for (int i = 0; i < array.size(); i++) {
            assertEquals(i, heap.indexOf(array.get(i).key), "position map wrong for " + array.get(i).key);
        }
    }

    @Test
    @DisplayName("1. insert increases size and makes heap non-empty")
    void insertIncreasesSize() {
        assertTrue(heap.isEmpty());
        heap.insert(new Item("A", 3, 1));
        assertEquals(1, heap.size());
        assertFalse(heap.isEmpty());
    }

    @Test
    @DisplayName("2/3. several priorities: peek returns the most urgent")
    void peekReturnsSmallest() {
        heap.insert(new Item("N", 5, 1));
        heap.insert(new Item("U", 3, 2));
        heap.insert(new Item("C", 1, 3));
        heap.insert(new Item("E", 2, 4));
        assertEquals("C", heap.peek().key);
        assertEquals(4, heap.size());
        assertValidHeap();
    }

    @Test
    @DisplayName("4. equal priority keeps first-in-first-out order")
    void equalPriorityIsFifo() {
        for (int i = 0; i < 20; i++) {
            heap.insert(new Item("K" + i, 2, i));
        }
        for (int i = 0; i < 20; i++) {
            assertEquals("K" + i, heap.extractMin().key);
        }
    }

    @Test
    @DisplayName("5. extractMin returns items in ascending order")
    void extractMinReturnsAscending() {
        int[] priorities = {4, 1, 5, 2, 3, 1, 5, 2};
        for (int i = 0; i < priorities.length; i++) {
            heap.insert(new Item("I" + i, priorities[i], i));
        }
        int previous = 0;
        while (!heap.isEmpty()) {
            Item item = heap.extractMin();
            assertTrue(item.priority >= previous);
            previous = item.priority;
            assertValidHeap();
        }
    }

    @Test
    @DisplayName("9. empty heap: peek and extractMin throw")
    void emptyHeapThrows() {
        assertThrows(NoSuchElementException.class, () -> heap.peek());
        assertThrows(NoSuchElementException.class, () -> heap.extractMin());
    }

    @Test
    @DisplayName("10/11. duplicate key and null are rejected")
    void rejectsDuplicateAndNull() {
        heap.insert(new Item("A", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> heap.insert(new Item("A", 2, 2)));
        assertThrows(IllegalArgumentException.class, () -> heap.insert(null));
        assertEquals(1, heap.size());
    }

    @Test
    @DisplayName("7. update moves an element UP when its priority improves")
    void updateMovesUp() {
        for (int i = 0; i < 10; i++) {
            heap.insert(new Item("I" + i, 3, i));
        }
        Item worst = heap.toList().get(9);
        worst.priority = 1;
        int newIndex = heap.update(worst.key);
        assertEquals(0, newIndex);
        assertEquals(worst.key, heap.peek().key);
        assertValidHeap();
    }

    @Test
    @DisplayName("7. update moves an element DOWN when its priority gets worse")
    void updateMovesDown() {
        for (int i = 0; i < 10; i++) {
            heap.insert(new Item("I" + i, 1 + (i % 3), i));
        }
        Item root = heap.peek();
        root.priority = 5;
        heap.update(root.key);
        assertTrue(heap.indexOf(root.key) > 0);
        assertValidHeap();
        Item last = null;
        while (!heap.isEmpty()) {
            last = heap.extractMin();
        }
        assertEquals(root.key, last.key);   // priority 5 is the largest, so it leaves last
    }

    @Test
    @DisplayName("update of an unknown key throws")
    void updateUnknownKeyThrows() {
        assertThrows(NoSuchElementException.class, () -> heap.update("missing"));
    }

    @Test
    @DisplayName("8. removeByKey removes from the middle and keeps the heap valid")
    void removeByKey() {
        for (int i = 0; i < 15; i++) {
            heap.insert(new Item("I" + i, 1 + (i * 7) % 5, i));
        }
        Item removed = heap.removeByKey("I6");
        assertEquals("I6", removed.key);
        assertFalse(heap.contains("I6"));
        assertEquals(14, heap.size());
        assertValidHeap();
        assertNull(heap.removeByKey("I6"));
    }

    @Test
    @DisplayName("drainInOrder returns sorted copy and leaves the heap untouched")
    void drainInOrderIsNonDestructive() {
        Random random = new Random(7);
        for (int i = 0; i < 50; i++) {
            heap.insert(new Item("I" + i, 1 + random.nextInt(5), i));
        }
        List<Item> before = heap.toList();
        List<Item> ordered = heap.drainInOrder();
        assertEquals(50, ordered.size());
        assertEquals(50, heap.size());
        assertEquals(before, heap.toList());
        List<Item> expected = new ArrayList<>(before);
        Collections.sort(expected, ORDER);
        assertEquals(expected, ordered);
    }

    @Test
    @DisplayName("clear empties the heap")
    void clearEmptiesHeap() {
        heap.insert(new Item("A", 1, 1));
        heap.insert(new Item("B", 2, 2));
        heap.clear();
        assertTrue(heap.isEmpty());
        assertEquals(-1, heap.indexOf("A"));
    }

    @Test
    @DisplayName("trace records heapify-up swaps")
    void traceRecordsSwaps() {
        heap.insert(new Item("A", 5, 1));
        heap.insert(new Item("B", 4, 2));
        heap.insert(new Item("C", 1, 3));
        assertTrue(heap.getTrace().stream().anyMatch(line -> line.contains("heapify-up")));
        assertTrue(heap.getTouchedKeys().contains("C"));
    }

    @Test
    @DisplayName("12. large number of elements (100,000) stays correct")
    void largeNumberOfElements() {
        Random random = new Random(42);
        int n = 100_000;
        for (int i = 0; i < n; i++) {
            heap.insert(new Item("L" + i, 1 + random.nextInt(5), i));
        }
        assertEquals(n, heap.size());
        assertValidHeap();
        Item previous = null;
        while (!heap.isEmpty()) {
            Item current = heap.extractMin();
            if (previous != null) {
                assertTrue(ORDER.compare(previous, current) <= 0);
            }
            previous = current;
        }
    }

    @Test
    @DisplayName("random mix of insert / update / remove keeps the heap valid")
    void randomOperationsKeepHeapValid() {
        Random random = new Random(99);
        List<Item> all = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            Item item = new Item("R" + i, 1 + random.nextInt(5), i);
            all.add(item);
            heap.insert(item);
        }
        for (int step = 0; step < 1000; step++) {
            Item item = all.get(random.nextInt(all.size()));
            if (!heap.contains(item.key)) {
                continue;
            }
            if (random.nextBoolean()) {
                item.priority = 1 + random.nextInt(5);
                heap.update(item.key);
            } else if (random.nextInt(4) == 0) {
                heap.removeByKey(item.key);
            }
        }
        assertValidHeap();
    }
}
