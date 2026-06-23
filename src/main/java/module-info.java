module com.example.pf2sheet {
    // Dependencias externas que usamos
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.core;
    requires org.apache.commons.lang3;

    // JavaFX necesita acceso por reflection al controller principal
    // y a todos los controllers que usen @FXML
    opens com.example.pf2sheet to javafx.fxml;
    opens com.example.pf2sheet.controller to javafx.fxml;

    // Jackson necesita acceso por reflection a TODOS los modelos
    // que vaya a serializar/deserializar
    opens com.example.pf2sheet.model to com.fasterxml.jackson.databind;
    opens com.example.pf2sheet.model.character to com.fasterxml.jackson.databind;
    opens com.example.pf2sheet.model.Compendium to com.fasterxml.jackson.databind;
    opens com.example.pf2sheet.util to com.fasterxml.jackson.databind;

    // Paquetes visibles desde afuera del módulo
    exports com.example.pf2sheet;
    exports com.example.pf2sheet.model.character;
    exports com.example.pf2sheet.model.Compendium;
    exports com.example.pf2sheet.service;
    exports com.example.pf2sheet.util;
    exports com.example.pf2sheet.controller;
}