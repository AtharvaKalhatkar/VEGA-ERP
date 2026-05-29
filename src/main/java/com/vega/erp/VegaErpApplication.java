package com.vega.erp;

import com.vega.erp.ui.JavaFxApplication;
import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
public class VegaErpApplication {

    public static void main(String[] args) {
        // Fix for PostgreSQL 16 dropping Asia/Calcutta support
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
        
        // We launch the JavaFX application, which in turn will bootstrap Spring Boot.
        Application.launch(JavaFxApplication.class, args);
    }

}
