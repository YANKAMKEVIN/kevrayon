# Étals en pagaille (kevrayon)

Casse-tête de tri au marché. Les étals débordent : chaque étagère a trois places, et derrière la
rangée de devant d'autres marchandises attendent leur tour. On fait glisser (ou on touche) une
marchandise vers une place libre ; trois pareilles sur la même étagère partent au panier, et la rangée
du fond avance. Le marché est rangé quand tous les étals sont vides. Kobo, le singe commis, tient la
boutique avec toi.

« Étals en pagaille » est un nom de travail : le nom public et l'icône restent à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevrayon/releases/latest/download/kevrayon.apk)

## Le parti pris

Le genre est dominé par des jeux bien faits mais plombés par la publicité et les chronomètres.
Celui-ci est aussi soigné et plus juste :

- aucune publicité imposée, pas de vies, pas de chrono, pas d'attente, pas de compte, pas de connexion ;
- annuler, l'indice et recommencer sont gratuits et sans limite ;
- une impasse est signalée dès qu'elle se crée, et l'indice dit pourquoi il conseille ce geste ;
- un échec s'annule d'un toucher ;
- la couleur n'est jamais seule : chaque marchandise a sa silhouette (mangue, ananas, piment, noix de
  coco, bissap, pagne, calebasse, poisson, avocat), et la palette est vérifiée pour les trois
  daltonismes.

Contenu : 60 niveaux en 6 marchés (les 4 premiers apprennent les règles par l'action, une à la fois),
des niveaux sans fin ensuite, un coffre et un tampon toutes les 10 victoires, des nouveautés annoncées
à l'avance (étagères sous clé, cageots fermés qui cachent le fond, étals profonds), et un marché du
jour qui fait grandir une série.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, solveur, générateur, campagne, sauvegarde, scène animée, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Les niveaux de la route sont produits par le générateur (qui joue la partie à l'envers, donc gagnable
par construction), choisis selon une courbe de difficulté, puis figés dans le code
(`core/src/jvmTest/.../outils/Figer.kt`). Les tests revérifient chacun avec le solveur. Les niveaux
sans fin et le marché du jour sont générés à la volée, hors du fil principal et avec une limite de temps.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
KEV_FIGER=CampaignData.kt ./gradlew :core:jvmTest --tests '*Figer*'  # refige la route (long)
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Fredoka et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
