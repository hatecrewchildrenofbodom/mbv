package com.example.brokervisualizer;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Точка входа в приложение.
 *
 * Класс отвечает только за запуск JavaFX и подготовку главного окна:
 * загрузка разметки MainView.fxml, создание Scene, подбор размеров окна
 * под доступную область экрана. Никакой логики передачи сообщений здесь нет.
 *
 * Вся дальнейшая инициализация (рабочая область, симуляция, статистика,
 * журнал) выполняется контроллером MainController при загрузке FXML.
 */
public class Main extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/MainView.fxml")
        );

        Scene scene = new Scene(loader.load());

        // определяем доступную область экрана (без панели задач),
        // чтобы окно гарантированно поместилось на любом мониторе
        javafx.geometry.Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
        double width = Math.min(1000, screenBounds.getWidth() * 0.85);
        double height = Math.min(700, screenBounds.getHeight() * 0.85);

        stage.setScene(scene);
        stage.setTitle("Message Broker Visualizer");
        stage.setMinWidth(800);
        stage.setMinHeight(550);
        stage.setWidth(width);
        stage.setHeight(height);
        stage.centerOnScreen();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
