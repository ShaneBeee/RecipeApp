module com.github.shanebeee.recipeapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;
    requires java.net.http;
    requires java.prefs;
    requires java.desktop;
    requires org.slf4j;

    opens com.github.shanebeee.recipeapp to javafx.fxml;
    opens com.github.shanebeee.recipeapp.ui to javafx.fxml;
    opens com.github.shanebeee.recipeapp.model to com.fasterxml.jackson.databind;

    exports com.github.shanebeee.recipeapp;
    exports com.github.shanebeee.recipeapp.ui;
    exports com.github.shanebeee.recipeapp.model;
    exports com.github.shanebeee.recipeapp.ai;
    exports com.github.shanebeee.recipeapp.storage;
}
