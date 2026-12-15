package com.example.brokervisualizer.model.topic;

import com.example.brokervisualizer.model.Consumer;
import com.example.brokervisualizer.model.Message;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Топик (механизм Topic / «publish-subscribe»).
 *
 * Производители публикуют сообщения в топик, а топик доставляет каждое
 * опубликованное сообщение всем своим подписчикам. Таким образом, одно
 * сообщение может быть получено несколькими потребителями.
 *
 * Состояние доставки каждому подписчику отслеживается отдельным объектом
 * {@link Subscription}: пока потребитель занят, сообщение копится в буфере
 * его подписки и доставляется позже.
 */
public class Topic {

    private final String name;

    /** Активные подписки потребителей на данный топик. */
    private final List<Subscription> subscriptions = new ArrayList<>();

    public Topic(String name) {
        this.name = name;
    }

    /** Оформляет подписку потребителя на топик и возвращает объект подписки. */
    public Subscription subscribe(Consumer consumer) {
        Subscription subscription = new Subscription(consumer);
        subscriptions.add(subscription);
        return subscription;
    }

    /**
     * Публикация сообщения в топик.
     *
     * Каждому подписчику создаётся собственная копия сообщения (у каждой
     * копии независимо отслеживается статус доставки/обработки) и помещается
     * в буфер его подписки.
     *
     * @return число фактических доставок (размер аудитории); 0 — если
     *         подписчиков нет и сообщение нужно считать потерянным.
     */
    public int publish(Message message) {
        if (subscriptions.isEmpty()) {
            return 0;
        }
        for (Subscription subscription : subscriptions) {
            subscription.enqueue(message.copy());
        }
        return subscriptions.size();
    }

    public String getName() {
        return name;
    }

    public List<Subscription> getSubscriptions() {
        return Collections.unmodifiableList(subscriptions);
    }

    /** Полная очистка топика (сброс симуляции). */
    public void clear() {
        subscriptions.clear();
    }
}
