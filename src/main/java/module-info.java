module org.example.demo {
    requires javafx.controls;
    requires javafx.fxml;

    exports test;
    opens test to javafx.fxml;
}