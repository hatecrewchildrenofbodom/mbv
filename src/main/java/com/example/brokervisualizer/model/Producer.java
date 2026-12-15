package com.example.brokervisualizer.model;

import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * Модель производителя сообщений.
 *
 * Производитель по таймеру создаёт новые сообщения и передаёт их брокеру.
 * Он не знает деталей доставки (очередь это или топик) — готовое сообщение
 * он отдаёт слушателю {@link MessageListener}, роль которого выполняет
 * механизм симуляции (SimulationEngine). Доставка до брокера визуально
 * занимает некоторое время, поэтому новое сообщение производитель создаёт
 * только по истечении очередного интервала.
 *
 * Класс хранит только состояние, вся отрисовка выполняется графической частью.
 */
public class Producer {

    /** Слушатель, получающий созданные производителем сообщения. */
    public interface MessageListener {
        void onMessageProduced(Producer producer, Message message);
    }

    private final int index;
    private final String name;

    /** Базовый интервал генерации сообщений в секундах модельного времени. */
    private final double intervalSec;

    /** Поставщики уникальных идентификаторов и текущего модельного времени. */
    private final LongSupplier idSupplier;
    private final DoubleSupplier timeSupplier;

    private final MessageListener listener;

    /** Накопитель модельного времени до следующей отправки. */
    private double timer;

    /** Интервал до следующей отправки с учётом случайного разброса (джиттера). */
    private double nextInterval;

    /** Сколько сообщений отправлено данным производителем за текущий прогон. */
    private long sentCount;

    public Producer(int index,
                    double intervalSec,
                    LongSupplier idSupplier,
                    DoubleSupplier timeSupplier,
                    MessageListener listener) {
        this.index = index;
        this.name = "Producer-" + (index + 1);
        this.intervalSec = intervalSec;
        this.idSupplier = idSupplier;
        this.timeSupplier = timeSupplier;
        this.listener = listener;
        reset();
    }

    /** Сброс внутреннего состояния (при создании сцены или сбросе симуляции). */
    public void reset() {
        timer = 0;
        sentCount = 0;
        // первый тик — строго через базовый интервал, далее добавляется джиттер
        nextInterval = intervalSec;
    }

    /**
     * Шаг обновления по модельному времени. Если накопленный интервал истёк,
     * производитель создаёт сообщение и уведомляет слушателя.
     */
    public void update(double dt) {
        timer += dt;
        if (timer < nextInterval) {
            return;
        }
        timer -= nextInterval;
        // небольшой случайный разброс (±25%), чтобы потоки сообщений не были идеальными
        nextInterval = intervalSec * (0.75 + Math.random() * 0.5);

        long id = idSupplier.getAsLong();
        Message message = new Message(id, "Message #" + id, name, timeSupplier.getAsDouble());
        sentCount++;
        listener.onMessageProduced(this, message);
    }

    public int getIndex() {
        return index;
    }

    public String getName() {
        return name;
    }

    public long getSentCount() {
        return sentCount;
    }

    public double getIntervalSec() {
        return intervalSec;
    }
}
