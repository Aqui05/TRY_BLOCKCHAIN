package models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import utils.CryptoUtil;
import utils.MerkleTree;

public class Bloc {
    private String hash;
    private final String previousHash;
    private final List<Transaction> transactions;
    private final String merkleRoot;
    private long timestamp;
    private int nonce;

    public Bloc(String previousHash, List<Transaction> transactions) {
        this.previousHash = previousHash;
        this.transactions = new ArrayList<>(transactions);
        this.timestamp = System.currentTimeMillis();
        this.merkleRoot = MerkleTree.computeRoot(ids(this.transactions));   // avant le hash
        this.hash = calculateHash();
    }

    private static List<String> ids(List<Transaction> txs) {
        List<String> ids = new ArrayList<>();
        for (Transaction t : txs) {
            ids.add(t.getTransactionId());
        }
        return ids;
    }

    public String calculateHash() {
        return CryptoUtil.sha256(previousHash + merkleRoot + timestamp + nonce);
    }

    public boolean isMerkleRootValid() {
        return merkleRoot.equals(MerkleTree.computeRoot(ids(transactions)));
    }

    public void mining(int difficulty) {
        String target = "0".repeat(difficulty);
        while (!hash.startsWith(target)) {
            nonce++;
            hash = calculateHash();
        }
    }

    public boolean isMined(int difficulty) {
        return hash.startsWith("0".repeat(difficulty));
    }

    public void tamper() { timestamp += 1000; }

    public String getHash() { return hash; }
    public String getPreviousHash() { return previousHash; }
    public String getMerkleRoot() { return merkleRoot; }
    public List<Transaction> getTransactions() { return Collections.unmodifiableList(transactions); }

    @Override
    public String toString() {
        return "Bloc{hash='" + hash + "', previousHash='" + previousHash
                + "', merkleRoot='" + merkleRoot.substring(0, 12) + "...'"
                + ", nonce=" + nonce + ", transactions=" + transactions.size()
                + ", date=" + timestamp + "}";
    }

    public int indexOfTransaction(String transactionId) { 
        // -1 si absente
        return ids(transactions).indexOf(transactionId);
    }   

    public List<String> getMerkleProof(int index) {
        return MerkleTree.proof(ids(transactions), index);
    }

    public boolean verifyInclusion(String transactionId, int index, List<String> proof) {
        return MerkleTree.verifyProof(transactionId, index, proof, merkleRoot);
    }
}