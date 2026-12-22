package models;

public class TransactionInput {
    private final String outputId;

    public TransactionInput(String outputId) {
        if (outputId == null || outputId.isEmpty()) {
            throw new IllegalArgumentException("L'identifiant de sortie ne peut pas etre vide.");
        }
        this.outputId = outputId;
    }

    public String getOutputId() {
        return outputId;
    }
}
