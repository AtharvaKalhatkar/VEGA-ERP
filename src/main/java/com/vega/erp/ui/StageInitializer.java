package com.vega.erp.ui;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class StageInitializer implements ApplicationListener<StageReadyEvent> {

    @Value("classpath:/fxml/Main.fxml")
    private Resource mainFxml;

    private final String applicationTitle = "VEGA ERP - India's Smartest Business OS";
    private final ApplicationContext applicationContext;

    public StageInitializer(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public void onApplicationEvent(StageReadyEvent event) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(mainFxml.getURL());
            fxmlLoader.setControllerFactory(aClass -> applicationContext.getBean(aClass));
            Parent root = fxmlLoader.load();

            Stage stage = event.getStage();
            Scene scene = new Scene(root, 1280, 800);
            
            // Add custom styling
            scene.getStylesheets().add(getClass().getResource("/css/application.css").toExternalForm());
            
            stage.setTitle(applicationTitle);
            stage.setScene(scene);
            stage.setMaximized(true); // Default to full screen for ERP
            // To set an icon: stage.getIcons().add(new Image(getClass().getResourceAsStream("/vega-icon.png")));
            stage.show();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
