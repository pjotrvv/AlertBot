package nl.hu.s3.alertbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AlertBotApplication {

    public static void main(String[] args) {
        var app = new SpringApplication(AlertBotApplication.class);
        app.setLogStartupInfo(true);
        app.run(args);
    }
}
