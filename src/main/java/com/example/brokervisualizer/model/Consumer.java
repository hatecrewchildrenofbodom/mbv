package com.example.brokervisualizer.model;

/**
 * Модель потребителя сообщений.
 *
 * Потребитель получает сообщения от брокера (напрямую или через подписку
 * на топик — механизм доставки определяется снаружи), обрабатывает их
 * заданное время и уведомляет механизм симуляции о завершении обработки.
 *
 * Одновременно потребитель обрабатывает только одно сообщение. Чтобы
 * механизму симуляции было проще планировать доставку, у потребителя есть
 * флаг резервирования под входящую передачу: пока сообщение «летит» к нему,
 * потребитель считается занятым и новые назначения не получает.
 */
public class Consumer {

    /** Слушатель, уведомляемый о завершении обработки сообщения. */
    public interface ProcessListener {
        void onMessageProcessed(Consumer consumer, Message message);
    }

    private final int index;
    private final String name;

    /** Время обработки одного сообщения в секундах модельного времени. */
    private final double processingTimeSec;

    private final ProcessListener listener;

    /** Обрабатываемое в данный момент сообщение (null, если потребитель свободен). */
    private Message current;

    /** Остаток времени обработки текущего сообщения. */
    private double remaining;

    /** Готовность обработки 0..1 — используется для индикатора прогресса. */
    private double progress;

    /** Зарезервирован ли потребитель под уже летящее к нему сообщение. */
    private boolean incomingReserved;

    private long receivedCount;
    private long processedCount;

    public Consumer(int index, double processingTimeSec, ProcessListener listener) {
        this.index = index;
        this.name = "Consumer-" + (index + 1);
        this.processingTimeSec = processingTimeSec;
        this.listener = listener;
        reset();
    }

    /** Сброс внутреннего состояния (при создании сцены или сбросе симуляции). */
    public void reset() {
        current = null;
        remaining = 0;
        progress = 0;
        incomingReserved = false;
        receivedCount = 0;
        processedCount = 0;
    }

    /**
     * Резервирует потребителя под входящую передачу. Вызывается механизмом
     * симуляции в момент создания анимации доставки.
     */
    public void reserveIncoming() {
        incomingReserved = true;
    }

    /** Свободен ли потребитель: ничего не обрабатывает и не ожидает входящего сообщения. */
    public boolean isAvailable() {
        return !busy() && !incomingReserved;
    }

    /** Занят ли потребитель непосредственной обработкой сообщения. */
    public boolean busy() {
        return current != null;
    }

    /**
     * Начинает обработку сообщения. Вызывается механизмом симуляции,
     * когда анимация передачи завершилась и сообщение «прибыло».
     */
    public void assign(Message message) {
        incomingReserved = false;
        current = message;
        remaining = processingTimeSec;
        progress = 0;
        receivedCount++;
        message.setStatus(MessageStatus.PROCESSING);
    }

    /** Шаг обновления по модельному времени: продвижение обработки. */
    public void update(double dt) {
        if (current == null) {
            return;
        }
        remaining -= dt;
        if (remaining <= 0) {
            remaining = 0;
            progress = 1;
            Message finished = current;
            current = null;
            progress = 0;
            processedCount++;
            listener.onMessageProcessed(this, finished);
        } else {
            progress = 1 - remaining / processingTimeSec;
        }
    }

    public int getIndex() {
        return index;
    }

    public String getName() {
        return name;
    }

    public double getProcessingTimeSec() {
        return processingTimeSec;
    }

    /** Готовность обработки текущего сообщения 0..1 (0, если потребитель свободен). */
    public double getProgress() {
        return progress;
    }

    public Message getCurrentMessage() {
        return current;
    }

    public long getReceivedCount() {
        return receivedCount;
    }

    public long getProcessedCount() {
        return processedCount;
    }
}
