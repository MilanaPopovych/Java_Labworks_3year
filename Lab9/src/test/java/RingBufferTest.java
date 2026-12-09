import lab9.task2.RingBuffer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class RingBufferTest {

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void testRingWrapAroundAndBlocking() throws InterruptedException {
        RingBuffer<Integer> buffer = new RingBuffer<>(3);
        // заповнення буфера
        buffer.put(10);
        buffer.put(20);
        buffer.put(30);
        // перевірка блокування при спробі запису в повний буфер
        Thread blockedProducer = new Thread(() -> {
            try {
                buffer.put(40);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        blockedProducer.start();
        Thread.sleep(50);
        assertEquals(Thread.State.WAITING, blockedProducer.getState());
        // вичитування елементів - місце звільняється, потік-виробник розблоковується
        assertEquals(10, buffer.take());
        blockedProducer.join(1000);
        assertFalse(blockedProducer.isAlive());

        assertEquals(20, buffer.take());
        assertEquals(30, buffer.take());
        assertEquals(40, buffer.take());
    }
    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void testMultiThreadedProducerConsumerPipeline() throws InterruptedException {
        RingBuffer<String> buf1 = new RingBuffer<>(10);
        RingBuffer<String> buf2 = new RingBuffer<>(10);
        for (int i = 1; i <= 5; i++) {
            final int id = i;
            Thread p = new Thread(() -> {
                int count = 0;
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        buf1.put("P" + id + "-" + (++count));
                    }
                } catch (InterruptedException ignored) {}
            });
            p.setDaemon(true);
            p.start();
        }
        for (int i = 1; i <= 2; i++) {
            final int id = i;
            Thread t = new Thread(() -> {
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        buf2.put("T" + id + ":" + buf1.take());
                    }
                } catch (InterruptedException ignored) {}
            });
            t.setDaemon(true);
            t.start();
        }
        Set<String> received = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            String msg = buf2.take();
            assertNotNull(msg);
            assertTrue(msg.startsWith("T"));
            received.add(msg);
        }
        assertEquals(100, received.size(), "Усі 100 отриманих повідомлень мають бути унікальними");
    }
}
