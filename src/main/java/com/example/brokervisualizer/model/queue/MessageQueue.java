package com.example.brokervisualizer.model.queue;

import com.example.brokervisualizer.model.Message;
import com.example.brokervisualizer.model.MessageStatus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Очередь сообщений (механизм Queue).
 *
 * Очередь временно хранит сообщения, поступившие от производителей,
 * до момента их передачи потребителям. Каждое сообщение из очереди
 * достаётся ровно одному потребителю — одновременной рассылки всем,
 * как в режиме Topic, здесь не происходит.
 *
 * Очередь ограничена по вместимости: при попытке добавить сообщение в
 * заполненную очередь оно отклоняется (return false) и учитывается
 * механизмом симуляции как потерянное.
 */
public class MessageQueue {

    private final String name;
    private final int capacity;

    /** Хранилище сообщений в порядке поступления (FIFO). */
    private final ArrayDeque<Message> messages;

    /** Сколько сообщений было отклонено из-за переполнения за текущий прогон. */
    private long rejectedCount;

    public MessageQueue(String name, int capacity) {
        this.name = name;
        this.capacity = Math.max(1, capacity);
        this.messages = new ArrayDeque<>();
    }

    /**
     * Помещает сообщение в конец очереди.
     *
     * @return true, если сообщение принято; false, если очередь заполнена
     *         и сообщение отклонено (потенциально потерянное).
     */
    public boolean offer(Message message) {
        if (messages.size() >= capacity) {
            rejectedCount++;
            return false;
        }
        message.setStatus(MessageStatus.QUEUED);
        messages.addLast(message);
        return true;
    }

    /** Извлекает первое сообщение очереди (FIFO) или null, если очередь пуста. */
    public Message poll() {
        return messages.pollFirst();
    }

    public int size() {
        return messages.size();
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isFull() {
        return messages.size() >= capacity;
    }

    public boolean isEmpty() {
        return messages.isEmpty();
    }

    public long getRejectedCount() {
        return rejectedCount;
    }

    public String getName() {
        return name;
    }

    /**
     * Снимок содержимого очереди в порядке поступления.
     * Используется графической частью для отрисовки занятых ячеек.
     */
    public List<Message> snapshot() {
        return new ArrayList<>(messages);
    }

    /** Полная очистка очереди (сброс симуляции). */
    public void clear() {
        messages.clear();
    }
}
