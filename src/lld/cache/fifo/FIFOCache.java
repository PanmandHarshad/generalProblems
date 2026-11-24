package lld.cache.fifo;

import java.util.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class FIFOCache<K, V> implements Cache<K, V> {

    private final int capacity;

    private final Map<K, V> map;
    private final Queue<K> insertionOrder;

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final Lock readLock = lock.readLock();
    private final Lock writeLock = lock.writeLock();

    public FIFOCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0");
        }
        this.capacity = capacity;
        this.map = new HashMap<>(capacity);
        this.insertionOrder = new ArrayDeque<>(capacity);
    }

    @Override
    public V get(K key) {
        readLock.lock();
        try {
            return map.get(key);
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public void put(K key, V value) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(value);

        writeLock.lock();
        try {


            if (map.containsKey(key)) {
                map.put(key, value);
            } else {
                if (map.size() == capacity) {
                    K remove = insertionOrder.remove();
                    map.remove(remove);
                }
                map.put(key, value);
                insertionOrder.offer(key);
            }
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public void remove(K key) {
        writeLock.lock();
        try {
            map.remove(key);
            insertionOrder.remove(key);
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public int size() {
        readLock.lock();
        try {
            return map.size();
        } finally {
            readLock.unlock();
        }
    }
}