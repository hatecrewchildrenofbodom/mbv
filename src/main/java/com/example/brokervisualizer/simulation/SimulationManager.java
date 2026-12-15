package com.example.brokervisualizer.simulation;

import com.example.brokervisualizer.config.SimulationConfig;
import com.example.brokervisualizer.events.EventLogger;
import com.example.brokervisualizer.graphics.MessageAnimator;
import com.example.brokervisualizer.statistics.SimulationStatistics;
import javafx.animation.AnimationTimer;

/**
 * Исполнительный механизм симуляции.
 *
 * Класс владеет тактовым циклом на базе {@link AnimationTimer} и связывает
 * части системы воедино:
 *
 *   каждый кадр: dt = реальное время кадра;
 *                dtSim = dt * множитель скорости;
 *                engine.update(dtSim); animator.update(dtSim);
 *                frameHook (обновление статистики и перерисовка холста).
 *
 * Здесь сосредоточена только «механика» исполнения: хранение компонентов
 * (движок, аниматор, статистика, журнал), такт цикла, примитивные переходы
 * состояния и пересборка сцены. Вся пользовательская семантика — значения
 * команд (старт/пауза/сброс), записи в журнал о действиях пользователя,
 * переключение скорости — вынесена в {@code SimulationController}, который
 * пользуется примитивами этого класса. Такое разделение не смешивает
 * управление приложением с алгоритмами передачи сообщений.
 *
 * Весь цикл исполняется на JavaFX Application Thread, поэтому модели,
 * аниматор и элементы интерфейса можно менять без синхронизации.
 */
public class SimulationManager {

    /** Состояние жизненного цикла симуляции. */
    public enum State {
        /** Сцена собрана, симуляция не идёт (или уже остановлена сбросом). */
        IDLE,
        /** Симуляция выполняется. */
        RUNNING,
        /** Симуляция приостановлена (кнопка «❚❚»). */
        PAUSED
    }

    /** Хук, вызываемый каждый кадр после шага симуляции (отрисовка + статистика). */
    public interface FrameHook {
        void onFrame();
    }

    private final SimulationConfig config;
    private final SimulationStatistics statistics = new SimulationStatistics();
    private final EventLogger logger = new EventLogger();
    private final MessageAnimator animator = new MessageAnimator();
    private final SimulationEngine engine;
    private final AnimationTimer timer;

    private State state = State.IDLE;

    /** Множитель скорости воспроизведения (0.5x..8x). */
    private double speedMultiplier = 1.0;

    private FrameHook frameHook;
    private long lastNanoTime;

    public SimulationManager(SimulationConfig config) {
        this.config = config;

        this.engine = new SimulationEngine(config, statistics, logger);

        // связываем движок с аниматором: передачи движка — в аниматор,
        // завершённые передачи аниматора — обратно в движок,
        // визуальные эффекты (потеря/обработка) — в аниматор
        engine.setTransferSink(animator::addTransfer);
        animator.setCompletionHandler(engine::onTransferCompleted);
        engine.setVisualSink(animator::addEffect);

        this.timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                // первый кадр после старта таймера — без шага
                double dt = lastNanoTime == 0 ? 0 : (now - lastNanoTime) / 1_000_000_000.0;
                lastNanoTime = now;

                if (state == State.RUNNING && dt > 0) {
                    double dtSim = dt * speedMultiplier;
                    engine.update(dtSim);
                    animator.update(dtSim);
                }
                if (frameHook != null) {
                    frameHook.onFrame();
                }
            }
        };
        timer.start();
    }

    // ------------------------------------------------------------------
    // Примитивы управления — семантику команд задаёт SimulationController
    // ------------------------------------------------------------------

    /** Перевод исполнения в состояние «идёт». */
    public void beginRun() {
        state = State.RUNNING;
    }

    /** Перевод исполнения в состояние «пауза» (сцена и статистика сохраняются). */
    public void beginPause() {
        state = State.PAUSED;
    }

    /** Перевод исполнения в состояние «простой». */
    public void beginIdle() {
        state = State.IDLE;
    }

    /** Применение нового множителя скорости (действует на последующие кадры). */
    public void applySpeed(double multiplier) {
        this.speedMultiplier = multiplier;
        config.setSpeedMultiplier(multiplier);
    }

    /**
     * Пересборка сцены: остановка исполнения, очистка статистики, журнала и
     * анимации, повторное создание топологии согласно текущей конфигурации.
     */
    public void rebuildScene() {
        state = State.IDLE;
        statistics.reset();
        logger.clear();
        animator.clear();
        engine.reset();
    }

    // ------------------------------------------------------------------
    // Доступ для контроллеров и графической части
    // ------------------------------------------------------------------

    public void setFrameHook(FrameHook frameHook) {
        this.frameHook = frameHook;
    }

    public State getState() {
        return state;
    }

    public SimulationEngine getEngine() {
        return engine;
    }

    public MessageAnimator getAnimator() {
        return animator;
    }

    public SimulationStatistics getStatistics() {
        return statistics;
    }

    public EventLogger getLogger() {
        return logger;
    }

    public SimulationConfig getConfig() {
        return config;
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }
}
