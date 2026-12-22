package ui;

import core.WalletRegistry;
import models.Bloc;
import models.Blockchain;
import models.Wallet;
import models.Transaction;
import models.TransactionOutput;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Menu {
    private static final int INNER_WIDTH = 60;

    // Une option = un libelle + une action a executer
    private static class Option {
        final String label;
        final Runnable action;

        Option(String label, Runnable action) {
            this.label = label;
            this.action = action;
        }
    }

    private final Blockchain blockchain;
    private final WalletRegistry walletRegistry;
    private final Scanner scanner = new Scanner(System.in);
    private final Map<Integer, Option> options = new LinkedHashMap<>();

    public Menu(Blockchain blockchain, WalletRegistry walletRegistry) {
        this.blockchain = blockchain;
        this.walletRegistry = walletRegistry;
        registerOptions();
    }

    // ---------- Declaration des options ----------

    private void registerOptions() {
        options.put(1, new Option("Creer un wallet", this::creerWallet));
        options.put(2, new Option("Lister les wallets et leurs soldes", this::listerWallets));
        options.put(3, new Option("Crediter un wallet (faucet / genese)", this::crediterWallet));
        options.put(4, new Option("Envoyer de l'argent (transaction en attente)", this::envoyerArgent));
        options.put(5, new Option("Miner un bloc (valide les transactions en attente)", this::minerBloc));
        options.put(6, new Option("Afficher la blockchain", this::afficherChaine));
        options.put(7, new Option("Verifier la validite de la chaine", this::verifierChaine));
        options.put(8, new Option("Simuler une triche (modifier un bloc)", this::simulerTriche));
        options.put(9, new Option("Simuler une double depense (bloc forge)", this::simulerDoubleDepense));
        options.put(10, new Option("Prouver qu'une transaction est dans un bloc", this::prouverTransaction));
        options.put(0, new Option("Quitter", () -> System.out.println("Au revoir.")));
    }

    // ---------- Boucle principale ----------

    public void start() {
        printWelcome();
        int choix;
        do {
            printMenu();
            choix = readInt("Choisissez une option : ");
            execute(choix);
            if (choix != 0) {
                pause();
            }
        } while (choix != 0);
        scanner.close();
    }

    private void execute(int choix) {
        Option option = options.get(choix);
        if (option == null) {
            System.out.println("Option invalide.");
            return;
        }
        option.action.run();
    }

    // ---------- Affichage ----------

    private void printWelcome() {
        System.out.println(border('='));
        System.out.println(row(center("MINI BLOCKCHAIN")));
        System.out.println(row(center("Projet TP - Java")));
        System.out.println(border('='));
    }

    private void printMenu() {
        System.out.println();
        System.out.println(border('='));
        System.out.println(row(center("MENU PRINCIPAL")));
        System.out.println(border('-'));
        for (Map.Entry<Integer, Option> e : options.entrySet()) {
            System.out.println(row(e.getKey() + ". " + e.getValue().label));
        }
        System.out.println(border('='));
    }

    private String border(char c) {
        return "+" + String.valueOf(c).repeat(INNER_WIDTH + 2) + "+";
    }

    private String row(String text) {
        return String.format("| %-" + INNER_WIDTH + "s |", text);
    }

    private String center(String text) {
        int pad = Math.max(0, (INNER_WIDTH - text.length()) / 2);
        return " ".repeat(pad) + text;
    }

    private void pause() {
        System.out.println();
        System.out.print("Appuyez sur Entree pour continuer...");
        scanner.nextLine();
    }

    // ---------- Lecture de la saisie ----------

    private int readInt(String message) {
        while (true) {
            System.out.print(message);
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Veuillez entrer un nombre valide.");
            }
        }
    }

    // ---------- Une methode par option ----------

    private void creerWallet() {
        System.out.print("Nom du wallet : ");
        String name = scanner.nextLine().trim();
        while (true) {
            if (name.isEmpty()) {
                System.out.println("Le nom ne peut pas etre vide.");
            } else {
                Wallet wallet = walletRegistry.create(name);
                if (wallet != null) {
                    System.out.println("Wallet cree : " + wallet);
                    return;
                }
                System.out.println("Un wallet avec ce nom existe deja.");
            }

            System.out.print("Entrez un autre nom : ");
            name = scanner.nextLine().trim();
        }
    }

    private void minerBloc() {
        System.out.println("Minage en cours...");
        Bloc bloc = blockchain.mineNewBlock();
        System.out.println("Bloc mine : " + bloc.getHash());
    }

    private void afficherChaine() {
        List<Bloc> chain = blockchain.getChain();
        for (int i = 0; i < chain.size(); i++) {
            System.out.println("--- Bloc " + i + " ---");
            System.out.println(chain.get(i));
        }
    }

    private void verifierChaine() {
        if (blockchain.isChainValid()) {
            System.out.println("La blockchain est valide.");
        } else {
            System.out.println("La blockchain n'est PAS valide.");
        }
    }

    private void simulerTriche() {
        int taille = blockchain.getChain().size();
        int index = readInt("Numero du bloc a modifier (0 a " + (taille - 1) + ") : ");
        if (index < 0 || index >= taille) {
            System.out.println("Ce bloc n'existe pas.");
            return;
        }
        blockchain.modifyBlock(index);
        System.out.println("Bloc " + index + " modifie. Lancez l'option 7 pour verifier.");
    }

    private long readLong(String message) {
        while (true) {
            System.out.print(message);
            try {
                return Long.parseLong(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Veuillez entrer un nombre valide.");
            }
        }
    }

    private Wallet askWallet(String message) {
        System.out.print(message);
        Wallet w = walletRegistry.findByName(scanner.nextLine().trim());
        if (w == null) {
            System.out.println("Wallet introuvable.");
        }
        return w;
    }

    private void listerWallets() {
        if (walletRegistry.getAll().isEmpty()) {
            System.out.println("Aucun wallet pour le moment.");
            return;
        }
        for (Wallet w : walletRegistry.getAll()) {
            System.out.println(w + " | solde : " + blockchain.getBalance(w.getPublicKey()));
        }
        System.out.println("Transactions en attente : " + blockchain.getPendingCount());
    }

    private void crediterWallet() {
        Wallet w = askWallet("Nom du wallet a crediter : ");
        if (w == null) return;
        long montant = readLong("Montant : ");
        try {
            blockchain.credit(w.getPublicKey(), montant);
            System.out.println("Wallet credite de " + montant + ".");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private void envoyerArgent() {
        Wallet from = askWallet("Expediteur : ");
        if (from == null) return;
        Wallet to = askWallet("Destinataire : ");
        if (to == null) return;
        long montant = readLong("Montant : ");
        try {
            Transaction tx = from.createTransaction(
                    to.getPublicKey(), montant, blockchain.getOutputsOf(from.getPublicKey()));
            blockchain.submit(tx);
            System.out.println("Transaction en attente. Minez un bloc (option 5) pour la valider.");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private void simulerDoubleDepense() {
        Wallet a = askWallet("Wallet qui triche (il doit avoir des fonds MINES) : ");
        if (a == null) return;
        Wallet b = askWallet("Destinataire : ");
        if (b == null) return;
        try {
            // Meme liste de sorties pour les deux : les deux transactions depensent la meme sortie
            List<TransactionOutput> outs = blockchain.getOutputsOf(a.getPublicKey());
            Transaction tx1 = a.createTransaction(b.getPublicKey(), 100, outs);
            Transaction tx2 = a.createTransaction(b.getPublicKey(), 200, outs);
            blockchain.forgeBlock(List.of(tx1, tx2));
            System.out.println("Bloc forge ajoute. Lancez l'option 7.");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private String shorten(String hash) {
        return hash.substring(0, 12) + "...";
    }

    private void prouverTransaction() {
        // 1. Choisir le bloc
        List<Bloc> chain = blockchain.getChain();
        int numBloc = readInt("Numero du bloc (0 a " + (chain.size() - 1) + ") : ");
        if (numBloc < 0 || numBloc >= chain.size()) {
            System.out.println("Ce bloc n'existe pas.");
            return;
        }
        Bloc bloc = chain.get(numBloc);

        // 2. Afficher ses transactions
        List<Transaction> txs = bloc.getTransactions();
        if (txs.isEmpty()) {
            System.out.println("Ce bloc ne contient aucune transaction.");
            return;
        }
        System.out.println("Transactions du bloc " + numBloc + " :");
        for (int i = 0; i < txs.size(); i++) {
            Transaction t = txs.get(i);
            String type = t.isCoinbase() ? "creation de monnaie" : "envoi";
            System.out.println("  [" + i + "] " + shorten(t.getTransactionId())
                    + " | " + type + " | montant " + t.getAmount());
        }

        // 3. Choisir la transaction
        int numTx = readInt("Index de la transaction (0 a " + (txs.size() - 1) + ") : ");
        if (numTx < 0 || numTx >= txs.size()) {
            System.out.println("Cette transaction n'existe pas.");
            return;
        }
        String txId = txs.get(numTx).getTransactionId();

        // 4. Construire et afficher la preuve
        List<String> proof = bloc.getMerkleProof(numTx);
        System.out.println();
        System.out.println("Racine du bloc : " + shorten(bloc.getMerkleRoot()));
        System.out.println("Taille de la preuve : " + proof.size() + " hash(s) pour "
                + txs.size() + " transaction(s)");
        for (int i = 0; i < proof.size(); i++) {
            System.out.println("  niveau " + i + " : " + shorten(proof.get(i)));
        }

        // 5. Verifier, puis refaire le test avec un faux id
        boolean ok = bloc.verifyInclusion(txId, numTx, proof);
        System.out.println("Verification : " + (ok ? "preuve VALIDE" : "preuve INVALIDE"));

        boolean fake = bloc.verifyInclusion("faux-id", numTx, proof);
        System.out.println("Verification avec un faux id : "
                + (fake ? "ACCEPTEE (anomalie !)" : "refusee (attendu)"));
    }
}