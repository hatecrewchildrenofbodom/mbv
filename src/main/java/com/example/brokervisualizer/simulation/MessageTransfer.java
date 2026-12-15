package com.example.brokervisualizer.simulation;

import com.example.brokervisualizer.model.Message;

/**
 * Описание процесса перемещения сообщения между компонентами системы.
 *
 * Объект создаётся механизмом симуляции в момент отправки и содержит всё
 * необходимое для анимации: ключи узла-источника и узла-приёмника, сообщение
 * и длительность полёта. Сам класс ничего не отрисовывает — координаты по
 * ключам узлов подбирает {@code MessageAnimator}, пользуясь текущей раскладкой
 * рабочей области.
 *
 * Прогресс передачи (0..1) продвигается аниматором; когда он достигает 1,
 * передача считается завершённой и механизм симуляции применяет последствия
 * прибытия сообщения (помещение в очередь, начало обработки и т.д.).
 */
public class MessageTransfer {

    /** Тип передачи — определяет логику, применяемую по её завершении. */
    public enum Kind {
        /** От производителя к брокеру (режим Queue) или к топику (режим Topic). */
        PRODUCER_SEND,
        /** От брокера к потребителю — выборка из очереди (режим Queue). */
        QUEUE_DISPATCH,
        /** От топика к подписчику (режим Topic). */
        TOPIC_DELIVERY
    }

    // ---- Ключи узлов сцены -------------------------------------------------
    // По этим ключам MessageAnimator через раскладку (ComponentRenderer.Layout)
    // находит координаты точек «приземления» сообщения. Индексные ключи
    // создаются фабричными методами ниже.

    /** Левый (входной) край брокера — сюда прибывают сообщения от производителей. */
    public static final String NODE_BROKER_IN = "broker.in";

    /** Правый (выходной) край брокера — отсюда уходят сообщения к потребителям. */
    public static final String NODE_BROKER_OUT = "broker.out";

    /** Узел топика. */
    public static final String NODE_TOPIC = "topic";

    /** Ключ узла производителя с индексом i (0-based). */
    public static String producerNode(int i) {
        return "producer:" + i;
    }

    /** Ключ узла потребителя с индексом i (0-based). */
    public static String consumerNode(int i) {
        return "consumer:" + i;
    }

    private final Kind kind;
    private final String fromKey;
    private final String toKey;

    /** Индекс производителя/потребителя, если узел индексируемый, иначе -1. */
    private final int toIndex;

    private final Message message;
    private final double durationSec;

    /** Пройденная доля пути 0..1. */
    private double progress;

    /** Передача завершена и ещё не обработана механизмом симуляции. */
    private boolean completed;

    public MessageTransfer(Kind kind, String fromKey, String toKey, int toIndex,
                           Message message, double durationSec) {
        this.kind = kind;
        this.fromKey = fromKey;
        this.toKey = toKey;
        this.toIndex = toIndex;
        this.message = message;
        this.durationSec = Math.max(0.05, durationSec);
    }

    /**
     * Продвижение передачи по модельному времени.
     * Вызывается аниматором каждый кадр.
     */
    public void update(double dt) {
        if (completed) {
            return;
        }
        progress += dt / durationSec;
        if (progress >= 1) {
            progress = 1;
            completed = true;
        }
    }

    public Kind getKind() {
        return kind;
    }

    public String getFromKey() {
        return fromKey;
    }

    public String getToKey() {
        return toKey;
    }

    public int getToIndex() {
        return toIndex;
    }

    public Message getMessage() {
        return message;
    }

    public double getProgress() {
        return progress;
    }

    public boolean isCompleted() {
        return completed;
    }
}
