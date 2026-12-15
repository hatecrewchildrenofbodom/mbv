package com.example.brokervisualizer.events;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.Locale;

/**
 * Журнал событий симуляции.
 *
 * Принимает объекты {@link SimulationEvent}, форматирует их в строки и
 * публикует в {@link ObservableList}, к которой напрямую подключается
 * ListView журнала в главном окне. Так как вся симуляция выполняется
 * на JavaFX-потоке (см. SimulationManager), дополнительная синхронизация
 * не требуется.
 *
 * Журнал ограничен по размеру: старые записи вытесняются, чтобы интерфейс
 * не «тормозил» при долгой работе симуляции.
 */
public class EventLogger {

    /** Максимальное количество строк, хранимых в журнале. */
    private static final int MAX_ENTRIES = 300;

    private final ObservableList<String> entries = FXCollections.observableArrayList();

    /** Регистрирует событие в журнале. */
    public void log(SimulationEvent event) {
        entries.add(format(event));
        if (entries.size() > MAX_ENTRIES) {
            // удаляем самые старые строки, сохраняя последние MAX_ENTRIES
            entries.remove(0, entries.size() - MAX_ENTRIES);
        }
    }

    /** Удобный вариант записи события без явного создания объекта. */
    public void log(double simTime, SimulationEvent.Type type, String component, String description) {
        log(new SimulationEvent(simTime, type, component, description));
    }

    /** Формат строки журнала: [время] [тип] [компонент] описание. */
    private static String format(SimulationEvent event) {
        return String.format(Locale.US,
                "[t=%7.1fs] %-14s %-10s %s",
                event.getSimTime(),
                event.getType().getLabel(),
                event.getComponent(),
                event.getDescription());
    }

    /** Список строк журнала (подключается к ListView). */
    public ObservableList<String> getEntries() {
        return entries;
    }

    /** Очистка журнала (сброс симуляции). */
    public void clear() {
        entries.clear();
    }
}
