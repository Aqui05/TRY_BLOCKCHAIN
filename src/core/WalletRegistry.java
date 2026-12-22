package core;

import models.Wallet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class WalletRegistry {
    private final List<Wallet> wallets = new ArrayList<>();

    // Renvoie le wallet créé, ou null si le nom est déjà pris
    public Wallet create(String name) {
        if (findByName(name) != null) {
            return null;
        }
        Wallet wallet = new Wallet(name);
        wallets.add(wallet);
        return wallet;
    }

    public Wallet findByName(String name) {
        for (Wallet w : wallets) {
            if (w.getName().equalsIgnoreCase(name)) {
                return w;
            }
        }
        return null;
    }

    public List<Wallet> getAll() {
        return Collections.unmodifiableList(wallets);
    }
}