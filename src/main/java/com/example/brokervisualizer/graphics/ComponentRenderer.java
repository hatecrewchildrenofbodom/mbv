package com.example.brokervisualizer.graphics;

import com.example.brokervisualizer.config.SimulationConfig;
import com.example.brokervisualizer.model.Consumer;
import com.example.brokervisualizer.model.Producer;
import com.example.brokervisualizer.model.queue.MessageQueue;
import com.example.brokervisualizer.model.topic.Topic;
import com.example.brokervisualizer.simulation.MessageTransfer;
import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;

/**
 * Отрисовка отдельных компонентов системы.
 *
 * Класс содержит два набора инструментов:
 *
 * 1. {@link Layout} — детерминированная раскладка сцены: по размеру рабочей
 *    области и количеству компонентов вычисляются прямоугольники боксов
 *    производителей/потребителей, бокс брокера, контейнер очереди с ячейками
 *    или узел топика. Раскладка пересчитывается каждый кадр, поэтому сцена
 *    корректно «дышит» при изменении размеров окна.
 *
 * 2. Статические методы drawXxx — отрисовка конкретного компонента:
 *    производители, потребители, брокер, очередь и топик, а также соединительные
 *    линии между ними.
 *
 * Выделение отрисовки компонентов в отдельный класс избавляет от дублирования
 * графического кода и позволяет менять внешний вид элементов независимо.
 */
public final class ComponentRenderer {

    private ComponentRenderer() {
        // утилитный класс — экземпляры не создаются
    }

    // ---- Общие константы внешнего вида --------------------------------------

    private static final double BOX_W = 96;
    private static final double BOX_MIN_H = 26;
    private static final double BOX_MAX_H = 58;
    private static final double BROKER_W = 132;
    private static final double BROKER_H = 62;
    private static final double ARC = 10;
    private static final double MARGIN = 14;

    // ======================================================================
    // Геометрия сцены
    // ======================================================================

    /** Простой прямоугольник с полезными точками привязки. */
    public static final class Box {
        public final double x;
        public final double y;
        public final double w;
        public final double h;

        Box(double x, double y, double w, double h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        public double centerX() {
            return x + w / 2;
        }

        public double centerY() {
            return y + h / 2;
        }

        /** Центр правой грани (точка исхода сообщений). */
        public Point2D rightCenter() {
            return new Point2D(x + w, y + h / 2);
        }

        /** Центр левой грани (точка прихода сообщений). */
        public Point2D leftCenter() {
            return new Point2D(x, y + h / 2);
        }
    }

    /**
     * Раскладка сцены текущего кадра. По ключам узлов (см. MessageTransfer)
     * возвращает координаты точек входа/выхода сообщения и центров узлов.
     */
    public static final class Layout {
        public final double width;
        public final double height;
        public final SimulationConfig.Mode mode;

        public final List<Box> producers = new ArrayList<>();
        public final List<Box> consumers = new ArrayList<>();
        public final Box broker;

        /** Контейнер очереди (null в режиме Topic). */
        public final Box queueBox;
        /** Размер ячейки очереди. */
        public final double queueSlotSize;
        public final int queueRows;
        public final int queuePerRow;

        /** Узел топика (радиус > 0 в режиме Topic). */
        public final double topicX;
        public final double topicY;
        public final double topicR;

        Layout(double width, double height, SimulationConfig.Mode mode, Box broker,
               Box queueBox, double queueSlotSize, int queueRows, int queuePerRow,
               double topicX, double topicY, double topicR) {
            this.width = width;
            this.height = height;
            this.mode = mode;
            this.broker = broker;
            this.queueBox = queueBox;
            this.queueSlotSize = queueSlotSize;
            this.queueRows = queueRows;
            this.queuePerRow = queuePerRow;
            this.topicX = topicX;
            this.topicY = topicY;
            this.topicR = topicR;
        }

        /**
         * Точка прибытия/отправки сообщения по ключу узла.
         *
         * @param toward точка, со стороны которой подходит сообщение; нужна
         *               только для окружности топика — точка берётся на её
         *               границе по направлению к этой точке; можно передать null.
         */
        public Point2D anchorOf(String nodeKey, Point2D toward) {
            if (nodeKey.startsWith("producer:")) {
                Box b = producers.get(indexOf(nodeKey));
                return b.rightCenter();
            }
            if (nodeKey.startsWith("consumer:")) {
                Box b = consumers.get(indexOf(nodeKey));
                return b.leftCenter();
            }
            if (MessageTransfer.NODE_BROKER_IN.equals(nodeKey)) {
                return broker.leftCenter();
            }
            if (MessageTransfer.NODE_BROKER_OUT.equals(nodeKey)) {
                return broker.rightCenter();
            }
            if (MessageTransfer.NODE_TOPIC.equals(nodeKey)) {
                // точка на границе окружности в сторону приближающегося сообщения
                if (toward == null) {
                    return new Point2D(topicX, topicY);
                }
                Point2D dir = toward.subtract(topicX, topicY);
                double len = Math.max(0.001, dir.magnitude());
                Point2D unit = dir.multiply(1.0 / len);
                return new Point2D(topicX, topicY).add(unit.multiply(topicR));
            }
            return new Point2D(width / 2, height / 2);
        }

        /** Центр узла по ключу — используется для визуальных эффектов. */
        public Point2D centerOf(String nodeKey) {
            int colon = nodeKey.indexOf(':');
            String base = colon < 0 ? nodeKey : nodeKey.substring(0, colon);
            return switch (base) {
                case "producer" -> {
                    Box b = producers.get(indexOf(nodeKey));
                    yield new Point2D(b.centerX(), b.centerY());
                }
                case "consumer" -> {
                    Box b = consumers.get(indexOf(nodeKey));
                    yield new Point2D(b.centerX(), b.centerY());
                }
                case "broker" -> new Point2D(broker.centerX(), broker.centerY());
                case "topic" -> new Point2D(topicX, topicY);
                default -> new Point2D(width / 2, height / 2);
            };
        }

        private static int indexOf(String nodeKey) {
            return Integer.parseInt(nodeKey.substring(nodeKey.indexOf(':') + 1));
        }
    }

    /**
     * Вычисление раскладки сцены. Расположение всегда одинаково:
     * производители слева, брокер в центре, потребители справа,
     * очередь или топик — под брокером.
     */
    public static Layout computeLayout(double width, double height,
                                       int producerCount, int consumerCount,
                                       SimulationConfig.Mode mode, int queueCapacity) {
        // --- колонки производителей и потребителей ---
        double usableH = Math.max(40, height - 2 * MARGIN);
        double slotH = usableH / Math.max(1, producerCount);
        double boxH = clamp(slotH * 0.62, BOX_MIN_H, BOX_MAX_H);

        Layout layout = new Layout(width, height, mode,
                null, null, 0, 0, 0, 0, 0, 0);

        for (int i = 0; i < producerCount; i++) {
            double y = MARGIN + slotH * (i + 0.5) - boxH / 2;
            layout.producers.add(new Box(MARGIN + 2, y, BOX_W, boxH));
        }
        double slotHc = usableH / Math.max(1, consumerCount);
        double boxHc = clamp(slotHc * 0.62, BOX_MIN_H, BOX_MAX_H);
        for (int i = 0; i < consumerCount; i++) {
            double y = MARGIN + slotHc * (i + 0.5) - boxHc / 2;
            layout.consumers.add(new Box(width - MARGIN - BOX_W - 2, y, BOX_W, boxHc));
        }

        // --- брокер в центре ---
        double brokerX = clamp(width / 2 - BROKER_W / 2, 0, width - BROKER_W);
        double brokerY = height * 0.40 - BROKER_H / 2;
        brokerX = clamp(brokerX, MARGIN + BOX_W + 12,
                Math.max(MARGIN + BOX_W + 12, width - BOX_W - 12 - BROKER_W));
        Box broker = new Box(brokerX, brokerY, BROKER_W, BROKER_H);

        // --- зона под брокером: очередь или топик ---
        double belowTop = brokerY + BROKER_H + 12;
        double belowH = Math.max(10, height - belowTop - MARGIN);

        if (mode == SimulationConfig.Mode.QUEUE) {
            // количество рядов ячеек зависит от вместимости
            int rows;
            if (queueCapacity <= 14) {
                rows = 1;
            } else if (queueCapacity <= 30) {
                rows = 2;
            } else {
                rows = (int) Math.ceil(queueCapacity / 16.0);
            }
            int perRow = (int) Math.ceil(queueCapacity / (double) rows);

            double availW = Math.max(60, width * 0.62);
            double slotW = (availW / perRow) - 3;
            double slotHq = ((belowH - 20) / rows) - 3;
            double slot = clamp(Math.min(slotW, slotHq), 3, 20);

            double qw = perRow * (slot + 3) + 14;
            double qh = 20 + rows * (slot + 3) + 6;
            double qx = clamp(width / 2 - qw / 2, 0, Math.max(0, width - qw));
            double qy = belowTop;

            Box queueBox = new Box(qx, qy, qw, qh);
            // Layout неизменяемый по построению — пересоздаём с готовой геометрией
            Layout result = new Layout(width, height, mode, broker, queueBox, slot, rows, perRow,
                    0, 0, 0);
            result.producers.addAll(layout.producers);
            result.consumers.addAll(layout.consumers);
            return result;
        } else {
            double r = clamp(belowH / 2 - 6, 11, 22);
            Layout result = new Layout(width, height, mode, broker, null, 0, 0, 0,
                    width / 2, belowTop + r, r);
            result.producers.addAll(layout.producers);
            result.consumers.addAll(layout.consumers);
            return result;
        }
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    // ======================================================================
    // Отрисовка компонентов
    // ======================================================================

    /** Соединительные линии: производители → брокер/топик → потребители. */
    public static void drawConnections(GraphicsContext g, Layout layout) {
        g.setLineWidth(1.6);
        g.setStroke(ColorManager.CONNECTION);

        for (Box producer : layout.producers) {
            Point2D from = producer.rightCenter();
            Point2D to = layout.anchorOf(
                    layout.mode == SimulationConfig.Mode.QUEUE
                            ? MessageTransfer.NODE_BROKER_IN
                            : MessageTransfer.NODE_TOPIC,
                    from);
            line(g, from, to);
        }

        if (layout.mode == SimulationConfig.Mode.QUEUE) {
            // линия от выхода брокера к каждому потребителю + стрелка
            for (Box consumer : layout.consumers) {
                Point2D from = layout.broker.rightCenter();
                Point2D to = consumer.leftCenter();
                line(g, from, to);
                arrow(g, from, to);
            }
            // короткая связь брокера с контейнером очереди
            line(g,
                    new Point2D(layout.broker.centerX(), layout.broker.y + layout.broker.h),
                    new Point2D(layout.queueBox.centerX(), layout.queueBox.y));
        } else {
            // связь брокера с узлом топика
            line(g,
                    new Point2D(layout.broker.centerX(), layout.broker.y + layout.broker.h),
                    new Point2D(layout.topicX, layout.topicY - layout.topicR));
            // линии топика ко всем подписчикам + стрелки
            for (Box consumer : layout.consumers) {
                Point2D to = consumer.leftCenter();
                Point2D from = layout.anchorOf(MessageTransfer.NODE_TOPIC, to);
                line(g, from, to);
                arrow(g, from, to);
            }
        }
    }

    /** Производитель: бокс с названием и счётчиком отправленных сообщений. */
    public static void drawProducer(GraphicsContext g, Box box, Producer producer) {
        roundBox(g, box, ColorManager.PRODUCER_FILL, ColorManager.PRODUCER_BORDER);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(ColorManager.TEXT);
        g.setFont(font(11, true));
        g.fillText(producer.getName(), box.centerX(), box.y + 14);
        if (box.h >= 38) {
            g.setFill(ColorManager.TEXT_DIM);
            g.setFont(font(9, false));
            g.fillText("отправлено: " + producer.getSentCount(), box.centerX(), box.y + box.h - 8);
        }
    }

    /** Потребитель: бокс с названием, счётчиком и индикатором обработки. */
    public static void drawConsumer(GraphicsContext g, Box box, Consumer consumer) {
        boolean busy = consumer.busy();
        roundBox(g, box, ColorManager.CONSUMER_FILL,
                busy ? ColorManager.PROGRESS_FILL : ColorManager.CONSUMER_BORDER);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(ColorManager.TEXT);
        g.setFont(font(11, true));
        g.fillText(consumer.getName(), box.centerX(), box.y + 14);

        if (busy && box.h >= 44) {
            // точка обрабатываемого сообщения внутри бокса
            g.setFill(ColorManager.colorOf(consumer.getCurrentMessage().getStatus()));
            double r = 5;
            g.fillOval(box.centerX() - r, box.y + 18, 2 * r, 2 * r);
        }
        if (box.h >= 38) {
            g.setFill(ColorManager.TEXT_DIM);
            g.setFont(font(9, false));
            g.fillText("обработано: " + consumer.getProcessedCount(), box.centerX(), box.y + box.h - 14);
        }
        if (busy) {
            // индикатор прогресса обработки
            double barW = box.w - 16;
            double barY = box.y + box.h - 7;
            g.setFill(ColorManager.PROGRESS_BACK);
            g.fillRect(box.x + 8, barY, barW, 4);
            g.setFill(ColorManager.PROGRESS_FILL);
            g.fillRect(box.x + 8, barY, barW * clamp(consumer.getProgress(), 0, 1), 4);
        }
    }

    /** Брокер: центральный бокс с подзаголовком текущего механизма. */
    public static void drawBroker(GraphicsContext g, Box box, String subtitle) {
        roundBox(g, box, ColorManager.BROKER_FILL, ColorManager.BROKER_BORDER);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(ColorManager.TEXT);
        g.setFont(font(12, true));
        g.fillText("Broker", box.centerX(), box.y + 24);
        g.setFill(ColorManager.TEXT_DIM);
        g.setFont(font(9.5, false));
        g.fillText(subtitle, box.centerX(), box.y + box.h - 12);
    }

    /** Очередь: контейнер с ячейками и ожидающими сообщениями. */
    public static void drawQueue(GraphicsContext g, Layout layout, MessageQueue queue) {
        Box box = layout.queueBox;
        if (box == null || queue == null) {
            return;
        }
        roundBox(g, box, ColorManager.QUEUE_FILL, ColorManager.QUEUE_BORDER);

        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(ColorManager.TEXT_DIM);
        g.setFont(font(9.5, false));
        g.fillText("Queue: " + queue.size() + "/" + queue.getCapacity(),
                box.centerX(), box.y + 13);

        double slot = layout.queueSlotSize;
        double cell = slot + 3;
        List<com.example.brokervisualizer.model.Message> messages = queue.snapshot();
        for (int i = 0; i < queue.getCapacity(); i++) {
            int row = i / layout.queuePerRow;
            int col = i % layout.queuePerRow;
            double sx = box.x + 7 + col * cell;
            double sy = box.y + 18 + row * cell;

            if (i < messages.size()) {
                // занятая ячейка — кружок ожидающего сообщения
                g.setFill(ColorManager.MESSAGE_WAITING);
                double r = Math.max(1.2, slot / 2 - 1.5);
                g.fillOval(sx + slot / 2 - r, sy + slot / 2 - r, 2 * r, 2 * r);
            } else {
                // свободная ячейка — контур
                g.setStroke(ColorManager.QUEUE_SLOT_BORDER);
                g.setLineWidth(1);
                g.strokeRect(sx, sy, slot, slot);
            }
        }
    }

    /** Топик: узел с подписями, от которого расходятся линии к подписчикам. */
    public static void drawTopic(GraphicsContext g, Layout layout, Topic topic) {
        if (topic == null || layout.topicR <= 0) {
            return;
        }
        int pending = 0;
        for (var subscription : topic.getSubscriptions()) {
            pending += subscription.pendingCount();
        }

        g.setFill(ColorManager.TOPIC_FILL);
        g.setStroke(ColorManager.TOPIC_BORDER);
        g.setLineWidth(2);
        g.fillOval(layout.topicX - layout.topicR, layout.topicY - layout.topicR,
                2 * layout.topicR, 2 * layout.topicR);
        g.strokeOval(layout.topicX - layout.topicR, layout.topicY - layout.topicR,
                2 * layout.topicR, 2 * layout.topicR);

        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(ColorManager.TEXT);
        g.setFont(font(9, true));
        g.fillText(topic.getName(), layout.topicX, layout.topicY + 3);

        // ожидающие доставки сообщения — точки вокруг узла топика
        if (pending > 0) {
            int shown = Math.min(pending, 12);
            g.setFill(ColorManager.MESSAGE_WAITING);
            for (int i = 0; i < shown; i++) {
                double angle = Math.toRadians(-90 + i * (360.0 / shown));
                double dx = Math.cos(angle) * (layout.topicR + 7);
                double dy = Math.sin(angle) * (layout.topicR + 7);
                g.fillOval(layout.topicX + dx - 3, layout.topicY + dy - 3, 6, 6);
            }
        }
        g.setFill(ColorManager.TEXT_DIM);
        g.setFont(font(9, false));
        g.fillText("подписчиков: " + topic.getSubscriptions().size()
                        + ", ожидается: " + pending,
                layout.topicX, layout.topicY + layout.topicR + 14);
    }

    // ======================================================================
    // Примитивы рисования
    // ======================================================================

    /** Скруглённый бокс компонента с рамкой. */
    private static void roundBox(GraphicsContext g, Box box, Color fill, Color border) {
        g.setFill(fill);
        g.fillRoundRect(box.x, box.y, box.w, box.h, ARC, ARC);
        g.setStroke(border);
        g.setLineWidth(1.8);
        g.strokeRoundRect(box.x, box.y, box.w, box.h, ARC, ARC);
    }

    private static void line(GraphicsContext g, Point2D from, Point2D to) {
        g.strokeLine(from.getX(), from.getY(), to.getX(), to.getY());
    }

    /** Небольшая стрелка, указывающая направление доставки. */
    private static void arrow(GraphicsContext g, Point2D from, Point2D to) {
        Point2D dir = to.subtract(from);
        double len = dir.magnitude();
        if (len < 14) {
            return; // слишком короткая линия — стрелка не поместится
        }
        Point2D unit = dir.multiply(1.0 / len);
        Point2D tip = to.subtract(unit.multiply(7));
        Point2D left = new Point2D(-unit.getY(), unit.getX());
        double baseW = 3.4;

        double[] xs = {
                tip.getX(),
                tip.getX() - unit.getX() * 7 + left.getX() * baseW,
                tip.getX() - unit.getX() * 7 - left.getX() * baseW
        };
        double[] ys = {
                tip.getY(),
                tip.getY() - unit.getY() * 7 + left.getY() * baseW,
                tip.getY() - unit.getY() * 7 - left.getY() * baseW
        };
        g.setFill(ColorManager.CONNECTION);
        g.fillPolygon(xs, ys, 3);
    }

    private static Font font(double size, boolean bold) {
        return Font.font("Segoe UI", bold ? javafx.scene.text.FontWeight.BOLD
                : javafx.scene.text.FontWeight.NORMAL, size);
    }
}
