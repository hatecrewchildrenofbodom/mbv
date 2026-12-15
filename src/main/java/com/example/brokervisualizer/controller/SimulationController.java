package com.example.brokervisualizer.controller;

import com.example.brokervisualizer.config.SimulationConfig;
import com.example.brokervisualizer.events.SimulationEvent;
import com.example.brokervisualizer.simulation.SimulationManager;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;

import java.util.Locale;

/**
 * Контроллер управления симуляцией.
 *
 * Отвечает за обработку действий пользователя, связанных непосредственно
 * с управлением моделированием: запуск, приостановка/продолжение, сброс
 * и изменение скорости воспроизведения. Для выполнения этих операций
 * контроллер обращается к {@link SimulationManager}: задаёт состояние
 * исполнения (примитивы beginXxx), пересобирает сцену и фиксирует каждое
 * действие в журнале событий.
 *
 * Здесь же решается судьба изменений настроек, поступающих от
 * {@link SettingsController}: пока симуляция в простое — сцена пересобирается
 * сразу; на ходу изменение только фиксируется в журнале.
 *
 * Дополнительно контроллер поддерживает актуальное состояние элементов
 * управления: доступность кнопок «Старт»/«❚❚», подпись кнопки скорости и
 * блокировку настроек на время работы симуляции.
 */
public class SimulationController {

    /** Доступные множители скорости и текущий индекс в этом наборе. */
    private static final double[] SPEEDS = {0.5, 1, 2, 4, 8};

    private final SimulationManager manager;
    private final SettingsController settingsController;

    private final Button startButton;
    private final Button stopButton;
    private final Button resetButton;
    private final Button speedButton;

    private int speedIndex = 1; // старт с 1x — совпадает с текстом кнопки из FXML

    public SimulationController(SimulationManager manager,
                                SettingsController settingsController,
                                Button startButton,
                                Button stopButton,
                                Button resetButton,
                                Button speedButton) {
        this.manager = manager;
        this.settingsController = settingsController;
        this.startButton = startButton;
        this.stopButton = stopButton;
        this.resetButton = resetButton;
        this.speedButton = speedButton;
        updateControls();
    }

    // ------------------------------------------------------------------
    // Команды пользователя
    // ------------------------------------------------------------------

    /**
     * «▶ Старт». Из простоя запускает новый прогон (сцена уже собрана при
     * сбросе/инициализации), из паузы — продолжает выполнение.
     */
    public void onStart() {
        SimulationManager.State state = manager.getState();
        if (state == SimulationManager.State.RUNNING) {
            return;
        }
        if (state == SimulationManager.State.IDLE) {
            manager.getLogger().log(0, SimulationEvent.Type.SIM_STARTED,
                    "Симуляция", "старт: " + sceneParams());
        } else {
            manager.getLogger().log(manager.getEngine().getSimTime(),
                    SimulationEvent.Type.SIM_RESUMED,
                    "Симуляция", "продолжение после паузы");
        }
        manager.beginRun();
        updateControls();
    }

    /**
     * «❚❚» — переключатель «идёт ↔ пауза»: на ходу приостанавливает,
     * на паузе продолжает.
     */
    public void onStop() {
        if (manager.getState() == SimulationManager.State.RUNNING) {
            manager.getLogger().log(manager.getEngine().getSimTime(),
                    SimulationEvent.Type.SIM_PAUSED, "Симуляция",
                    "пауза (модельное время " + formatTime(manager.getEngine().getSimTime()) + ")");
            manager.beginPause();
        } else if (manager.getState() == SimulationManager.State.PAUSED) {
            onStart();
        }
        updateControls();
    }

    /**
     * «↺ Сброс»: остановка, очистка статистики, журнала и анимации,
     * пересборка сцены согласно текущим настройкам. После сброса пользователь
     * видит статичную топологию и может снова нажать «Старт».
     */
    public void onReset() {
        manager.rebuildScene();
        manager.getLogger().log(0, SimulationEvent.Type.SIM_RESET,
                "Симуляция", sceneParams());
        updateControls();
    }

    /** Кнопка скорости: циклическое переключение 0.5x → 1x → 2x → 4x → 8x. */
    public void onSpeedChange() {
        speedIndex = (speedIndex + 1) % SPEEDS.length;
        double speed = SPEEDS[speedIndex];
        manager.applySpeed(speed);
        manager.getLogger().log(manager.getEngine().getSimTime(),
                SimulationEvent.Type.SPEED_CHANGED, "Симуляция",
                "скорость воспроизведения: " + formatSpeed(speed) + "x");
        speedButton.setText("Скорость: " + formatSpeed(speed) + "x");
    }

    /**
     * Реакция на изменение настройки (уведомление приходит от
     * {@link SettingsController}). В простое сцена пересобирается немедленно;
     * во время работы изменение фиксируется в журнале — применить его можно
     * будет только после сброса.
     */
    public void applySettings(String what) {
        if (manager.getState() == SimulationManager.State.IDLE) {
            manager.rebuildScene();
            manager.getLogger().log(0, SimulationEvent.Type.SIM_RESET,
                    "Симуляция", sceneParams());
            manager.getLogger().log(0, SimulationEvent.Type.CONFIG_CHANGED,
                    "Настройки", what);
        } else {
            manager.getLogger().log(manager.getEngine().getSimTime(),
                    SimulationEvent.Type.CONFIG_CHANGED, "Настройки",
                    what + " (применится после сброса)");
        }
        updateControls();
    }

    // ------------------------------------------------------------------
    // Состояние элементов управления
    // ------------------------------------------------------------------

    /**
     * Обновляет доступность и подписи кнопок согласно состоянию симуляции:
     * - IDLE: доступен «Старт», настройки редактируются;
     * - RUNNING: доступна «❚❚» (пауза), настройки заблокированы;
     * - PAUSED: доступен «Старт» (продолжить) и «❚❚» (продолжить).
     */
    public void updateControls() {
        SimulationManager.State state = manager.getState();

        startButton.setDisable(state == SimulationManager.State.RUNNING);
        stopButton.setDisable(state == SimulationManager.State.IDLE);

        boolean paused = state == SimulationManager.State.PAUSED;
        stopButton.setText(paused ? "▶" : "❚❚");
        stopButton.setTooltip(new Tooltip(paused ? "Продолжить" : "Приостановить"));

        // кнопка «↺ Сброс» активна в любом состоянии
        settingsController.setControlsEnabled(state == SimulationManager.State.IDLE);
    }

    // ------------------------------------------------------------------
    // Форматирование строк журнала
    // ------------------------------------------------------------------

    /** Параметры текущей сцены одной строкой (для записей журнала). */
    private String sceneParams() {
        SimulationConfig config = manager.getConfig();
        StringBuilder details = new StringBuilder("режим ")
                .append(config.getMode() == SimulationConfig.Mode.QUEUE ? "Queue" : "Topic")
                .append(", производителей ").append(config.getProducerCount())
                .append(", потребителей ").append(config.getConsumerCount());
        if (config.getMode() == SimulationConfig.Mode.QUEUE) {
            details.append(", ёмкость очереди ").append(config.getQueueCapacity());
        }
        return details.toString();
    }

    /** Формат множителя: целые без дробной части, 0.5 — с ней. */
    private static String formatSpeed(double speed) {
        return speed == Math.floor(speed)
                ? String.valueOf((long) speed)
                : String.valueOf(speed);
    }

    /** Формат модельного времени для записей журнала. */
    private static String formatTime(double seconds) {
        return String.format(Locale.US, "%.1fs", seconds);
    }
}
