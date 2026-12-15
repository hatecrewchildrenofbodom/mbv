package com.example.brokervisualizer.model;

/**
 * Модель отдельного сообщения, передаваемого между производителями и
 * потребителями через брокер.
 *
 * Класс используется единым образом и в режиме Queue, и в режиме Topic:
 * формат сообщения не зависит от выбранного механизма доставки.
 *
 * Объект хранит только данные (id, содержимое, отправителя, время создания
 * и текущий статус) и не занимается отрисовкой. Цвет по статусу подбирает
 * графическая часть приложения.
 */
public class Message {

    private final long id;
    private final String content;
    private final String senderName;

    /** Время создания в секундах модельного времени симуляции. */
    private final double createdAt;

    /** Имя топика, в который опубликовано сообщение (заполняется в режиме Topic). */
    private String topicName;

    /** Текущее состояние сообщения в его жизненном цикле. */
    private MessageStatus status;

    public Message(long id, String content, String senderName, double createdAt) {
        this.id = id;
        this.content = content;
        this.senderName = senderName;
        this.createdAt = createdAt;
        this.status = MessageStatus.CREATED;
    }

    /**
     * Создаёт копию сообщения с тем же идентификатором и содержимым.
     *
     * В режиме Topic одно опубликованное сообщение доставляется нескольким
     * подписчикам, и каждый экземпляр в полёте/обработке имеет собственный
     * статус. Чтобы копии не влияли на статус друг друга, при fan-out
     * рассылке создаются независимые копии исходного сообщения.
     */
    public Message copy() {
        Message clone = new Message(id, content, senderName, createdAt);
        clone.topicName = topicName;
        clone.status = status;
        return clone;
    }

    public long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public String getSenderName() {
        return senderName;
    }

    public double getCreatedAt() {
        return createdAt;
    }

    public String getTopicName() {
        return topicName;
    }

    public void setTopicName(String topicName) {
        this.topicName = topicName;
    }

    public MessageStatus getStatus() {
        return status;
    }

    public void setStatus(MessageStatus status) {
        this.status = status;
    }

    /** Короткое человекочитаемое имя сообщения, используется в журнале событий. */
    @Override
    public String toString() {
        return content;
    }
}
