package edu.neumont.rawmilkclub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** one face of a card. single-faced cards only use faceOne on Card. */
@Embeddable
public class CardFace {

    private String name;
    private String manaCost;
    private String typeLine;

    @Column(columnDefinition = "text")
    private String oracleText;

    protected CardFace() {
    }

    public CardFace(String name, String manaCost, String typeLine, String oracleText) {
        this.name = name;
        this.manaCost = manaCost;
        this.typeLine = typeLine;
        this.oracleText = oracleText;
    }

    public String getName() { return name; }
    public String getManaCost() { return manaCost; }
    public String getTypeLine() { return typeLine; }
    public String getOracleText() { return oracleText; }
}