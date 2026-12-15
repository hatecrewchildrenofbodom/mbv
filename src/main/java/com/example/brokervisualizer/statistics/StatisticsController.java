package com.example.brokervisualizer.statistics;

import javafx.scene.control.Label;

/**
 * Связующее звено между статистикой симуляции и элементами интерфейса.
 *
 * Получает актуальные показатели из {@link SimulationStatistics} и обновляет
 * соответствующие подписи в панели «Статистика» главного окна. Чтобы не
 * дёргать перерисовку JavaFX каждый кадр впустую, подписи обновляются только
 * при фактическом изменении значения.
 */
public class StatisticsController {

    private final SimulationStatistics statistics;

    private final Label sentLabel;
    private final Label deliveredLabel;
    private final Label queuedLabel;
    private final Label lostLabel;

    /** Кэш последних показанных значений — для отсечения лишних обновлений. */
    private long lastSent = -1;
    private long lastDelivered = -1;
    private long lastQueued = -1;
    private long lastLost = -1;

    public StatisticsController(SimulationStatistics statistics,
                                Label sentLabel,
                                Label deliveredLabel,
                                Label queuedLabel,
                                Label lostLabel) {
        this.statistics = statistics;
        this.sentLabel = sentLabel;
        this.deliveredLabel = deliveredLabel;
        this.queuedLabel = queuedLabel;
        this.lostLabel = lostLabel;
    }

    /**
     * Обновляет панель статистики.
     *
     * @param currentQueued сколько сообщений прямо сейчас ждёт в очереди
     *                      (режим Queue) или доставки подписчикам (режим Topic);
     *                      это «мгновенное» значение, его считает механизм симуляции.
     */
    public void update(int currentQueued) {
        setTextIfChanged(sentLabel, statistics.getSentCount(), lastSent);
        setTextIfChanged(deliveredLabel, statistics.getDeliveredCount(), lastDelivered);
        setTextIfChanged(queuedLabel, currentQueued, lastQueued);
        setTextIfChanged(lostLabel, statistics.getLostCount(), lastLost);

        lastSent = statistics.getSentCount();
        lastDelivered = statistics.getDeliveredCount();
        lastQueued = currentQueued;
        lastLost = statistics.getLostCount();
    }

    private static void setTextIfChanged(Label label, long value, long previous) {
        if (value != previous) {
            label.setText(String.valueOf(value));
        }
    }

    /** Принудительное обновление панели (например, сразу после сброса). */
    public void refresh(int currentQueued) {
        lastSent = -1;
        lastDelivered = -1;
        lastQueued = -1;
        lastLost = -1;
        update(currentQueued);
    }
}
