package com.example.brokervisualizer.graphics;

import com.example.brokervisualizer.model.Producer;
import com.example.brokervisualizer.model.Consumer;
import com.example.brokervisualizer.model.queue.MessageQueue;
import com.example.brokervisualizer.model.topic.Topic;
import com.example.brokervisualizer.simulation.SimulationEngine;
import com.example.brokervisualizer.simulation.SimulationManager;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.TextAlignment;

/**
 * Общий координатор отрисовки состояния симуляции.
 *
 * Каждый кадр класс превращает текущее состояние механизма симуляции в
 * графическое представление рабочей области:
 *
 * 1. фон и декоративная сетка;
 * 2. соединительные линии (нижний слой);
 * 3. очередь или топик под брокером;
 * 4. брокер, производители и потребители;
 * 5. анимация сообщений и эффектов (верхний слой).
 *
 * Такой порядок гарантирует, что компоненты не перекрывают важную информацию,
 * а летящие сообщения всегда видны поверх линий и боксов.
 */
public class SimulationRenderer {

    private final SimulationManager manager;

    public SimulationRenderer(SimulationManager manager) {
        this.manager = manager;
    }

    /** Отрисовка всего кадра рабочей области размером width × height. */
    public void render(GraphicsContext g, double width, double height) {
        drawBackground(g, width, height);

        SimulationEngine engine = manager.getEngine();
        if (engine == null) {
            return;
        }
        if (width < 80 || height < 60) {
            return; // слишком маленькая область — рисовать нечего
        }

        // раскладка пересчитывается каждый кадр — окно может менять размеры
        int capacity = engine.getMainQueue() != null
                ? engine.getMainQueue().getCapacity()
                : engine.getConfig().getQueueCapacity();
        ComponentRenderer.Layout layout = ComponentRenderer.computeLayout(
                width, height,
                engine.getProducers().size(),
                engine.getConsumers().size(),
                engine.getConfig().getMode(),
                capacity);

        // --- нижний слой: связи ---
        ComponentRenderer.drawConnections(g, layout);

        // --- очередь или топик под брокером ---
        if (engine.isQueueMode()) {
            MessageQueue queue = engine.getMainQueue();
            ComponentRenderer.drawQueue(g, layout, queue);
        } else {
            Topic topic = engine.getMainTopic();
            ComponentRenderer.drawTopic(g, layout, topic);
        }

        // --- компоненты ---
        ComponentRenderer.drawBroker(g, layout.broker, brokerSubtitle(engine));
        for (Producer producer : engine.getProducers()) {
            if (producer.getIndex() < layout.producers.size()) {
                ComponentRenderer.drawProducer(g, layout.producers.get(producer.getIndex()),
                        producer);
            }
        }
        for (Consumer consumer : engine.getConsumers()) {
            if (consumer.getIndex() < layout.consumers.size()) {
                ComponentRenderer.drawConsumer(g, layout.consumers.get(consumer.getIndex()),
                        consumer);
            }
        }

        // --- верхний слой: сообщения и эффекты ---
        manager.getAnimator().draw(g, layout);
    }

    /** Подзаголовок брокера: что сейчас внутри — очередь или топик. */
    private static String brokerSubtitle(SimulationEngine engine) {
        if (engine.isQueueMode()) {
            MessageQueue queue = engine.getMainQueue();
            return queue == null ? "Queue" : queue.getName() + ": " + queue.size() + "/" + queue.getCapacity();
        }
        Topic topic = engine.getMainTopic();
        return topic == null ? "Topic" : topic.getName();
    }

    /** Фон рабочей области: заливка и едва заметная сетка. */
    private static void drawBackground(GraphicsContext g, double width, double height) {
        g.setFill(ColorManager.BACKGROUND);
        g.fillRect(0, 0, width, height);

        g.setStroke(ColorManager.GRID_LINE);
        g.setLineWidth(1);
        double step = 34;
        for (double x = step; x < width; x += step) {
            g.strokeLine(x, 0, x, height);
        }
        for (double y = step; y < height; y += step) {
            g.strokeLine(0, y, width, y);
        }
    }
}
