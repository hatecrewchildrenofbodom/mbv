package com.example.brokervisualizer.graphics;

import com.example.brokervisualizer.model.MessageStatus;
import javafx.scene.paint.Color;

/**
 * Централизованное управление цветами графических компонентов и состояний
 * сообщений.
 *
 * Все цвета приложения собраны в одном месте: цвета фона и линий, цвета
 * компонентов (производитель, брокер, очередь, топик, потребитель) и цвета
 * состояний сообщения. Благодаря этому единый визуальный стиль меняется
 * правкой только этого класса, без редактирования кода отрисовки.
 */
public final class ColorManager {

    private ColorManager() {
        // утилитный класс — экземпляры не создаются
    }

    // ---- Фон и декор -------------------------------------------------------

    /** Цвет рабочей области (совпадает с фоном окна из MainView.fxml). */
    public static final Color BACKGROUND = Color.web("#1b1d1e");

    /** Линии декоративной сетки рабочей области. */
    public static final Color GRID_LINE = Color.web("#232628");

    /** Соединительные линии между компонентами. */
    public static final Color CONNECTION = Color.web("#46525e");

    // ---- Компоненты --------------------------------------------------------

    public static final Color PRODUCER_FILL = Color.web("#2c5a45");
    public static final Color PRODUCER_BORDER = Color.web("#4caf7d");

    public static final Color BROKER_FILL = Color.web("#2d4a68");
    public static final Color BROKER_BORDER = Color.web("#5f9fd6");

    public static final Color CONSUMER_FILL = Color.web("#5c4a2c");
    public static final Color CONSUMER_BORDER = Color.web("#cfa54f");

    public static final Color QUEUE_FILL = Color.web("#232527");
    public static final Color QUEUE_BORDER = Color.web("#6d7174");
    public static final Color QUEUE_SLOT_BORDER = Color.web("#3a3d40");

    public static final Color TOPIC_FILL = Color.web("#254a48");
    public static final Color TOPIC_BORDER = Color.web("#4fd0c4");

    /** Цвет заливки индикатора прогресса обработки. */
    public static final Color PROGRESS_FILL = Color.web("#7bd88f");
    /** Подложка индикатора прогресса. */
    public static final Color PROGRESS_BACK = Color.web("#141516");

    // ---- Текст -------------------------------------------------------------

    public static final Color TEXT = Color.web("#e8eaec");
    public static final Color TEXT_DIM = Color.web("#9aa0a4");

    // ---- Цвета состояний сообщения -----------------------------------------

    /** Ожидание в очереди / буфере подписки. */
    public static final Color MESSAGE_WAITING = Color.web("#ffb74d");
    /** Передача (полёт) сообщения. */
    public static final Color MESSAGE_FLYING = Color.web("#64b5f6");
    /** Обработка потребителем. */
    public static final Color MESSAGE_PROCESSING = Color.web("#8be08e");
    /** Успешно обработано (эффект «поп»). */
    public static final Color MESSAGE_PROCESSED = Color.web("#7bd88f");
    /** Потеряно (отказ брокера, нет подписчиков). */
    public static final Color MESSAGE_LOST = Color.web("#e57373");

    /**
     * Цвет сообщения по его текущему статусу жизненного цикла.
     * Статусы ожидания (QUEUED/PENDING) отображаются янтарным, передача —
     * голубым, обработка — зелёным, потеря — красным.
     */
    public static Color colorOf(MessageStatus status) {
        if (status == null) {
            return TEXT_DIM;
        }
        return switch (status) {
            case CREATED, QUEUED, PENDING -> MESSAGE_WAITING;
            case IN_FLIGHT, DELIVERING -> MESSAGE_FLYING;
            case PROCESSING -> MESSAGE_PROCESSING;
            case PROCESSED -> MESSAGE_PROCESSED;
            case LOST -> MESSAGE_LOST;
        };
    }
}
