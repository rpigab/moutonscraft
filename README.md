# MoutonsCraft

MoutonsCraft est un mod Minecraft (Forge) qui permet de prendre le contrôle des moutons du jeu de base.

Par défaut, les moutons se comportent exactement comme dans le jeu non moddé.

## La baguette magique du berger

Toute la magie passe par un nouvel item : la **baguette magique du berger**.

Recette de craft (table de craft 3×3) :

```
 .  💎  .          .  = vide
🧶  🪵  🧶         💎 = diamant
 .  🪶  .          🪵 = bâton (stick)
                   🧶 = bloc de laine (toute couleur)
                   🪶 = plume
```

## Utilisation

1. **Clic droit** avec la baguette équipée : lance le sort de contrôle de mouton,
   un projectile d'étincelles multicolores rapide comme une flèche, qui part
   tout droit sans jamais tomber.
2. Si le projectile **touche un mouton**, le contrôle est pris ; sinon il ne se passe rien
   (le sort traverse les autres créatures).
3. Le mouton contrôlé devient **bleu** et émet des étincelles multicolores qui montent
   de sa toison et s'estompent juste au-dessus de sa tête.
4. Dirigez le mouton avec les touches **I / J / K / L** (avant / gauche / arrière / droite,
   par rapport à votre caméra).
5. Appuyez sur **O** pour relâcher le contrôle : le mouton retrouve sa couleur d'origine.

Un seul mouton peut être contrôlé à la fois par joueur, et un mouton déjà contrôlé
ne peut pas être volé par un autre joueur. Les touches sont reconfigurables dans
*Options → Commandes* (catégorie MoutonsCraft).

## Développement

Le projet est basé sur le MDK Forge pour Minecraft 26.1.2 (Java 25).

```bash
./gradlew runClient    # lance un client de test avec le mod
./gradlew build        # produit le jar dans build/libs/
```
