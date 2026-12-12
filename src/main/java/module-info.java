module com.example.demo {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires javafx.base;
    requires javafx.graphics;
    requires java.net.http;
    requires jdk.httpserver;
    requires org.json;

    opens com.example.demo;
    exports com.example.demo;
}