package models;

import java.security.PublicKey;
import utils.CryptoUtil;

public class TransactionOutput {
    private final String id;
    private final PublicKey recipient;
    private final long amount;
    private final String parentTransactionId;

    public TransactionOutput(PublicKey recipient, long amount, String parentTransactionId) {
        this.recipient = recipient;
        this.amount = amount;
        this.parentTransactionId = parentTransactionId;
        this.id = CryptoUtil.sha256(
                CryptoUtil.keyToString(recipient) + amount + parentTransactionId);
    }

    public boolean belongsTo(PublicKey publicKey) {
        return recipient.equals(publicKey);
    }

    public String getId() { return id; }
    public PublicKey getRecipient() { return recipient; }
    public long getAmount() { return amount; }
    public String getParentTransactionId() { return parentTransactionId; }
    
}