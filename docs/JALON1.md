# Jalon 1 — Écran Bibliothèque factice sur iOS

> **Portée.** État du jalon 1 défini au §9.1 de [ARCHITECTURE.md](ARCHITECTURE.md) : projet Kotlin Multiplatform + Compose Multiplatform dans `ios-app/`, écran Bibliothèque d'Anikku avec données factices, hôte UIKit, workflow GitHub Actions macOS. Ce document liste aussi les APIs Android qui bloquent la reprise directe de `android-reference/` et le traitement retenu pour ce jalon. Il ne s'agit pas d'un contournement non documenté : chaque remplacement est signalé ici et dans l'en-tête du fichier concerné.

## 1. Résultat

| Élément | État | Preuve |
|---|---|---|
| Projet Gradle KMP + Compose Multiplatform (`ios-app/`) | OK | Kotlin `2.4.20`, Compose Multiplatform `1.13.0`, Material 3 `1.13.0`, wrapper Gradle `9.3.1` |
| Compilation du code commun (`commonMain`) | **OK** | `./gradlew :composeApp:compileCommonMainKotlinMetadata` → `BUILD SUCCESSFUL` |
| Compilation Kotlin de la cible simulateur (`commonMain` + `iosMain`) | **OK** | `./gradlew :composeApp:compileKotlinIosSimulatorArm64` → `BUILD SUCCESSFUL` (4 tâches exécutées) |
| Liaison du framework `ComposeApp.framework` | **OK en CI macOS** (sautée en local Linux) | Run [51839011155](https://github.com/Kix0u/anikku/actions/runs/51839011155), job `iOS Simulator (macos-26-intel)` : `linkDebugFrameworkIosSimulatorArm64` réussi. En local : `> Task :composeApp:linkDebugFrameworkIosSimulatorArm64 SKIPPED` sur Linux. |
| Génération du projet Xcode (XcodeGen) et build `xcodebuild` | **OK en CI macOS** (non vérifiés en local Linux) | Run [51839011155](https://github.com/Kix0u/anikku/actions/runs/51839011155), job `iOS Simulator (macos-26-intel)` : `xcodegen generate`, build du framework Compose et `xcodebuild` de l'app réussis. |
| Exécution sur le simulateur iOS | **Non possible sur Intel ; lancement possible uniquement sur arm64, pas encore exécuté** | Run [51847145171](https://github.com/Kix0u/anikku/actions/runs/51847145171) : cause confirmée. Runner `macos-26-intel` `uname -m=x86_64`, binaire `arm64` (`lipo -info`), `simctl install` échoue avec `Failed to find matching arch for input file` (exit 4, « Anikku » Needs to Be Updated). Seule une capacité de runner arm64 (`macos-15`, `macos-26`) peut lancer l'app. |
| Workflow GitHub Actions macOS | **Build OK sur `macos-26-intel` (compilation seule) ; runners arm64 en attente de capacité** | Run [51847145171](https://github.com/Kix0u/anikku/actions/runs/51847145171) : build arm64 réussi, installation refusée sur Intel, `macos-15` annulé faute de capacité. Nouvelle matrice : `macos-15` et `macos-26` (arm64, étapes simulateur si `uname -m` vaut `arm64`) et `macos-26-intel` (compilation seule), plus déclencheur `schedule` à 03:17 et 05:43 UTC. |

**Environnement de vérification local :** Linux x86_64, 3,8 Gio de RAM, Temurin JDK `21.0.13.1` installé dans `/tmp/anikku-tools/jdk21` (hors dépôt), pas de Xcode, pas de Swift, pas de simulateur iOS.

## 2. Commandes exécutées et sorties

Les limites mémoire de `ios-app/gradle.properties` (`org.gradle.jvmargs=-Xmx2g`, `kotlin.daemon.jvmargs=-Xmx2g`, `kotlin.native.jvmArgs=-Xmx3g`) visent le runner macOS. Sur la VM Linux de 3,8 Gio, les compilations ont été relancées avec des limites plus basses pour éviter l'OOM :

```bash
export JAVA_HOME=/tmp/anikku-tools/jdk21
cd ios-app
./gradlew :composeApp:compileCommonMainKotlinMetadata --console=plain --no-daemon \
  -Dorg.gradle.jvmargs="-Xmx1g -Dfile.encoding=UTF-8" \
  -Pkotlin.daemon.jvmargs=-Xmx1g -Pkotlin.native.jvmArgs=-Xmx1g
# BUILD SUCCESSFUL

./gradlew :composeApp:compileKotlinIosSimulatorArm64 --console=plain --no-daemon \
  -Dorg.gradle.jvmargs="-Xmx1g -Dfile.encoding=UTF-8" \
  -Pkotlin.daemon.jvmargs=-Xmx1g -Pkotlin.native.jvmArgs=-Xmx1g
# BUILD SUCCESSFUL in 20s
# > Task :composeApp:compileKotlinIosSimulatorArm64

./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64 --console=plain --no-daemon \
  -Dorg.gradle.jvmargs="-Xmx1g -Dfile.encoding=UTF-8" \
  -Pkotlin.daemon.jvmargs=-Xmx1g -Pkotlin.native.jvmArgs=-Xmx1g
# > Task :composeApp:linkDebugFrameworkIosSimulatorArm64 SKIPPED
# BUILD SUCCESSFUL in 6s
```

Points importants :

- `compileCommonMainKotlinMetadata` et `compileKotlinIosSimulatorArm64` compilent bien tout le code Kotlin, y compris `MainViewController.kt` (import `ComposeUIViewController`). Les seuls avertissements sont des doublons de noms uniques KLIB entre artefacts AndroidX et JetBrains (`collection`, `annotation`, `lifecycle`, `savedstate`) ; ils ne bloquent pas la compilation.
- `linkDebugFrameworkIosSimulatorArm64` est **sauté** par le plugin Kotlin/Native sur Linux : aucun `ComposeApp.framework` n'est produit localement. Ce n'est pas une erreur de code, mais cela signifie que la liaison et l'app iOS ne sont pas prouvées tant que le workflow macOS n'a pas abouti.
- **Erreur exacte rencontrée au premier essai local** (limites mémoire par défaut trop hautes pour 3,8 Gio, processus tué par SIGKILL) :

  ```text
  Execution failed for task ':composeApp:commonizeNativeDistribution'.
  > Process 'command '/tmp/anikku-tools/jdk21/bin/java'' finished with non-zero exit value 137 (this value may indicate the process was terminated with the SIGKILL signal, which is often caused by the system running out of memory)
  ```

  Corrigée uniquement en réduisant les tailles de tas JVM pour la VM locale ; aucun changement de code n'a été nécessaire.
- `xcodegen`, `xcodebuild` et `swift` ne sont pas installés ici ; la génération du `.xcodeproj`, la compilation Swift et le lancement sur simulateur restent à confirmer sur macOS.
- `project.yml` et `.github/workflows/ios-simulator.yml` ont été parsés comme YAML valides (PyYAML) ; `Info.plist` a été relu avec `plistlib`.

## 3. APIs et dépendances Android bloquantes

Relevé effectué dans `android-reference/` (copie de référence d'Anikku) :

| API / dépendance Android | Présence dans Anikku | Pourquoi cela bloque sur iOS | Traitement au jalon 1 (documenté, sans contournement caché) |
|---|---|---|---|
| `LocalContext`, `Context`, `LocalConfiguration`, `LocalResources`, `AndroidView`, `WebView`, ressources `R.drawable.*` | ~66 fichiers de présentation utilisent ces APIs | Pas d'équivalent iOS ; les ressources compilées Android et les `View` Android n'existent pas sur Compose iOS | Aucun portage direct. La grille utilise 3 colonnes fixes au lieu de `LocalConfiguration.orientation` ; les icônes sont dessinées avec `Canvas` ; les badges de langue sont des textes ; pas de WebView. `LocalConfiguration` devra être remplacé plus tard par `BoxWithConstraints`/tailles d'écran. |
| `moko-resources` (`MR.strings.*`, `AMR`, `SYMR`) | ~1 572 références ; tous les modules `i18n*` ne déclarent que `androidTarget()` | Les chaînes générées par moko-resources pour Anikku ne sont pas disponibles pour la cible iOS | Chaînes françaises temporairement codées en dur, reprises de `android-reference/i18n/src/commonMain/moko-resources/fr/strings.xml` (Apache-2.0) : « Bibliothèque », « Par défaut », « En cours », « Tout sélectionner »/« Inverser la sélection » abrégées en « Tout »/« Inverser » dans la barre de sélection, textes d'état vides. Migration prévue vers les ressources Compose Multiplatform (`composeResources/values-fr/strings.xml`). |
| Coil 3 + `MangaCover` (`SubcomposeAsyncImage`, cache de couvertures, `dominantCoverColors`, icônes `R.drawable`) | 16 fichiers d'interface | Le chargement d'images et les ressources drawable Android d'Anikku ne sont pas branchés dans ce projet ; le cache de couvertures est Android | Couvertures factices locales : dégradé + initiales (`FakeCover`). Aucun réseau, aucune image distante. Brancher Coil 3 multiplateforme est reporté. |
| Voyager (`Screen`, `ScreenModel`, `navigator`, `tabNavigator`) | 132 fichiers de l'app + 41 fichiers de présentation | La navigation Anikku et ses `ScreenModel` dépendent du contexte Android, de l'injection et de l'écran `LibraryTab` | Écran racine unique `LibraryScreen()` sans navigation. Le titre, la sélection et le compteur reproduisent la logique de `LibraryScreenModel.getToolbarTitle`. |
| `Injekt` / injection de dépendances et modèle Android de `LibraryScreenModel` | `LibraryScreenModel`, `LibraryPreferences`, base SQLDelight, `SourceManager`, cache de couvertures, services de synchronisation | Ces couches reposent sur `Application`/`Context` Android, la base et les préférences Android | Remplacé par `FakeLibrary` en mémoire (catégories, mangas, compteurs non lus/téléchargés, langues, sources). Aucun code de base de données ni de préférences n'est copié. |
| Composants internes `presentation-core` : `AppBar`, `SearchToolbar`, `TabText`, `PullRefresh`, `FastScrollLazyVerticalGrid`, `EmptyScreen`, `Badge`/`Pill` avec ressources, `PreferenceMutableState` | Utilisés par l'écran Bibliothèque et les écrans Anikku | `presentation-core` est compilé en Android avec Paging et `androidx.activity:activity-compose` ; plusieurs composants utilisent `LocalContext`, moko-resources et des ressources `R` | Remplacés par des équivalents Material 3 / Compose Multiplatform locaux : `TopAppBar`, `PrimaryScrollableTabRow`, `HorizontalPager`, `LazyVerticalGrid`, `Badge`/`Pill` sans ressources, état `remember`. Pull-to-refresh, fast scroller, recherche et menu débordant sont reportés. |
| Material Icons Extended (`Icons.Outlined.FilterList`, `SelectAll`, `FlipToBack`, `Icons.Filled.PlayArrow`) et icônes de langue `R.drawable` | Barre d'outils, barre de sélection, bouton de reprise, badges | `material-icons-extended` n'est plus publié pour Compose Multiplatform 1.13.0 (dernière version publiée : `1.7.3`) et les drawables Android n'existent pas sur iOS | Glyphes `Canvas` locaux (`FilterGlyph`, `CloseGlyph`, `PlayGlyph`) ; boutons texte compacts pour « Tout » et « Inverser » ; badge source affichant le nom court (`MD`, `SVF`, `JS`, `MP`) à la place de l'icône de source. |
| `androidx.activity.compose` / `ComponentActivity`, hôte Android | Point d'entrée Android de l'app | Pas d'Activity Android sur iOS | Hôte UIKit minimal (`AppDelegate.swift`, `SceneDelegate.swift`) affichant `ComposeUIViewController` via `MainViewControllerKt.MainViewController()` ; aucune JVM embarquée. |

### 3.1 Contrainte de cible iOS

Compose Multiplatform `1.13.0` ne publie plus d'artefacts `iosX64` (par exemple `org.jetbrains.compose.material3:material3-iosx64:1.13.0` et `org.jetbrains.compose.runtime:runtime-iosx64:1.13.0` répondent HTTP 404). Le projet ne déclare donc que `iosArm64` et `iosSimulatorArm64` ; le simulateur Intel x86_64 n'est pas couvert par le code Kotlin/Compose.

**Matrice du workflow.** La matrice `fail-fast: false` comporte trois runners : `macos-15` et `macos-26` (arm64) exécutent la compilation puis les étapes de simulateur ; `macos-26-intel` (x86_64, `continue-on-error: true`) sert uniquement à la compilation, sans installation, lancement ni capture. `workflow_dispatch` permet de choisir `all` (défaut), `macos-15`, `macos-26` ou `macos-26-intel`. Un déclencheur `schedule` lance le workflow deux fois par jour à des heures creuses (`17 3 * * *` et `43 5 * * *`, soit 03:17 et 05:43 UTC) avec la seule matrice `macos-15` et `macos-26`. GitHub ne déclenche `schedule` que depuis la branche par défaut : sur `ios-port`, il ne s'activera qu'une fois le workflow présent sur la branche par défaut du dépôt.

**Cause confirmée de l'échec sur Intel (run 51847145171).** Le framework Compose et l'app sont compilés uniquement pour `arm64` (`iosSimulatorArm64`, `ARCHS=arm64`), car Compose Multiplatform `1.13.0` ne fournit pas `iosX64`. L'annotation `::notice::` du run 51847145171 donne `uname -m=x86_64` pour le runner et `lipo -info: Non-fat file: build/Build/Products/Debug-iphonesimulator/Anikku.app/Anikku is architecture: arm64` pour le binaire. L'annotation `::error::` de `xcrun simctl install` (exit 4) contient `App installation failed: “Anikku” Needs to Be Updated`, `This app needs to be updated by the developer to work on this version of iOS.` et `Failed to find matching arch for input file: .../Anikku.app/Anikku`. Le simulateur x86_64 refuse donc le binaire arm64 : **le lancement de l'application n'est possible que sur un runner arm64** (`macos-15` ou `macos-26`), et `macos-26-intel` ne peut servir qu'à vérifier la compilation.

**Étapes de simulateur conditionnées.** Une étape `Detect runner architecture` exécute `uname -m` et expose `steps.arch.outputs.arch`. Les étapes `Start iPhone simulator`, `Install and launch app`, `Wait and capture library screenshot` et `Upload simulator artifacts` ne s'exécutent que si cette valeur vaut `arm64` ; sur `macos-26-intel`, elles sont ignorées. Sur arm64, la capture et l'upload restent en `if: always()` pour conserver les diagnostics si l'installation ou le lancement échoue. L'étape `Install and launch app` émet une annotation `::notice::` avec `uname -m` et `lipo -info`, et en cas d'échec de `simctl install` ou `simctl launch` une annotation `::error::` sur une ligne (`%0A` pour les retours à la ligne), lisible via l'API publique des annotations.

## 4. Périmètre réellement porté et limites

**Porté dans `commonMain` :**

- `LibraryScreen` : `Scaffold` + barre d'outils, onglets de catégories, `HorizontalPager`, grille compacte 3 colonnes, état vide.
- `LibraryToolbar` / `LibrarySelectionToolbar` : titre « Bibliothèque » + pastille de compteur, bouton filtre, mode sélection (compteur, tout sélectionner, inverser, quitter).
- `LibraryTabs` : onglets défilants avec pastille de nombre d'éléments par catégorie.
- `LibraryContent` / `LibraryCompactGrid` : grille `LazyVerticalGrid` avec 12 entrées factices, badges non lus/téléchargements/langue/source.
- `LibraryGridItem` : vignette compacte avec titre en dégradé sur la couverture, contour et assombrissement à la sélection, bouton de reprise pour les entrées non lues.
- `LibraryBadges` : badges texte.
- `FakeLibrary` : 4 catégories (« Par défaut », « En cours », « À voir », « Terminés ») et 12 mangas factices ; « Par défaut » contient tout.
- Interactions simulées : un appui sur une couverture bascule sa sélection (l'écran de détail n'existe pas encore) ; le bouton filtre active/désactive « non lus uniquement » ; le bouton de reprise passe le compteur non lu à 0 localement. Le titre et le compteur suivent la logique Anikku quand les onglets sont affichés.

**Reporté (non présent au jalon 1) :**

- Modes d'affichage liste, grille confortable, grille panorama, couvertures seules ; changement de colonnes/orientation ; thème Anikku complet (schéma Material 3 de base, avec la couleur `active` de `Color.kt`).
- Recherche locale/globale, dialogue de filtres, menu débordant (mettre à jour la bibliothèque/catégorie, série au hasard, réindexation du cache, synchronisation), actualisation par glissement, fast scroller, navigation Voyager, écran de détail, lecteur.
- Vraies couvertures réseau (Coil 3), base de données, préférences, ressources moko/Compose Resources, gestion des téléchargements et synchronisation.
- Icône d'application et écran de lancement personnalisés (simulateur uniquement ; `UILaunchScreen` vide dans `Info.plist`).

## 5. Réutilisation d'Anikku et licences

- Fichiers adaptés, avec en-tête Apache-2.0 et description des modifications : `Theme.kt`, `AnikkuComponents.kt`, `LibraryToolbar.kt`, `LibraryTabs.kt`, `LibraryContent.kt`, `LibraryGridItem.kt`, `LibraryBadges.kt`, `FakeLibrary.kt` (voir `ios-app/NOTICE` pour la correspondance avec les fichiers sources d'Anikku).
- Textes français repris de `android-reference/i18n/src/commonMain/moko-resources/fr/strings.xml` (Apache-2.0) ; catégories et titres factices écrits pour ce jalon.
- `android-reference/LICENSE` (Apache-2.0) est reproduite dans `ios-app/LICENSE`, et `ios-app/NOTICE` conserve les mentions de copyright (Javier Tomás 2015, Mihon 2024, Aniyomi 2024) et la liste des fichiers modifiés.
- **Aucun code ni aucune ressource de `references/tachidoku/`** n'est utilisé : `grep -rn 'tachidoku' ios-app/composeApp/src ios-app/iosApp` ne renvoie rien.
- **Aucune JVM embarquée** : aucun import `java.*`, `javax.*`, `android.*` ou `dalvik.*` dans `ios-app/composeApp/src` (vérifié par `grep`), l'hôte est du Swift/UIKit minimal et le framework Kotlin/Native est statique.

## 6. Compiler et lancer sur macOS

```bash
brew install xcodegen
cd ios-app
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
cd iosApp
xcodegen generate
open AnikkuIOS.xcodeproj
# Schéma AnikkuIOS, destination : simulateur iPhone (arm64), iOS 16+
```

Ou en ligne de commande (équivalent du workflow) :

```bash
cd ios-app/iosApp
xcodegen generate
xcodebuild \
  -project AnikkuIOS.xcodeproj \
  -scheme AnikkuIOS \
  -configuration Debug \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build \
  ARCHS=arm64 ONLY_ACTIVE_ARCH=YES CODE_SIGNING_ALLOWED=NO \
  build
```

Le workflow `.github/workflows/ios-simulator.yml` s'exécute en matrice `fail-fast: false` sur `macos-15` et `macos-26` (arm64) ainsi que sur `macos-26-intel` (x86_64, compilation seule) ; `workflow_dispatch` accepte `all` (défaut), `macos-15`, `macos-26` ou `macos-26-intel`. Il se déclenche sur push et pull request pour `ios-app/**` ou le workflow, manuellement, et par `schedule` à 03:17 et 05:43 UTC avec les seuls runners arm64 `macos-15` et `macos-26`. Chaque job installe JDK 21 Temurin et XcodeGen, exécute `linkDebugFrameworkIosSimulatorArm64`, puis `xcodebuild` pour le simulateur avec `ARCHS=arm64`. Sur les runners dont `uname -m` vaut `arm64`, il démarre un simulateur iPhone disponible (`xcrun simctl list devices available`, `boot`, `bootstatus`), émet une annotation `::notice::` avec `uname -m` et `lipo -info` sur le binaire de l'app, installe `Anikku.app` depuis `build/`, lance `app.anikku.ios`, attend 10 secondes, capture `library.png` (`xcrun simctl io booted screenshot library.png`) et publie `library.png` avec `launch.log` via `actions/upload-artifact`. En cas d'échec de `simctl install` ou `simctl launch`, la sortie de la commande est émise dans une annotation `::error::` sur une ligne (`%0A` pour les retours à la ligne), puis l'étape échoue clairement sans masquer les étapes de build déjà réussies. Ces étapes de simulateur, y compris la capture en `if: always()` et l'upload, sont ignorées sur `macos-26-intel`, qui ne fait que compiler.

## 7. Suivi du workflow

- Run 51833856849 (`macos-15`, commit `d79458c7d`) : resté `queued`, annulé par le relancement (`concurrency`, `cancel-in-progress: true`).
- Run 51834899809 (`macos-26`, commit `6fe6da3c8`) : resté `queued`, annulé par le push suivant.
- Run 51835137262 (`macos-26`, commit `04ebc9048`) : resté en file 15 minutes sans runner, puis job annulé ; annotation exacte : `The job was not acquired by Runner of type hosted even after multiple attempts`.
- **Run 51839011155** ([lien](https://github.com/Kix0u/anikku/actions/runs/51839011155), commit `1d105fd7f`, 25 décembre 2026) : matrice `fail-fast: false` sur `macos-15` et `macos-26-intel`. Conclusion globale du run : `failure`, car un seul des deux jobs a réussi.
  - **`iOS Simulator (macos-26-intel)` : `success`** (runner `GitHub Actions 1000000532`, label `macos-26-intel`, 19:49:57 → 20:12:32 UTC). Toutes les étapes ont réussi, dont `Build Compose framework for iOS Simulator` (`linkDebugFrameworkIosSimulatorArm64`) et `Build iOS app for iOS Simulator` (`xcodebuild`, `Anikku.app`). Seule annotation : un avertissement Homebrew indiquant que macOS Intel x86_64 n'est pas pris en charge (`You are using macOS on Intel x86_64. We do not provide support for this platform... Homebrew no longer builds bottles for this configuration.`). **Cet avertissement Homebrew n'est pas lié au code Anikku** : il concerne la plateforme du runner, pas le projet. Les étapes de lancement du simulateur et de capture n'existaient pas encore dans ce run.
  - **`iOS Simulator (macos-15)` : `cancelled`** (19:49:41 → 20:04:42 UTC), sans runner assigné. Annotations exactes : `The job was not acquired by Runner of type hosted even after multiple attempts` et `Due to capacity constraints, jobs targeting macOS arm64 runners may experience longer queue times.`
- **Run 51842642851** ([lien](https://github.com/Kix0u/anikku/actions/runs/51842642851), commit `c90949546`, 25 décembre 2026) : conclusion globale `failure`.
  - **`iOS Simulator (macos-26-intel)` : `failure`** (runner `GitHub Actions 1000000535`, label `macos-26-intel`, 20:20:26 → 20:49:08 UTC). Étapes réussies : build du framework Compose, build de l'app, `Start iPhone simulator`. Étape en échec : `Install and launch app` (`Process completed with exit code 1.`). `Wait and capture library screenshot` ignorée, `Upload simulator artifacts` réussie. Artefact publié : `ios-simulator-artifacts-macos-26-intel` (698 octets, non téléchargeable sans authentification). Annotation supplémentaire : avertissement Homebrew Intel x86_64, non lié au code. La sortie brute de `simctl` n'était pas dans les annotations ; elle n'était que dans `launch.log` (artefact inaccessible sans authentification).
  - **`iOS Simulator (macos-15)` : `cancelled`** (20:20:24 → 20:35:24 UTC), sans runner assigné. Annotations exactes : `The job was not acquired by Runner of type hosted even after multiple attempts` et `Due to capacity constraints, jobs targeting macOS arm64 runners may experience longer queue times.`
- **Run 51847145171** ([lien](https://github.com/Kix0u/anikku/actions/runs/51847145171), commit `9ea45767b`, 25 décembre 2026) : conclusion globale `failure`.
  - **`iOS Simulator (macos-26-intel)` : `failure`** (runner `GitHub Actions 1000000539`, label `macos-26-intel`, 20:59:15 → 21:31:44 UTC). Étapes 1 à 10 réussies ; `Install and launch app` en échec à 21:27:56 UTC ; `Wait and capture library screenshot` et `Upload simulator artifacts` réussies (artefact `ios-simulator-artifacts-macos-26-intel`, 2 792 965 octets) ; étapes `Post` réussies. Annotations exactes : `notice` `Runner and app architecture` : `uname -m=x86_64; app_binary=build/Build/Products/Debug-iphonesimulator/Anikku.app/Anikku; lipo -info: Non-fat file: build/Build/Products/Debug-iphonesimulator/Anikku.app/Anikku is architecture: arm64` ; `failure` `Install and launch app` : `xcrun simctl install failed (exit 4): An error was encountered processing the command (domain=IXUserPresentableErrorDomain, code=4): App installation failed: “Anikku” Needs to Be Updated ... Failed to find matching arch for input file: .../Anikku.app/Anikku ...` ; `failure` : `Process completed with exit code 1.` ; `warning` Homebrew Intel x86_64 habituel, non lié au code.
  - **`iOS Simulator (macos-15)` : `cancelled`** (20:59:11 → 21:14:12 UTC), sans runner assigné. Annotations exactes : `The job was not acquired by Runner of type hosted even after multiple attempts` et `Due to capacity constraints, jobs targeting macOS arm64 runners may experience longer queue times.`
- Diagnostic ajouté après le run 51842642851, puis confirmé par le run 51847145171 : le binaire arm64 ne peut pas être installé sur le simulateur x86_64 du runner Intel (`Failed to find matching arch`). Le lancement n'est possible que sur un runner arm64. Le workflow restreint donc les étapes de simulateur aux runners dont `uname -m` vaut `arm64`, garde `macos-26-intel` en compilation seule, ajoute `macos-26` aux runners arm64 et programme deux exécutions `schedule` par jour (03:17 et 05:43 UTC) sur les seuls runners arm64.
