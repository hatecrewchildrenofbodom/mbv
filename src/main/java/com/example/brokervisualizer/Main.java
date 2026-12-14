
package com.example.brokervisualizer;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;

import java.io.IOException;

public class Main extends Application {

    @Override
public void start(Stage stage) throws IOException {
    FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/fxml/MainView.fxml")
    );

    Scene scene = new Scene(loader.load());

    Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();

    stage.setScene(scene);

    // РћСЃС‚Р°РІР»СЏРµРј РЅРµР±РѕР»СЊС€РёРµ РѕС‚СЃС‚СѓРїС‹ РѕС‚ РєСЂР°С‘РІ СЌРєСЂР°РЅР°
    // stage.setWidth(screenBounds.getWidth() * 0.9);
    // stage.setHeight(screenBounds.getHeight() * 0.9);
    stage.setTitle("Message Broker Visualizer");

    stage.setMinWidth(800);
    stage.setMinHeight(550);

    stage.centerOnScreen();
    stage.show();
}

    public static void main(String[] args) {
        launch(args);
    }
}
