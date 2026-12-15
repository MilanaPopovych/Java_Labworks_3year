package lab9.task2;

import java.util.concurrent.atomic.AtomicInteger;

public class ProducerConsumerApp {
    public static void main(String[] args) throws InterruptedException {
        final int BUFFER_CAPACITY = 15;
        final int PRODUCERS_COUNT = 5;
        final int TRANSLATORS_COUNT = 2;
        final int MESSAGES_TO_READ = 100;

        RingBuffer<String> firstBuffer = new RingBuffer<>(BUFFER_CAPACITY);
        RingBuffer<String> secondBuffer = new RingBuffer<>(BUFFER_CAPACITY);
        AtomicInteger messageCounter = new AtomicInteger(1);
        // 1. п'ять потоків-виробників (демони)
        for (int i = 1; i <= PRODUCERS_COUNT; i++) {
            final int threadNum = i;
            Thread producer = new Thread(() -> {
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        int msgId = messageCounter.getAndIncrement();
                        String msg = "Потік №" + threadNum + " згенерував повідомлення #" + msgId;
                        firstBuffer.put(msg);
                        Thread.sleep(5); // Невелика затримка для імітації роботи
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "Producer-" + i);
            producer.setDaemon(true);
            producer.start();
        }
        // 2. два потоки-перекладачі (демони); нумерація продовжує номери виробників (№6, №7)
        for (int i = 1; i <= TRANSLATORS_COUNT; i++) {
            final int threadNum = PRODUCERS_COUNT + i;
            Thread translator = new Thread(() -> {
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        String rawMsg = firstBuffer.take();
                        String translatedMsg = "Потік №" + threadNum + " переклав повідомлення [" + rawMsg + "]";
                        secondBuffer.put(translatedMsg);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "Translator-" + threadNum);
            translator.setDaemon(true);
            translator.start();
        }
        // 3. основний потік вичитує та друкує 100 повідомлень із другого буфера
        for (int i = 1; i <= MESSAGES_TO_READ; i++) {
            String result = secondBuffer.take();
            System.out.println(i + ". " + result);
        }
        System.out.println("Усі 100 повідомлень успішно оброблено. Завершення роботи програми.");
    }
}