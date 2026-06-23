package com.example.pf2sheet;

import com.example.pf2sheet.service.CompendiumService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class SheetApp extends Application {
    @Override
    public void init() {
        // Construye el índice en un hilo de fondo
        // ANTES de que aparezca la ventana principal
        Thread indexThread = new Thread(() ->
                CompendiumService.getInstance().initialize()
        );
        indexThread.setDaemon(true);
        indexThread.setName("compendium-index");
        indexThread.start();
    }

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader fxmlLoader = new FXMLLoader(
                SheetApp.class.getResource("main-view.fxml")
        );
        Scene scene = new Scene(fxmlLoader.load(), 1280, 800);
        stage.setTitle("PF2Sheet");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
