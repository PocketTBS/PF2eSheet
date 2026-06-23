package com.example.pf2sheet.controller;

import com.example.pf2sheet.model.character.PlayerCharacter;
import com.example.pf2sheet.service.CompendiumService;
import javafx.fxml.FXML;

public class MainController {

    // El personaje activo en la hoja
    private PlayerCharacter character = new PlayerCharacter();

    // Referencia al compendio para poblar dropdowns y búsquedas
    private final CompendiumService compendium = CompendiumService.getInstance();

    /**
     * JavaFX llama este método automáticamente después de cargar el FXML.
     * Aquí inicializamos los componentes de la UI con los datos del personaje.
     */
    @FXML
    public void initialize() {
        // Por ahora vacío — aquí iremos conectando cada panel
        // a medida que construyamos el FXML
    }

    // ── Acceso al personaje activo ────────────────────────────

    public PlayerCharacter getCharacter() {
        return character;
    }

    public void setCharacter(PlayerCharacter character) {
        this.character = character;
    }
}