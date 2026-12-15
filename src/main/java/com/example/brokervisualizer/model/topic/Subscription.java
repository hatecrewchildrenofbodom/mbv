package com.example.brokervisualizer.model.topic;

import com.example.brokervisualizer.model.Consumer;
import com.example.brokervisualizer.model.Message;
import com.example.brokervisualizer.model.MessageStatus;

import java.util.ArrayDeque;

/**
 * Подписка конкретного потребителя на конкретный топик.
 *
 * Отдельный класс подписки нужен потому, что в режиме Topic одно
 * опубликованное сообщение доставляется каждому подписчику независимо:
 * один потребитель может ещё обрабатывать предыдущее сообщение, а другой
 * уже готов принять новое. Поэтому каждая подписка хранит собственный
 * буфер ожидающих сообщений и собственную статистику.
 */
public class Subscription {

    /** Потребитель, оформивший подписку. */
    private final Consumer consumer;

    /** Сообщения, опубликованные в топик, но ещё не переданные этому потребителю. */
    private final ArrayDeque<Message> pending;

    /** Сколько сообщений получено по подписке за текущий прогон. */
    private long receivedCount;

    /** Сколько из них полностью обработано данным потребителем. */
    private long processedCount;

    public Subscription(Consumer consumer) {
        this.consumer = consumer;
        this.pending = new ArrayDeque<>();
    }

    /**
     * Добавляет сообщение в буфер подписки. Вызывается топиком при публикации.
     * Статус сообщения меняется на PENDING — оно ожидает своей доставки.
     */
    public void enqueue(Message message) {
        message.setStatus(MessageStatus.PENDING);
        pending.addLast(message);
        receivedCount++;
    }

    /** Извлекает очередное ожидающее сообщение (или null, если буфер пуст). */
    public Message pollPending() {
        return pending.pollFirst();
    }

    /** Сколько сообщений ждёт доставки данному подписчику. */
    public int pendingCount() {
        return pending.size();
    }

    /** Вызывается механизмом симуляции, когда потребитель обработал сообщение. */
    public void incrementProcessed() {
        processedCount++;
    }

    public Consumer getConsumer() {
        return consumer;
    }

    public long getReceivedCount() {
        return receivedCount;
    }

    public long getProcessedCount() {
        return processedCount;
    }

    /** Очистка буфера и статистики (сброс симуляции). */
    public void clear() {
        pending.clear();
        receivedCount = 0;
        processedCount = 0;
    }
}
