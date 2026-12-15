package com.example.brokervisualizer.config;

/**
 * Параметры симуляции, выбранные пользователем в панели «Настройки».
 *
 * Класс централизованно передаёт параметры между графическим интерфейсом
 * (MainController) и механизмом симуляции (SimulationEngine / SimulationManager).
 *
 * Временные параметры (интервалы, длительности) заданы в секундах модельного
 * времени и не зависят от скорости воспроизведения: ускорение или замедление
 * достигается умножением шага модельного времени на {@code speedMultiplier}.
 */
public class SimulationConfig {

    /** Механизм обмена сообщениями: очередь или публикация/подписка. */
    public enum Mode {
        QUEUE,
        TOPIC
    }

    /** Режим работы брокера. */
    private Mode mode = Mode.QUEUE;

    /** Количество производителей (1..5, задаётся спиннером). */
    private int producerCount = 1;

    /** Количество потребителей (1..5, задаётся спиннером). */
    private int consumerCount = 1;

    /** Вместимость очереди в сообщениях (режим Queue). */
    private int queueCapacity = 10;

    /**
     * Средний интервал генерации сообщений одним производителем, с.
     *
     * Значение по умолчанию выбрано так, что один потребитель (полный цикл
     * которого — передача 0.6 с плюс обработка 0.6 с, т.е. 1.2 с на сообщение)
     * успевает за одним производителем: сценарий 1:1 стабилен, а переполнение
     * очереди пользователь может устроить, увеличив число производителей.
     */
    private double producerIntervalSec = 1.5;

    /** Время обработки одного сообщения потребителем, с. */
    private double processingTimeSec = 0.6;

    /** Длительность визуальной передачи сообщения между компонентами, с. */
    private double transferDurationSec = 0.6;

    /** Множитель скорости воспроизведения симуляции (0.5x, 1x, 2x, 4x, 8x). */
    private double speedMultiplier = 1.0;

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public int getProducerCount() {
        return producerCount;
    }

    public void setProducerCount(int producerCount) {
        this.producerCount = producerCount;
    }

    public int getConsumerCount() {
        return consumerCount;
    }

    public void setConsumerCount(int consumerCount) {
        this.consumerCount = consumerCount;
    }

    public int getQueueCapacity() {
        return queueCapacity;
    }

    public void setQueueCapacity(int queueCapacity) {
        this.queueCapacity = queueCapacity;
    }

    public double getProducerIntervalSec() {
        return producerIntervalSec;
    }

    public void setProducerIntervalSec(double producerIntervalSec) {
        this.producerIntervalSec = producerIntervalSec;
    }

    public double getProcessingTimeSec() {
        return processingTimeSec;
    }

    public void setProcessingTimeSec(double processingTimeSec) {
        this.processingTimeSec = processingTimeSec;
    }

    public double getTransferDurationSec() {
        return transferDurationSec;
    }

    public void setTransferDurationSec(double transferDurationSec) {
        this.transferDurationSec = transferDurationSec;
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    public void setSpeedMultiplier(double speedMultiplier) {
        this.speedMultiplier = speedMultiplier;
    }
}
