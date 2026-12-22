import core.WalletRegistry;
import models.Blockchain;
import ui.Menu;

import java.security.Security;

public class Main {
    public static void main(String[] args) {
        Security.addProvider(new org.bouncycastle.jce.provider.BouncyCastleProvider());
        new Menu(new Blockchain(3), new WalletRegistry()).start();
    }
}