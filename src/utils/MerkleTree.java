package utils;

import java.util.ArrayList;
import java.util.List;

public final class MerkleTree {

    private MerkleTree() {
        // classe utilitaire : on ne l'instancie pas
    }

    private static List<String> nextLevel(List<String> level) {
        List<String> next = new ArrayList<>();
        for (int i = 0; i < level.size(); i += 2) {
            String left = level.get(i);
            String right = (i + 1 < level.size()) ? level.get(i + 1) : left;
            next.add(CryptoUtil.sha256(left + right));
        }
        return next;
    }

    public static String computeRoot(List<String> leaves) {
        // Cas 1 : aucune transaction
        if (leaves == null || leaves.isEmpty()) {
            return CryptoUtil.sha256("");
        }

        // On travaille sur une copie, la liste recue n'est jamais modifiee
        List<String> level = new ArrayList<>(leaves);

        // Tant qu'il reste plus d'un hash, on remonte d'un niveau
        while (level.size() > 1) {
            List<String> next = new ArrayList<>();

            for (int i = 0; i < level.size(); i += 2) {
                String left = level.get(i);
                // Si le nombre est impair, le dernier est duplique
                String right = (i + 1 < level.size()) ? level.get(i + 1) : left;
                next.add(CryptoUtil.sha256(left + right));
            }

            level = next;
        }

        // Cas 2 : un seul element (soit une seule feuille au depart, soit la racine finale)
        return level.get(0);
    }

    public static boolean verifyProof(String leaf, int index, List<String> proof, String root) {
        String hash = leaf;
        int idx = index;
        for (String sibling : proof) {
            hash = (idx % 2 == 0)
                    ? CryptoUtil.sha256(hash + sibling)    // nous sommes a gauche
                    : CryptoUtil.sha256(sibling + hash);   // nous sommes a droite
            idx = idx / 2;
        }
        return hash.equals(root);
    }

    public static List<String> proof(List<String> leaves, int index) {
        if (leaves == null || leaves.isEmpty()) {
            throw new IllegalArgumentException("La liste des feuilles ne peut pas etre vide.");
        }
        if (index < 0 || index >= leaves.size()) {
            throw new IllegalArgumentException("Index de feuille invalide.");
        }

        List<String> level = new ArrayList<>(leaves);
        int idx = index;
        List<String> proof = new ArrayList<>();

        while (level.size() > 1) {
            int siblingIdx = (idx % 2 == 0) ? idx + 1 : idx - 1;
            String sibling = (siblingIdx < level.size()) ? level.get(siblingIdx) : level.get(idx);
            proof.add(sibling);

            level = nextLevel(level);
            idx = idx / 2;
        }
        return proof;
    }
}