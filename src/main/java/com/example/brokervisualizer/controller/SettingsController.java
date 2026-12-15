package com.example.brokervisualizer.controller;

import com.example.brokervisualizer.config.SimulationConfig;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory;

/**
 * Контроллер настроек симуляции.
 *
 * Отвечает за обработку параметров, задаваемых пользователем через панель
 * «Настройки» главного окна:
 * - выбор режима работы брокера (Queue / Topic) в выпадающем списке;
 * - количество производителей и потребителей, ёмкость очереди (спиннеры);
 *
 * После изменения любого параметра контроллер обновляет объект
 * {@link SimulationConfig}, чтобы остальные компоненты программы использовали
 * актуальные значения, и уведомляет слушателя {@link SettingsListener} —
 * им выступает {@code SimulationController}, решающий, что делать с изменением
 * (пересобрать сцену или отложить до сброса).
 *
 * Отдельно обрабатывается ручной ввод в editable-спиннерах: набранное значение
 * фиксируется по Enter и при потере фокуса, иначе оно осталось бы в поле
 * неприменённым.
 */
public class SettingsController {

    /** Слушатель изменений настроек. */
    public interface SettingsListener {
        void onSettingChanged(String description);
    }

    private final SimulationConfig config;

    private final ComboBox<String> schemeComboBox;
    private final Spinner<Integer> queueCapacitySpinner;
    private final Spinner<Integer> producerCountSpinner;
    private final Spinner<Integer> consumerCountSpinner;

    private SettingsListener listener;

    public SettingsController(SimulationConfig config,
                              ComboBox<String> schemeComboBox,
                              Spinner<Integer> queueCapacitySpinner,
                              Spinner<Integer> producerCountSpinner,
                              Spinner<Integer> consumerCountSpinner) {
        this.config = config;
        this.schemeComboBox = schemeComboBox;
        this.queueCapacitySpinner = queueCapacitySpinner;
        this.producerCountSpinner = producerCountSpinner;
        this.consumerCountSpinner = consumerCountSpinner;

        // --- выбор схемы брокера (Queue / Topic) ---
        schemeComboBox.getItems().setAll("Queue", "Topic");
        schemeComboBox.setValue("Queue");
        config.setMode(SimulationConfig.Mode.QUEUE);
        schemeComboBox.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue == null) {
                return;
            }
            config.setMode(newValue.equalsIgnoreCase("Topic")
                    ? SimulationConfig.Mode.TOPIC
                    : SimulationConfig.Mode.QUEUE);
            notify("выбран режим " + newValue);
        });

        // --- ёмкость очереди ---
        installCommitOnFocusLost(queueCapacitySpinner);
        queueCapacitySpinner.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                config.setQueueCapacity(newValue);
                notify("ёмкость очереди: " + newValue);
            }
        });

        // --- количество производителей ---
        installCommitOnFocusLost(producerCountSpinner);
        producerCountSpinner.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                config.setProducerCount(newValue);
                notify("производителей: " + newValue);
            }
        });

        // --- количество потребителей ---
        installCommitOnFocusLost(consumerCountSpinner);
        consumerCountSpinner.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                config.setConsumerCount(newValue);
                notify("потребителей: " + newValue);
            }
        });
    }

    /** Подключение слушателя изменений (после построения контроллера). */
    public void setSettingsListener(SettingsListener listener) {
        this.listener = listener;
    }

    /**
     * Включение/выключение элементов настроек. Пока симуляция идёт или стоит
     * на паузе, параметры менять нельзя — топология сцены уже построена.
     */
    public void setControlsEnabled(boolean enabled) {
        schemeComboBox.setDisable(!enabled);
        queueCapacitySpinner.setDisable(!enabled);
        producerCountSpinner.setDisable(!enabled);
        consumerCountSpinner.setDisable(!enabled);
    }

    /** Уведомление слушателя об изменении настройки. */
    private void notify(String description) {
        if (listener != null) {
            listener.onSettingChanged(description);
        }
    }

    // ------------------------------------------------------------------
    // Коммутация значений Spinner, вводимых вручную
    // ------------------------------------------------------------------

    /**
     * Editable-Spinner фиксирует набранное значение только по Enter или
     * стрелкам. Чтобы текст, набранный вручную, не терялся, коммитим редактор
     * при потере фокуса и по Enter.
     */
    private static void installCommitOnFocusLost(Spinner<Integer> spinner) {
        spinner.getEditor().setOnAction(event -> commitEditorValue(spinner));
        spinner.focusedProperty().addListener((obs, was, isNow) -> {
            if (!isNow) {
                commitEditorValue(spinner);
            }
        });
    }

    private static void commitEditorValue(Spinner<Integer> spinner) {
        IntegerSpinnerValueFactory factory =
                (IntegerSpinnerValueFactory) spinner.getValueFactory();
        String text = spinner.getEditor().getText();
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            value = spinner.getValue(); // вернуть корректное значение в поле
        }
        value = Math.max(factory.getMin(), Math.min(factory.getMax(), value));
        factory.setValue(value);
        spinner.getEditor().setText(String.valueOf(value));
    }
}
