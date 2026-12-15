package com.example.brokervisualizer.statistics;

/**
 * Накопленная статистика симуляции.
 *
 * Хранит счётчики сообщений за текущий прогон:
 * отправлено производителями, доставлено и обработано потребителями,
 * потеряно (отказ при переполнении очереди либо публикация без подписчиков).
 *
 * Текущее количество сообщений, ожидающих в очереди / на доставке подписчикам,
 * счётчикам не является — его вычисляет механизм симуляции на каждый кадр
 * (см. SimulationEngine#getCurrentQueuedCount).
 */
public class SimulationStatistics {

    /** Всего сообщений создано и отправлено производителями. */
    private long sentCount;

    /** Всего сообщений доставлено потребителям и успешно обработано. */
    private long deliveredCount;

    /** Всего сообщений потеряно. */
    private long lostCount;

    public void incrementSent() {
        sentCount++;
    }

    public void incrementDelivered() {
        deliveredCount++;
    }

    public void incrementLost() {
        lostCount++;
    }

    /** Сброс всех счётчиков (сброс симуляции). */
    public void reset() {
        sentCount = 0;
        deliveredCount = 0;
        lostCount = 0;
    }

    public long getSentCount() {
        return sentCount;
    }

    public long getDeliveredCount() {
        return deliveredCount;
    }

    public long getLostCount() {
        return lostCount;
    }
}
