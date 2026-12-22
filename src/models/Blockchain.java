package models;

import java.security.PublicKey;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Blockchain {
    private final List<Bloc> chain = new ArrayList<>();
    private final int difficulty;
    private final Map<String, TransactionOutput> utxos = new HashMap<>();
    private final List<Transaction> pending = new ArrayList<>();

    public Blockchain(int difficulty) {
        this.difficulty = difficulty;
        Bloc genesis = new Bloc("0", new ArrayList<>());
        genesis.mining(difficulty);
        chain.add(genesis);
    }

    public Bloc getLastBlock() {
        return chain.get(chain.size() - 1);
    }

    // ---------- Soldes ----------

    public long getBalance(PublicKey key) {
        long balance = 0;
        for (TransactionOutput o : utxos.values()) {
            if (o.belongsTo(key)) {
                balance += o.getAmount();
            }
        }
        return balance;
    }

    public List<TransactionOutput> getOutputsOf(PublicKey key) {
        List<TransactionOutput> result = new ArrayList<>();
        for (TransactionOutput o : utxos.values()) {
            if (o.belongsTo(key)) {
                result.add(o);
            }
        }
        return result;
    }

    // ---------- Transactions ----------

    public void credit(PublicKey recipient, long amount) {
        Transaction tx = Transaction.coinbase(recipient, amount);
        apply(tx, utxos);
        pending.add(tx);
    }

    public void submit(Transaction tx) {
        if (tx == null || tx.isCoinbase()) {
            throw new IllegalArgumentException("Une creation de monnaie ne peut pas etre soumise.");
        }
        validateTransfer(tx, utxos);
        apply(tx, utxos);
        pending.add(tx);
    }

    private void validateTransfer(Transaction tx, Map<String, TransactionOutput> set) {
        if (tx == null) {
            throw new IllegalArgumentException("Transaction nulle.");
        }
        if (tx.getAmount() <= 0) {
            throw new IllegalArgumentException("Le montant doit etre positif.");
        }
        if (!tx.verifySignature()) {
            throw new IllegalArgumentException("Signature invalide.");
        }

        Set<String> seen = new HashSet<>();
        long totalIn = 0;
        for (TransactionInput in : tx.getInputs()) {
            if (!seen.add(in.getOutputId())) {
                throw new IllegalArgumentException("Une meme sortie est utilisee deux fois.");
            }
            TransactionOutput utxo = set.get(in.getOutputId());
            if (utxo == null) {
                throw new IllegalArgumentException("Sortie inconnue ou deja depensee.");
            }
            if (!utxo.belongsTo(tx.getSender())) {
                throw new IllegalArgumentException("Cette sortie n'appartient pas a l'expediteur.");
            }
            totalIn = Math.addExact(totalIn, utxo.getAmount());
        }
        if (totalIn < tx.getAmount()) {
            throw new IllegalArgumentException("Fonds insuffisants.");
        }

        long totalOut = 0;
        for (TransactionOutput out : tx.getOutputs()) {
            if (out.getAmount() <= 0) {
                throw new IllegalArgumentException("Sortie avec un montant invalide.");
            }
            if (set.containsKey(out.getId())) {
                throw new IllegalArgumentException("Sortie deja existante.");
            }
            totalOut = Math.addExact(totalOut, out.getAmount());
        }
        if (totalOut != totalIn) {
            throw new IllegalArgumentException("Total des sorties different du total des entrees.");
        }
    }

    public int getPendingCount() {
        return pending.size();
    }

    // ---------- Blocs ----------

    public Bloc mineNewBlock() {
        Bloc bloc = new Bloc(getLastBlock().getHash(), pending);   // le bloc copie la liste
        bloc.mining(difficulty);
        chain.add(bloc);
        pending.clear();
        return bloc;
    }

    public boolean isChainValid() {
        Map<String, TransactionOutput> replay = new HashMap<>();

        for (int i = 0; i < chain.size(); i++) {
            Bloc current = chain.get(i);
            

            if (!current.getHash().equals(current.calculateHash())) {
                System.out.println("Bloc " + i + " : hash invalide (contenu modifie).");
                return false;
            }
            if (!current.isMined(difficulty)) {
                System.out.println("Bloc " + i + " : non mine (difficulte non respectee).");
                return false;
            }
            if (i > 0 && !current.getPreviousHash().equals(chain.get(i - 1).getHash())) {
                System.out.println("Bloc " + i + " : previousHash ne correspond pas.");
                return false;
            }
            if (!current.isMerkleRootValid()) {
                System.out.println("Bloc " + i + " : racine de Merkle invalide (transactions modifiees).");
                return false;
            }

            for (Transaction tx : current.getTransactions()) {
                try {
                    if (tx.isCoinbase()) {
                        validateCoinbase(tx, replay);
                    } else {
                        validateTransfer(tx, replay);
                    }
                    apply(tx, replay);
                } catch (IllegalArgumentException | ArithmeticException e) {
                    System.out.println("Bloc " + i + " : transaction invalide (" + e.getMessage() + ").");
                    return false;
                }
            }
        }
        return true;
    }


    public List<Bloc> getChain() {
        return Collections.unmodifiableList(chain);
    }

    public void modifyBlock(int index) {
        if (index < 0 || index >= chain.size()) {
            System.out.println("Index de bloc invalide.");
            return;
        }
        chain.get(index).tamper();
    }

    // ---------- Soumission ----------

    private void validateCoinbase(Transaction tx, Map<String, TransactionOutput> set) {
        if (tx.getSender() != null || !tx.getInputs().isEmpty()) {
            throw new IllegalArgumentException("Creation de monnaie mal formee.");
        }
        if (tx.getOutputs().size() != 1) {
            throw new IllegalArgumentException("Une creation de monnaie doit avoir une seule sortie.");
        }
        TransactionOutput out = tx.getOutputs().get(0);
        if (out.getAmount() <= 0 || out.getAmount() != tx.getAmount()
                || !out.getRecipient().equals(tx.getRecipient())) {
            throw new IllegalArgumentException("Sortie de creation de monnaie incoherente.");
        }
        if (set.containsKey(out.getId())) {
            throw new IllegalArgumentException("Sortie deja existante.");
        }
    }

    private void apply(Transaction tx, Map<String, TransactionOutput> set) {
        for (TransactionInput in : tx.getInputs()) {
            set.remove(in.getOutputId());
        }
        for (TransactionOutput out : tx.getOutputs()) {
            set.put(out.getId(), out);
        }
    }

    // Tests : ajoute un bloc SANS aucune validation
    public void forgeBlock(List<Transaction> txs) {
        Bloc bloc = new Bloc(getLastBlock().getHash(), txs);
        bloc.mining(difficulty);
        chain.add(bloc);
    }
}
