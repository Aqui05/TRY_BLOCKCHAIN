package models;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.List;

import utils.CryptoUtil;

public class Wallet {

    private final PrivateKey privateKey;
    private final PublicKey publicKey;
    private String name;

    // ---------- Constructeur ----------
    public Wallet(String name) {
        this.name = name;
        KeyPair pair = CryptoUtil.generateKeyPair();
        this.privateKey = pair.getPrivate();
        this.publicKey = pair.getPublic();
    }

    // ---------- Getters ----------

    // ---------- Methods ----------
    public void display() {/*...*/}

    public String getName() {
        return name;
    }

    public float getBalance() {
        float balance = 0;
        // Implémentation pour obtenir le solde du wallet
        return balance;
    }

        // La clé privée ne sort jamais du wallet : c'est lui qui signe
    public byte[] sign(String data) {
        return CryptoUtil.sign(privateKey, data);
    }

    @Override
    public String toString() {
        String key = getPublicKeyString();
        return "Wallet{name='" + name + "', cle publique='..."
                + key.substring(key.length() - 12) + "'}";
    }


    public String getPublicKeyString() {
        return CryptoUtil.keyToString(publicKey);
    }

    public PublicKey getPublicKey() {
        return publicKey;
    }

    public Transaction createTransaction(PublicKey recipient, long amount, List<TransactionOutput> myOutputs) {
        if (recipient == null) {
            throw new IllegalArgumentException("Le destinataire ne peut pas etre null.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Le montant doit etre positif.");
        }
        if (myOutputs == null) {
            throw new IllegalArgumentException("La liste des sorties disponibles ne peut pas etre null.");
        }
        if (recipient.equals(publicKey)) {
            throw new IllegalArgumentException("Impossible de s'envoyer de l'argent a soi-meme.");
        }

        List<TransactionOutput> selectedOutputs = new ArrayList<>();
        List<TransactionInput> inputs = new ArrayList<>();
        long balance = 0;
        for (TransactionOutput output : myOutputs) {
            if (output == null) {
                throw new IllegalArgumentException("La liste contient une sortie null.");
            }
            if (output.belongsTo(publicKey)) {
                selectedOutputs.add(output);
                inputs.add(new TransactionInput(output.getId()));
                balance = Math.addExact(balance, output.getAmount());
                if (balance >= amount) {
                    break;
                }
            }
        }

        if (balance < amount) {
            throw new IllegalArgumentException("Solde insuffisant pour effectuer cette transaction.");
        }

        StringBuilder idData = new StringBuilder()
                .append(getPublicKeyString()).append('|')
                .append(CryptoUtil.keyToString(recipient)).append('|')
                .append(amount);
        for (TransactionOutput output : selectedOutputs) {
            idData.append('|').append(output.getId());
        }
        String transactionId = CryptoUtil.sha256(idData.toString());

        List<TransactionOutput> outputs = new ArrayList<>();
        outputs.add(new TransactionOutput(recipient, amount, transactionId));


        long change = balance - amount;
        if (change > 0) {
            outputs.add(new TransactionOutput(publicKey, change, transactionId));
        }

        Transaction transaction = new Transaction(
                transactionId, publicKey, recipient, amount, inputs, outputs, null);
        transaction.sign(privateKey);
        return transaction;
    }

}
