package com.example.brokervisualizer.controller;

import com.example.brokervisualizer.config.SimulationConfig;
import com.example.brokervisualizer.graphics.SimulationCanvas;
import com.example.brokervisualizer.graphics.SimulationRenderer;
import com.example.brokervisualizer.simulation.SimulationManager;
import com.example.brokervisualizer.statistics.StatisticsController;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

/**
 * Основной контроллер главного окна приложения.
 *
 * Роль класса — сборка системы из частей и связывание элементов интерфейса
 * из MainView.fxml с контроллерами:
 *
 * - {@link SettingsController} читает настройки панели «Настройки»
 *   в {@link SimulationConfig};
 * - {@link SimulationController} обрабатывает команды «Старт/❚❚/↺/скорость»;
 * - {@link SimulationManager} исполняет симуляцию и владеет тактовым циклом;
 * - {@link StatisticsController} обновляет панель «Статистика»;
 * - {@link SimulationCanvas} + {@link SimulationRenderer} рисуют рабочую область.
 *
 * Алгоритмы симуляции и управления жизненным циклом в контроллере не
 * размещаются — он только соединяет перечисленные компоненты и организует
 * кадр: обновление статистики и перерисовка холста на каждый такт менеджера.
 */
public class MainController {

    // ---- Элементы интерфейса (MainView.fxml) -------------------------------

    @FXML
    private BorderPane rootPane;

    @FXML
    private HBox titleBar;

    @FXML
    private Pane canvasContainer;

    @FXML
    private Button startButton;

    @FXML
    private Button stopButton;

    @FXML
    private Button resetButton;

    @FXML
    private Button speedButton;

    @FXML
    private ComboBox<String> schemeComboBox;

    @FXML
    private Spinner<Integer> queueCapacitySpinner;

    @FXML
    private Spinner<Integer> producerCountSpinner;

    @FXML
    private Spinner<Integer> consumerCountSpinner;

    @FXML
    private Label sentCountLabel;

    @FXML
    private Label deliveredCountLabel;

    @FXML
    private Label queuedCountLabel;

    @FXML
    private Label lostCountLabel;

    @FXML
    private ListView<String> logListView;

    // ---- Части системы ------------------------------------------------------

    private SimulationConfig config;
    private SettingsController settingsController;
    private SimulationController simulationController;
    private SimulationManager manager;
    private StatisticsController statisticsController;
    private SimulationCanvas canvas;

    // ------------------------------------------------------------------
    // Инициализация
    // ------------------------------------------------------------------

    @FXML
    private void initialize() {
        config = new SimulationConfig();

        // настройки: чтение панели «Настройки» в SimulationConfig
        settingsController = new SettingsController(config,
                schemeComboBox,
                queueCapacitySpinner,
                producerCountSpinner,
                consumerCountSpinner);

        // исполнение симуляции: такт, движок, аниматор, журнал, статистика
        manager = new SimulationManager(config);

        // команды пользователя: старт/пауза/сброс/скорость + состояние кнопок
        simulationController = new SimulationController(manager,
                settingsController,
                startButton, stopButton, resetButton, speedButton);

        // изменения настроек передаются контроллеру симуляции
        settingsController.setSettingsListener(simulationController::applySettings);

        // панель статистики
        statisticsController = new StatisticsController(manager.getStatistics(),
                sentCountLabel, deliveredCountLabel, queuedCountLabel, lostCountLabel);

        // рабочая область: холст + координатор отрисовки
        SimulationRenderer renderer = new SimulationRenderer(manager);
        canvas = new SimulationCanvas(renderer);
        canvas.widthProperty().bind(canvasContainer.widthProperty());
        canvas.heightProperty().bind(canvasContainer.heightProperty());
        canvasContainer.getChildren().add(canvas);

        // хук кадра: статистика + перерисовка холста
        manager.setFrameHook(() -> {
            statisticsController.update(manager.getEngine().getCurrentQueuedCount());
            canvas.render();
        });

        // журнал событий: подключение списка и автопрокрутка к свежим записям
        logListView.setItems(manager.getLogger().getEntries());
        manager.getLogger().getEntries().addListener((ListChangeListener<String>) change -> {
            while (change.next()) {
                if (change.wasAdded() && !logListView.getItems().isEmpty()) {
                    logListView.scrollTo(logListView.getItems().size() - 1);
                }
            }
        });

        // первичная сборка сцены по настройкам по умолчанию
        simulationController.onReset();
    }

    // ------------------------------------------------------------------
    // Обработчики кнопок управления (делегация SimulationController)
    // ------------------------------------------------------------------

    @FXML
    private void onStart() {
        simulationController.onStart();
    }

    @FXML
    private void onStop() {
        simulationController.onStop();
    }

    @FXML
    private void onReset() {
        simulationController.onReset();
        // немедленное обновление панели статистики, не дожидаясь кадра
        statisticsController.refresh(manager.getEngine().getCurrentQueuedCount());
    }

    @FXML
    private void onSpeedChange() {
        simulationController.onSpeedChange();
    }

    // ------------------------------------------------------------------
    // Резервные обработчики рамки окна (не используются FXML на данном этапе,
    // окно работает со стандартной рамкой Windows)
    // ------------------------------------------------------------------

    private double xOffset;
    private double yOffset;

    @FXML
    private void onMinimize() {
        getStage().setIconified(true);
    }

    @FXML
    private void onMaximize() {
        Stage stage = getStage();
        stage.setMaximized(!stage.isMaximized());
    }

    @FXML
    private void onClose() {
        getStage().close();
    }

    @FXML
    private void onTitleBarPressed(MouseEvent event) {
        xOffset = event.getSceneX();
        yOffset = event.getSceneY();
    }

    @FXML
    private void onTitleBarDragged(MouseEvent event) {
        Stage stage = getStage();
        if (!stage.isMaximized()) {
            stage.setX(event.getScreenX() - xOffset);
            stage.setY(event.getScreenY() - yOffset);
        }
    }

    private Stage getStage() {
        return (Stage) rootPane.getScene().getWindow();
    }
}
