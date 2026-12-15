package com.example.brokervisualizer.events;

/**
 * Отдельное событие, произошедшее во время симуляции.
 *
 * События представляют все значимые действия компонентов системы:
 * создание и отправка сообщения, помещение в очередь, публикация в топик,
 * доставка, обработка, потеря, а также управляющие события самой симуляции
 * (старт, пауза, сброс, изменение скорости и настроек).
 *
 * Единый формат событий не зависит от того, в каком режиме работает
 * симуляция, что позволяет вести общий журнал.
 */
public class SimulationEvent {

    /** Тип события — влияет на подпись в журнале и потенциальную фильтрацию. */
    public enum Type {
        SIM_STARTED("Старт"),
        SIM_PAUSED("Пауза"),
        SIM_RESUMED("Продолжение"),
        SIM_RESET("Сброс"),
        MESSAGE_CREATED("Создание"),
        MESSAGE_QUEUED("Очередь"),
        QUEUE_REJECTED("Отказ"),
        MESSAGE_PUBLISHED("Публикация"),
        NO_SUBSCRIBERS("Нет подписок"),
        MESSAGE_DELIVERED("Доставка"),
        MESSAGE_PROCESSED("Обработка"),
        MESSAGE_LOST("Потеря"),
        SPEED_CHANGED("Скорость"),
        CONFIG_CHANGED("Настройки"),
        INFO("Инфо");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        /** Короткая подпись типа для журнала. */
        public String getLabel() {
            return label;
        }
    }

    /** Модельное время возникновения события (секунды симуляции). */
    private final double simTime;

    private final Type type;

    /** Компонент, с которым связано событие (имя производителя, брокера и т.п.). */
    private final String component;

    /** Человекочитаемое описание события. */
    private final String description;

    public SimulationEvent(double simTime, Type type, String component, String description) {
        this.simTime = simTime;
        this.type = type;
        this.component = component;
        this.description = description;
    }

    public double getSimTime() {
        return simTime;
    }

    public Type getType() {
        return type;
    }

    public String getComponent() {
        return component;
    }

    public String getDescription() {
        return description;
    }
}
