package com.example.brokervisualizer.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.scene.input.MouseEvent;

public class MainController {

    @FXML
    private BorderPane rootPane;

    @FXML
    private HBox titleBar;

    @FXML
    private Pane canvasContainer;

    private double xOffset;
    private double yOffset;

    @FXML
    private void initialize() {
        // РРЅРёС†РёР°Р»РёР·Р°С†РёСЏ РёРЅС‚РµСЂС„РµР№СЃР°
    }

    @FXML
    private void onStart() {
    }

    @FXML
    private void onStop() {
    }

    @FXML
    private void onReset() {
    }

    @FXML
    private void onSpeedChange() {
    }

    @FXML
    private void onMinimize() {
        Stage stage = getStage();
        stage.setIconified(true);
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

    @FXML
    private void onTitleBarClicked(MouseEvent event) {
        // Р—РґРµСЃСЊ РїРѕР·РґРЅРµРµ РјРѕР¶РЅРѕ СЂРµР°Р»РёР·РѕРІР°С‚СЊ РґРІРѕР№РЅРѕР№ С‰РµР»С‡РѕРє
        // РґР»СЏ СЂР°Р·РІРѕСЂР°С‡РёРІР°РЅРёСЏ Рё РІРѕСЃСЃС‚Р°РЅРѕРІР»РµРЅРёСЏ РѕРєРЅР°.
    }

    private Stage getStage() {
        return (Stage) rootPane.getScene().getWindow();
    }
}
