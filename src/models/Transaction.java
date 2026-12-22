package models;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import utils.CryptoUtil;

public class Transaction {
    private final String transactionId;
    private final PublicKey sender;
    private final PublicKey recipient;
    private final long amount;
    private final List<TransactionInput> inputs;
    private final List<TransactionOutput> outputs;
    private byte[] signature;
    private static long coinbaseCounter = 0;

    public Transaction(String transactionId, PublicKey sender, PublicKey recipient, long amount,
            List<TransactionInput> inputs, List<TransactionOutput> outputs, byte[] signature) {
        this.transactionId = transactionId;
        this.sender = sender;
        this.recipient = recipient;
        this.amount = amount;
        this.inputs  = inputs  == null ? new ArrayList<>() : new ArrayList<>(inputs);
        this.outputs = outputs == null ? new ArrayList<>() : new ArrayList<>(outputs);
        this.signature = signature == null ? null : signature.clone();
    }

    public String getData() {
        StringBuilder data = new StringBuilder()
                .append(transactionId).append('|')
                .append(sender == null ? "" : CryptoUtil.keyToString(sender)).append('|')
                .append(recipient == null ? "" : CryptoUtil.keyToString(recipient)).append('|')
                .append(amount);
        if (inputs != null) {
            for (TransactionInput input : inputs) {
                data.append("|in:").append(input.getOutputId());
            }
        }
        if (outputs != null) {
            for (TransactionOutput output : outputs) {
                data.append("|out:").append(output.getId());
            }
        }
        return data.toString();
    }

    public void sign(PrivateKey privateKey) {
        if (privateKey == null) {
            throw new IllegalArgumentException("La cle privee ne peut pas etre null.");
        }
        signature = CryptoUtil.sign(privateKey, getData());
    }

    public static Transaction coinbase(PublicKey recipient, long amount) {
        if (recipient == null || amount <= 0) {
            throw new IllegalArgumentException("Le destinataire et le montant doivent etre valides.");
        }
        String id = CryptoUtil.sha256("coinbase|" + CryptoUtil.keyToString(recipient)
                + "|" + amount + "|" + (coinbaseCounter++));
        List<TransactionOutput> outputs = new ArrayList<>();
        outputs.add(new TransactionOutput(recipient, amount, id));   // bon ordre des arguments
        return new Transaction(id, null, recipient, amount, null, outputs, null);
    }

    public String getTransactionId() {
        return transactionId;
    }

    public PublicKey getSender() {
        return sender;
    }

    public PublicKey getRecipient() {
        return recipient;
    }

    public long getAmount() {
        return amount;
    }

    public List<TransactionInput> getInputs() {
        return inputs == null ? null : Collections.unmodifiableList(inputs);
    }

    public List<TransactionOutput> getOutputs() {
        return outputs == null ? null : Collections.unmodifiableList(outputs);
    }

    public byte[] getSignature() {
        return signature == null ? null : signature.clone();
    }

    public boolean isCoinbase() {
        return sender == null;
    }

    public boolean verifySignature() {
        if (sender == null || signature == null) {
            return false;
        }
        return CryptoUtil.verify(sender, getData(), signature);
    }
}
