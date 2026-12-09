package lab9.task2;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class RingBuffer<T> {

    private static class Node<E> {
        E value;
        Node<E> next;
    }

    private Node<T> head; // головний індекс/вказівник (для читання)
    private Node<T> tail; // кінцевий індекс/вказівник (для запису)

    private final Lock lock = new ReentrantLock();
    private final Condition notEmpty = lock.newCondition();
    private final Condition notFull = lock.newCondition();

    public RingBuffer(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Місткість буфера має бути більшою за 0");
        }
        // cтворюємо кільце з (capacity + 1) вузлів, щоб відрізняти
        // стан порожнього буфера (head == tail) від повного (tail.next == head)
        Node<T> first = new Node<>();
        Node<T> current = first;
        for (int i = 0; i < capacity; i++) {
            current.next = new Node<>();
            current = current.next;
        }
        current.next = first; // замикаємо список у кільце

        this.head = first;
        this.tail = first;
    }

    public void put(T item) throws InterruptedException {
        lock.lock();
        try {
            // якщо буфер повний (наступний після кінцевого вказує на головний) — чекаємо
            while (tail.next == head) {
                notFull.await();
            }
            tail.value = item;
            tail = tail.next; // збільшуємо кінцевий індекс із переходом по кільцю
            notEmpty.signal();
        } finally {
            lock.unlock();
        }
    }

    public T take() throws InterruptedException {
        lock.lock();
        try {
            // якщо головний елемент співпадає із кінцевим — буфер порожній, чекаємо
            while (head == tail) {
                notEmpty.await();
            }
            T item = head.value;
            head.value = null; // допомагаємо Garbage Collector
            head = head.next;  // збільшуємо головний індекс із переходом по кільцю
            notFull.signal();
            return item;
        } finally {
            lock.unlock();
        }
    }
}