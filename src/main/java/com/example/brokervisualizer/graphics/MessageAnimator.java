package com.example.brokervisualizer.graphics;

import com.example.brokervisualizer.simulation.MessageTransfer;
import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Анимация сообщений во время симуляции.
 *
 * Аниматор хранит активные передачи {@link MessageTransfer}, продвигает их
 * прогресс по модельному времени и рисует сообщения в точке интерполяции
 * между узлом-источником и узлом-приёмником. Координаты узлов берутся из
 * текущей раскладки {@link ComponentRenderer.Layout}, поэтому передача корректно
 * «догоняет» компоненты даже при изменении размеров окна.
 *
 * Дополнительно аниматор рисует короткоживущие визуальные эффекты:
 * «поп» при успешной обработке сообщения и красную вспышку при потере.
 *
 * Когда передача завершается, аниматор передаёт её обработчику завершения
 * (механизму симуляции), который применяет последствия прибытия сообщения.
 */
public class MessageAnimator {

    /** Обработчик завершившихся передач (реализуется SimulationEngine). */
    public interface CompletionHandler {
        void onTransferCompleted(MessageTransfer transfer);
    }

    /** Тип краткоживущего визуального эффекта в точке узла. */
    public enum EffectType {
        /** Зелёный расходящийся круг при успешной обработке сообщения. */
        PROCESSED_POP,
        /** Красная затухающая вспышка при потере сообщения. */
        LOST_BURST
    }

    /** Внутреннее описание активного эффекта. */
    private static final class Effect {
        final String nodeKey;
        final EffectType type;
        final double durationSec;
        double elapsed;

        Effect(String nodeKey, EffectType type, double durationSec) {
            this.nodeKey = nodeKey;
            this.type = type;
            this.durationSec = durationSec;
        }
    }

    /** Радиус летящего сообщения. */
    private static final double MESSAGE_RADIUS = 6.5;
    /** Длительность эффектов, с модельного времени. */
    private static final double EFFECT_DURATION = 0.7;

    private final List<MessageTransfer> transfers = new ArrayList<>();
    private final List<Effect> effects = new ArrayList<>();
    private CompletionHandler completionHandler;

    public void setCompletionHandler(CompletionHandler completionHandler) {
        this.completionHandler = completionHandler;
    }

    /** Регистрирует новую передачу (движок сообщил о отправке сообщения). */
    public void addTransfer(MessageTransfer transfer) {
        transfers.add(transfer);
    }

    /** Запускает визуальный эффект в центре указанного узла. */
    public void addEffect(String nodeKey, EffectType type) {
        effects.add(new Effect(nodeKey, type, EFFECT_DURATION));
    }

    /**
     * Продвижение анимации по модельному времени.
     *
     * Важно: завершённые передачи сначала собираются, потом удаляются и
     * только затем передаются обработчику — обработчик может создать новые
     * передачи (например, fan-out рассылку топика) без риска испортить
     * итерацию по списку активных передач.
     */
    public void update(double dt) {
        List<MessageTransfer> finished = null;
        for (MessageTransfer transfer : transfers) {
            transfer.update(dt);
            if (transfer.isCompleted()) {
                if (finished == null) {
                    finished = new ArrayList<>();
                }
                finished.add(transfer);
            }
        }
        if (finished != null && !finished.isEmpty()) {
            transfers.removeAll(finished);
            if (completionHandler != null) {
                for (MessageTransfer transfer : finished) {
                    completionHandler.onTransferCompleted(transfer);
                }
            }
        }

        Iterator<Effect> iterator = effects.iterator();
        while (iterator.hasNext()) {
            Effect effect = iterator.next();
            effect.elapsed += dt;
            if (effect.elapsed >= effect.durationSec) {
                iterator.remove();
            }
        }
    }

    /** Отрисовка эффектов и всех активных передач поверх компонентов сцены. */
    public void draw(GraphicsContext g, ComponentRenderer.Layout layout) {
        for (Effect effect : effects) {
            drawEffect(g, layout, effect);
        }
        for (MessageTransfer transfer : transfers) {
            drawTransfer(g, layout, transfer);
        }
    }

    /** Полёт сообщения: интерполяция с плавным замедлением в конце пути. */
    private void drawTransfer(GraphicsContext g, ComponentRenderer.Layout layout,
                              MessageTransfer transfer) {
        // два прохода: для окружности топика нужна точка направления,
        // которая, в свою очередь, зависит от противоположного конца пути
        Point2D dst = layout.anchorOf(transfer.getToKey(), null);
        Point2D src = layout.anchorOf(transfer.getFromKey(), dst);
        dst = layout.anchorOf(transfer.getToKey(), src);

        double p = smoothStep(clamp(transfer.getProgress(), 0, 1));
        Point2D pos = src.interpolate(dst, p);

        Color color = ColorManager.colorOf(transfer.getMessage().getStatus());

        // мягкое свечение вокруг сообщения
        g.setGlobalAlpha(0.18);
        g.setFill(color);
        g.fillOval(pos.getX() - MESSAGE_RADIUS - 5, pos.getY() - MESSAGE_RADIUS - 5,
                2 * (MESSAGE_RADIUS + 5), 2 * (MESSAGE_RADIUS + 5));
        g.setGlobalAlpha(0.35);
        g.fillOval(pos.getX() - MESSAGE_RADIUS - 2, pos.getY() - MESSAGE_RADIUS - 2,
                2 * (MESSAGE_RADIUS + 2), 2 * (MESSAGE_RADIUS + 2));
        g.setGlobalAlpha(1.0);

        // само сообщение
        g.fillOval(pos.getX() - MESSAGE_RADIUS, pos.getY() - MESSAGE_RADIUS,
                2 * MESSAGE_RADIUS, 2 * MESSAGE_RADIUS);
        g.setStroke(ColorManager.TEXT);
        g.setLineWidth(1);
        g.strokeOval(pos.getX() - MESSAGE_RADIUS, pos.getY() - MESSAGE_RADIUS,
                2 * MESSAGE_RADIUS, 2 * MESSAGE_RADIUS);
    }

    private void drawEffect(GraphicsContext g, ComponentRenderer.Layout layout, Effect effect) {
        Point2D center = layout.centerOf(effect.nodeKey);
        double q = clamp(effect.elapsed / effect.durationSec, 0, 1);

        if (effect.type == EffectType.PROCESSED_POP) {
            // расходящееся зелёное кольцо — «сообщение обработано»
            double radius = 8 + 16 * q;
            g.setGlobalAlpha(1 - q);
            g.setStroke(ColorManager.MESSAGE_PROCESSED);
            g.setLineWidth(2.5);
            g.strokeOval(center.getX() - radius, center.getY() - radius,
                    2 * radius, 2 * radius);
        } else {
            // красная вспышка — «сообщение потеряно»
            double radius = 6 + 18 * q;
            g.setGlobalAlpha((1 - q) * 0.8);
            g.setFill(ColorManager.MESSAGE_LOST);
            g.fillOval(center.getX() - radius, center.getY() - radius,
                    2 * radius, 2 * radius);
        }
        g.setGlobalAlpha(1.0);
    }

    /** Сброс всей анимации (сброс симуляции). */
    public void clear() {
        transfers.clear();
        effects.clear();
    }

    /** Плавное замедление: то же движение, но с «физичным» разгоном и торможением. */
    private static double smoothStep(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
