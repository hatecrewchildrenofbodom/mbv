package com.example.brokervisualizer.graphics;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;

/**
 * Графическая поверхность, на которой отображается моделируемая система.
 *
 * Наследуется от JavaFX {@link Canvas} и предоставляет {@link GraphicsContext}
 * для рисования. Сам класс намеренно тонкий: размеры привязываются к контейнеру
 * рабочей области (см. MainController), а вся отрисовка делегируется
 * {@link SimulationRenderer}, который координирует отдельные части
 * ({@link ComponentRenderer}, {@link MessageAnimator}).
 *
 * Метод {@link #render()} вызывается каждый кадр из тактового цикла
 * SimulationManager через хук, установленный контроллером.
 */
public class SimulationCanvas extends Canvas {

    private final SimulationRenderer renderer;

    public SimulationCanvas(SimulationRenderer renderer) {
        this.renderer = renderer;
    }

    /** Полная перерисовка рабочей области по текущему состоянию симуляции. */
    public void render() {
        GraphicsContext g = getGraphicsContext2D();
        renderer.render(g, getWidth(), getHeight());
    }
}
