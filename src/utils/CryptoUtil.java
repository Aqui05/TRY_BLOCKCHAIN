package utils;

import java.nio.charset.StandardCharsets;
import java.security.spec.ECGenParameterSpec;
import java.security.*;
import java.util.Base64;
import java.util.List;
import java.util.ArrayList;

public class CryptoUtil {
    
    private CryptoUtil() {
    }

    public static String sha256(String input) {
        // Implémentation de la fonction de hachage SHA-256
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator gen = KeyPairGenerator.getInstance("ECDSA", "BC");
            gen.initialize(new ECGenParameterSpec("secp256k1"), new SecureRandom());
            return gen.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new RuntimeException(e);
        }
    }

    public static String keyToString(Key key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    public static byte[] sign(PrivateKey privateKey, String data) {
        try {
            Signature sig = Signature.getInstance("ECDSA", "BC");
            sig.initSign(privateKey);
            sig.update(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return sig.sign();
        } catch (GeneralSecurityException e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean verify(PublicKey publicKey, String data, byte[] signature) {
        try {
            Signature sig = Signature.getInstance("ECDSA", "BC");
            sig.initVerify(publicKey);
            sig.update(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return sig.verify(signature);
        } catch (GeneralSecurityException e) {
            throw new RuntimeException(e);
        }
    }

    public static String computeRoot(List<String> leaves) {
        if(leaves.isEmpty())
            return CryptoUtil.sha256("");
        else {
            List<String>level = leaves;
            while(level.size() > 1) {
                List<String>nextLevel = new ArrayList<>();
                for(int i = 0; i < level.size(); i += 2) {
                    nextLevel.add(CryptoUtil.sha256(level.get(i) + level.get(i + 1)));
                }
                level = nextLevel;
            }
            return level.get(0);
        }
    }
}
