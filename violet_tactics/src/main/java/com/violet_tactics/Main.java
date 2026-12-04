package com.violet_tactics;

import java.io.IOException;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.web.WebView;
import javafx.scene.web.WebEngine;
import javafx.stage.Stage;
import netscape.javascript.JSObject;
import javafx.concurrent.Worker;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws IOException {

        WebView webView = new WebView();
        webView.setContextMenuEnabled(false);
        WebEngine engine = webView.getEngine();
        JavaBridge bridge = new JavaBridge(engine);
        TurnHandler turnButler = new TurnHandler(bridge);
        
        engine.getLoadWorker().stateProperty().addListener(
            (observable, oldState, newState) -> {
                if (newState == Worker.State.SUCCEEDED) {
                    try {
                        JSObject window = (JSObject) engine.executeScript("window");
                        window.setMember("gameBridge", bridge);
                        window.setMember("turnHandler", turnButler);
                        turnButler.testRun();
                    } catch (IOException ex) {
                        System.getLogger(Main.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
                    }
                }
            }
        );

        engine.load(getClass().getResource(
            "/com/violet_tactics/ui/index.html"
        ).toExternalForm());

        Scene scene = new Scene(webView, 1000, 700);

        stage.setTitle("violet_tactics");
        stage.setScene(scene);
        stage.setFullScreenExitHint("");
        stage.setMinWidth(600);
        stage.setMinHeight(400);
        stage.setFullScreen(true);

        stage.setOnShown(event -> webView.requestFocus());
        stage.show();
    
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.F11) {
                stage.setFullScreen(!stage.isFullScreen());
            } else if (event.getCode() == javafx.scene.input.KeyCode.F5) {
                engine.reload();
            }
        });

    }

    public static void main(String[] args) {
        launch(args);
    }
}
