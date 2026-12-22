# Mini Blockchain en Java

Projet de Blockchain : une blockchain pédagogique en Java

## Fonctionnalités

- Chaîne de blocs liés par leur hash, avec **preuve de travail** (minage à difficulté configurable).
- **Wallets** à clés asymétriques ECDSA (courbe secp256k1) : chaque transaction est signée.
- **Transactions au modèle UTXO** (comme Bitcoin) : sorties non dépensées, monnaie rendue, création de monnaie (« faucet »).
- **Racine de Merkle** par bloc, et **preuve d'inclusion** d'une transaction dans un bloc.
- **Validation complète de la chaîne** : hashs, chaînage, difficulté, racine de Merkle, puis rejeu de toutes les transactions depuis la genèse.
- Outils de démonstration : simulation de triche sur un bloc et de double dépense.

## Architecture

```
projet/
├── lib/
│   └── bcprov-jdk15on-159.jar        (BouncyCastle, signatures ECDSA)
└── src/
    ├── Main.java                      point d'entrée
    ├── utils/
    │   ├── CryptoUtil.java            SHA-256, génération de clés, signature, vérification
    │   └── MerkleTree.java            racine de Merkle, preuve et vérification de preuve
    ├── models/
    │   ├── Bloc.java                  un bloc (hash, transactions, racine de Merkle, minage)
    │   ├── Blockchain.java            la chaîne, les UTXO, les transactions en attente, la validation
    │   ├── Transaction.java           transaction signée (ou création de monnaie)
    │   ├── TransactionInput.java      référence vers une sortie à dépenser
    │   ├── TransactionOutput.java     sortie non dépensée (UTXO)
    │   └── Wallet.java                paire de clés, création et signature de transactions
    ├── core/
    │   └── WalletRegistry.java        gestion des wallets par nom
    └── ui/
        └── Menu.java                  menu interactif
```

Les dépendances vont dans un seul sens : `ui → core → models → utils`. Le package `utils` n'importe aucun autre package du projet.

## Prérequis

- **JDK 11 ou plus** (le code utilise `String.repeat` et `List.of`).
- Le jar BouncyCastle dans `lib/` (un seul jar `bcprov`, ne pas en mettre plusieurs versions).

## Compilation et exécution

Depuis la racine du projet.

**Windows**

```
mkdir bin
javac -cp "lib/*" -sourcepath src -d bin src/Main.java
java -cp "bin;lib/*" Main
```

**Linux / macOS**

```
mkdir -p bin
javac -cp "lib/*" -sourcepath src -d bin src/Main.java
java -cp "bin:lib/*" Main
```

Le programme se lance dans un terminal, pas dans la sortie en lecture seule de certains éditeurs (Code Runner, par exemple), car il lit le clavier.

La difficulté de minage est fixée dans `Main.java` : `new Blockchain(3)` (le hash d'un bloc doit commencer par 3 zéros). Au-delà de 5, le minage devient long.

## Menu

| Option | Action                                                                       |
| ------ | ---------------------------------------------------------------------------- |
| 1      | Créer un wallet (le nom doit être unique)                                    |
| 2      | Lister les wallets, leurs soldes et le nombre de transactions en attente     |
| 3      | Créditer un wallet (création de monnaie)                                     |
| 4      | Envoyer de l'argent d'un wallet à un autre (la transaction passe en attente) |
| 5      | Miner un bloc : y place les transactions en attente                          |
| 6      | Afficher la blockchain                                                       |
| 7      | Vérifier la validité de la chaîne                                            |
| 8      | Simuler une triche : modifier un bloc                                        |
| 9      | Simuler une double dépense (bloc forgé et miné correctement)                 |
| 10     | Prouver qu'une transaction appartient à un bloc (preuve de Merkle)           |
| 0      | Quitter                                                                      |

## Scénario de démonstration

1. Option 1 : créer `A` et `B`.
2. Option 3 : créditer `A` de 50000.
3. Option 4 : `A` envoie 100 à `B`, puis 200 à `B`.
4. Option 5 : miner. Option 2 : `A` = 49700, `B` = 300, 0 transaction en attente.
5. Option 6 puis 7 : la chaîne est valide.
6. Option 10 sur le bloc miné : la preuve contient 2 hashs pour 3 transactions, elle est valide, et la même preuve avec un faux identifiant est refusée.
7. Option 8 sur un bloc, puis 7 : la chaîne est invalide (le hash du bloc ne correspond plus).
8. Relancer le programme, répéter 1 à 4 jusqu'au minage, puis option 9 et option 7 : la chaîne est invalide à cause d'une transaction qui dépense une sortie déjà dépensée, alors que le bloc forgé a un hash correct, un bon chaînage et une racine de Merkle cohérente.

## Principes implémentés

### Hash, chaînage et preuve de travail

Le hash d'un bloc est `SHA-256(previousHash + merkleRoot + timestamp + nonce)`. Modifier un bloc change son hash, donc casse le `previousHash` du suivant. Le minage incrémente le `nonce` jusqu'à obtenir un hash qui commence par le nombre de zéros demandé.

### Modèle UTXO

Aucun solde n'est stocké. Le solde d'une clé publique est la somme des sorties non dépensées qui lui appartiennent. Pour envoyer 100 depuis une sortie de 50000, le wallet consomme cette sortie et crée deux sorties : 100 pour le destinataire, 49900 de monnaie rendue à l'expéditeur.

### Signature

Chaque transaction est signée avec la clé privée de l'expéditeur (ECDSA). La clé privée ne quitte jamais le wallet. La signature couvre l'identifiant, l'expéditeur, le destinataire, le montant, les entrées et les sorties.

### Racine de Merkle

La racine résume les identifiants des transactions d'un bloc : on hache les feuilles deux par deux jusqu'à obtenir un seul hash. Si un niveau a un nombre impair d'éléments, le dernier est dupliqué. Un bloc sans transaction a pour racine le SHA-256 de la chaîne vide.

La racine est calculée une fois, à la création du bloc. La preuve d'inclusion d'une transaction est la liste des hashs « frères » entre sa feuille et la racine : elle contient environ log₂(n) hashs pour n transactions. Le vérificateur n'a besoin que de l'identifiant, de l'index, de la preuve et de la racine.

### Règles de validation d'un transfert

Une transaction est refusée si :

- le montant n'est pas strictement positif ;
- la signature est invalide ;
- une entrée est inconnue, déjà dépensée, ou utilisée deux fois dans la transaction ;
- une entrée n'appartient pas à l'expéditeur ;
- le total des entrées est inférieur au montant ;
- une sortie a un montant nul ou négatif, ou existe déjà ;
- le total des sorties diffère du total des entrées.

Une création de monnaie doit avoir une seule sortie, au montant et au destinataire déclarés, avec un identifiant jamais vu.

### Validation de la chaîne

`isChainValid()` contrôle, bloc par bloc : le hash recalculé, le respect de la difficulté, le chaînage, la cohérence de la racine de Merkle, puis rejoue toutes les transactions dans l'ordre sur une table d'UTXO vide. Un bloc forgé et bien miné qui contient une transaction illégitime est donc détecté.

## Limites connues

- Le « faucet » (option 3) est ouvert à tous. Dans une vraie blockchain, seule la récompense du mineur crée de la monnaie.
- Les UTXO courants sont mis à jour à la soumission d'une transaction : le solde affiché inclut les transactions en attente. La validation de la chaîne, elle, ne rejoue que les blocs minés.
- Un seul nœud : pas de réseau, pas de consensus, pas de gestion de fourches.
- Aucune persistance : tout est perdu à la fermeture, et les clés privées ne sont jamais sauvegardées.
- Difficulté fixe, pas d'ajustement automatique.
- Les montants sont des entiers (`long`), sans unité décimale.
- `forgeBlock` (utilisée par l'option 9) contourne volontairement la validation : elle sert uniquement à la démonstration.
