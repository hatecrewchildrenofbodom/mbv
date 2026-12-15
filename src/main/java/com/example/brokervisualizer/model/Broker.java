package com.example.brokervisualizer.model;

import com.example.brokervisualizer.model.queue.MessageQueue;
import com.example.brokervisualizer.model.topic.Subscription;
import com.example.brokervisualizer.model.topic.Topic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Брокер — центральный компонент системы, через который осуществляется обмен
 * сообщениями между производителями и потребителями.
 *
 * Брокер владеет набором очередей {@link MessageQueue} и набором топиков
 * {@link Topic}. Какой из механизмов активен, определяет режим симуляции:
 * в режиме Queue брокер принимает сообщения в очередь, в режиме Topic —
 * публикует их в топик с рассылкой подписчикам.
 *
 * Брокер не занимается отрисовкой и не запускает саму симуляцию — он
 * предоставляет примитивы маршрутизации, которыми пользуется
 * механизм симуляции (SimulationEngine).
 */
public class Broker {

    public static final String NAME = "Broker";

    private final List<MessageQueue> queues = new ArrayList<>();
    private final List<Topic> topics = new ArrayList<>();

    /** Полная очистка брокера (пересборка сцены при сбросе симуляции). */
    public void clear() {
        queues.clear();
        topics.clear();
    }

    /** Создаёт новую очередь с заданной вместимостью. */
    public MessageQueue addQueue(String name, int capacity) {
        MessageQueue queue = new MessageQueue(name, capacity);
        queues.add(queue);
        return queue;
    }

    /** Создаёт новый топик. */
    public Topic addTopic(String name) {
        Topic topic = new Topic(name);
        topics.add(topic);
        return topic;
    }

    /**
     * Приём сообщения в основную очередь (режим Queue).
     *
     * @return true, если сообщение принято; false, если очередь переполнена.
     */
    public boolean acceptToQueue(Message message) {
        MessageQueue queue = getMainQueue();
        return queue != null && queue.offer(message);
    }

    /**
     * Публикация сообщения в основной топик (режим Topic).
     *
     * @return число доставок подписчикам; 0 — если подписчиков нет.
     */
    public int publishToTopic(Message message) {
        Topic topic = getMainTopic();
        return topic == null ? 0 : topic.publish(message);
    }

    /** Сколько сообщений сейчас ожидает в очередях (режим Queue). */
    public int getQueuedCount() {
        int total = 0;
        for (MessageQueue queue : queues) {
            total += queue.size();
        }
        return total;
    }

    /** Сколько сообщений сейчас ожидает доставки подписчикам (режим Topic). */
    public int getPendingCount() {
        int total = 0;
        for (Topic topic : topics) {
            for (Subscription subscription : topic.getSubscriptions()) {
                total += subscription.pendingCount();
            }
        }
        return total;
    }

    /** Основная (первая) очередь брокера или null, если очередей нет. */
    public MessageQueue getMainQueue() {
        return queues.isEmpty() ? null : queues.get(0);
    }

    /** Основной (первый) топик брокера или null, если топиков нет. */
    public Topic getMainTopic() {
        return topics.isEmpty() ? null : topics.get(0);
    }

    public List<MessageQueue> getQueues() {
        return Collections.unmodifiableList(queues);
    }

    public List<Topic> getTopics() {
        return Collections.unmodifiableList(topics);
    }

    public String getName() {
        return NAME;
    }
}
