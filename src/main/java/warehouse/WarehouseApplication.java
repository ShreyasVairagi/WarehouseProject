package warehouse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;


@SpringBootApplication
public class WarehouseApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context =
                SpringApplication.run(WarehouseApplication.class, args);

        boolean consoleEnabled = context.getEnvironment()
                .getProperty("app.console.enabled", Boolean.class, true);

        if (consoleEnabled) {
            Main main = context.getBean(Main.class);
            main.start();
        }
    }
}