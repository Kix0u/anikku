# Architecture — Anikku sur iOS avec Compose Multiplatform et le moteur d'extensions de Tachidoku

> **Convention de lecture.** **Fait** = constaté dans `android-reference/` ou dans `references/` (chemins cités). **Hypothèse** = proposition d'architecture, de code à écrire ou de planning, à valider par prototype. Ce document ne contient aucun code d'implémentation.
>
> **Décision directrice.** L'interface d'Anikku est conservée avec Compose Multiplatform, sans réécriture en SwiftUI. Le moteur d'extensions de Tachidoku (JVM OpenJDK embarquée, `ExtensionHost/`, ponts JNI et services natifs) est branché dessous derrière une interface Kotlin Multiplatform, `ExtensionEngine`.
>
> **Autorisation et licences.** Fait déclaré par le porteur du projet : l'auteur de Tachidoku a donné l'autorisation de réutiliser son code. Conserver cette autorisation par écrit (date, auteur, périmètre) et l'associer au dossier de licences. Le code d'Anikku et d'Aniyomi est sous Apache-2.0. Les fichiers issus de Suwayomi-Server restent sous MPL-2.0 (avec leurs parties Apache-2.0 d'origine) et gardent leur licence ; l'inventaire et les obligations sont dans [LICENCES.md](LICENCES.md).

## 1. Objectif et contraintes

**Faits.**

- Anikku est une application Android en Kotlin et Jetpack Compose Material 3. Ses écrans et composants sont séparés dans `android-reference/app/src/main/java/eu/kanade/presentation/` et `android-reference/presentation-core/`. Son code est sous Apache-2.0 (`android-reference/LICENSE` ; copyrights Javier Tomás 2015, Mihon 2024, Aniyomi 2024 ; aucun fichier `NOTICE`).
- Tachidoku cible iOS 26 et utilise SwiftUI. Son runtime d'extensions est séparé en trois couches : JVM OpenJDK iOS (interpréteur Zero, bibliothèques statiques), hôte Kotlin/JVM (`references/tachidoku/ExtensionHost/`), pont JNI C (`YomuJVM.c`, `YomuHostServices.c`) et services natifs côté app (WKWebView, TLS, images/PDF, JavaScriptCore). Voir `references/tachidoku/EXTENSION-RUNTIME.md`.
- Tachidoku n'a aucun fichier `LICENSE`. Son code original est réutilisé avec l'autorisation de l'auteur ; les composants tiers qu'il embarque (Suwayomi-Server, AndroidCompat, OpenJDK, bibliothèques) conservent leurs licences propres.
- Le runtime JVM n'est pas inclus dans le build simulateur de Tachidoku : l'app y garde un interpréteur Dalvik de secours. Le workflow construit néanmoins des artefacts JVM pour `ios-device` et `ios-simulator` ; le job `ipa` n'utilise que `ios-device` (`extension-runtime.yml`). Le mode d'exécution des extensions sur simulateur depuis notre app reste à démontrer.
- Anikku charge aujourd'hui les extensions anime avec un `PathClassLoader` Android et accepte les bibliothèques 12 à 16 (`docs/ANALYSE.md`). Tachidoku exécute les extensions manga (bibliothèques 1.3 à 1.7) et anime (12 à 17) sur JVM. Le moteur iOS apporte donc aussi la prise en charge manga et la bibliothèque anime 17.

**Hypothèses.**

- Une cible iOS Compose Multiplatform héberge les écrans Anikku ; un hôte Xcode minimal en Swift/UIKit expose `ComposeUIViewController` et les services de plateforme non visuels. SwiftUI n'est pas utilisé pour les écrans.
- Le moteur Tachidoku est encapsulé dans un module remplaçable qui implémente `ExtensionEngine`. On peut ainsi développer et tester l'UI avec un moteur simulé, changer de moteur, ou porter plus tard le runtime sur simulateur, sans toucher aux écrans.
- Les services natifs non UI de Tachidoku (TLS, WKWebView d'extension, décodage d'images/PDF, archive `java.home`) sont réutilisés dans un premier temps, puis éventuellement déplacés en Kotlin/Native. Le prompt Cloudflare SwiftUI, lui, doit devenir un écran Compose.

## 2. Faits — point de départ dans le code

### 2.1 Anikku (`android-reference/`)

| Sujet | Faits constatés |
|---|---|
| Modules | 19 modules Gradle (`settings.gradle.kts`). `:app` (847 fichiers `.kt`), `:domain` (187), `:data` (37), `:source-api` (49), `:source-local`, `:presentation-core`, `:presentation-widget`, `:core:*`, `:i18n*` (6 modules), `:flagkit`, `:telemetry`. Kotlin 2.4.20, AGP 8.13.2, compile/target SDK 36, minSdk 26. |
| UI | Jetpack Compose BOM 2026.02.00, Material 3, Voyager 1.1.0-beta03 (132 fichiers de `app` et 41 fichiers de `eu/kanade/presentation`), Coil 3.3.0 (16 fichiers de l'UI), Paging 3.4.1, WorkManager 2.11.2, Glance 1.2.0. |
| Bibliothèque (`ui/library`) | `LibraryTab.kt` est un écran Voyager qui instancie `LibraryScreenModel` et rend `LibraryToolbar` + `LibraryContent`. `LibraryContent` reçoit catégories, sélection, requête, mode d'affichage et une fonction retournant les `LibraryItem`. `LibraryScreenModel` et `LibraryItem` utilisent `Injekt`, `Application`, `Context`, `DownloadCache`, `CoverCache`, `DownloadManager`. |
| Couvertures | `MangaCover.kt` utilise Coil 3 (`SubcomposeAsyncImage`), des ressources vectorielles Android (`R`, `vectorResource`) et les modèles du domaine. |
| `presentation-core` | Module Android Compose (`compose.activity`, Paging). Trois fichiers ont encore une dépendance de plateforme : `i18n/Localize.kt` (`LocalContext`), `util/Scrollbar.kt` (`android.view.ViewConfiguration`), `components/AdaptiveSheet.kt`. |
| Ressources de chaînes | `moko-resources` 0.26.0 : 1 572 références `MR/AMR/AYMR/...` dans `eu/kanade/presentation` et `presentation-core`. Les six modules `i18n*` sont déclarés multiplateformes mais n'ont que `androidTarget()` : `MR` (69 locales), `AYMR` (68), `KMR` (34), `AMR` (33), `SYMR` (25), `AMMR` (dossier base seul). |
| `Context` et vues Android | 66 fichiers de `eu/kanade/presentation` emploient `LocalContext`, `Context`, `AndroidView`, WebView, `LocalResources` ou `LocalConfiguration`. `WebViewScreenContent.kt` utilise `compose-webview` et `android.webkit.WebView`. |
| `domain` | 187 fichiers. La majorité est du Kotlin métier (interactors, modèles, repositories), mais `Manga` importe `androidx.compose.runtime.Immutable`, `java.io.Serializable`, `java.time.Instant`, `Injekt` ; `Anime` est un typealias de `Manga`. 21 fichiers utilisent Android/JVM (Paging, `java.time`, `Serializable`, `StorageManager` avec `PackageManager`, etc. — `docs/ANALYSE.md`). |
| `data` | 37 fichiers, schéma SQLDelight et migrations jusqu'à `46.sqm`. Driver `AndroidSqliteDriver`, SQLCipher 4.19.1, Paging, OkHttp. |
| `source-api` | 49 fichiers. `commonMain` contient les contrats anime (`AnimeSource`, `AnimeCatalogueSource`, `AnimeHttpSource`, `Hoster`, `Video`, etc.) mais importe `android.net.Uri`, `androidx.compose.runtime.Stable`, `android.app.Application`, `android.content.Context`, `java.io.Serializable`, RxJava 1, OkHttp, JSoup, `MessageDigest` (`docs/ANALYSE.md`). Seule cible : `androidTarget()`. |
| Lecteur vidéo | mpv (`io.github.secozzi:mpv-android-lib:0.1.14`), FFmpegKit Android, TorrServer, Cast Play Services ; `PlayerActivity`, `PlayerViewModel` et `AniyomiMPVView` (`docs/ANALYSE.md`). Aucun lecteur iOS dans Anikku. |

### 2.2 Moteur de Tachidoku (`references/tachidoku/`)

| Sujet | Faits constatés |
|---|---|
| Hôte Kotlin/JVM | `ExtensionHost/` est un projet Gradle JVM (`:host`) qui inclut `:AndroidCompat` et `:AndroidCompat:Config` depuis `vendor/suwayomi/AndroidCompat` (`settings.gradle.kts`). L'hôte compile en Java 21. `host/src/main` contient 98 fichiers. |
| Point d'entrée JNI | `NativeBridge` expose deux méthodes statiques : `start(dataDir): String` et `call(method, params): String` (`ExtensionHost/host/src/main/kotlin/yomu/host/NativeBridge.kt`). `start` appelle `HostRuntime.start` ; `call("ready", …)` répond sans charger `HostApi`. |
| `HostApi.call` | `object HostApi` (1 676 lignes) : un seul point d'entrée JSON `call(method, params): String`. Méthodes : `ready`, `repo`, `installed`, `install`, `uninstall`, `sources`, `warm`, `userAgent`, `setUserAgent`, `setCookies`, `cookies`, `clearCookies`, `setNativeTls`, `setDns`, `certificates`, `popular`, `latest`, `search`, `filters`, `details`, `chapters`, `pages`, `image`, `cover`, `text`, `episodes`, `seasons`, `animeUpdate`, `titleUpdate`, `videos`, `hoster`, `webUrl`, `preferences`, `setPreference`, `webViewEvent`, `selfTest`. |
| DTO JSON | `ExtensionHost/host/src/main/kotlin/yomu/host/api/Dto.kt` : `SourceDto`, `EntryDto`, `EntriesPageDto`, `TitleUpdateDto`, `ItemDto`, `PageDto`, `WarmDto`, `ImageDto`, `TrackDto`, `VideoDto`, `TimestampDto`, `HosterDto`, `ErrorDto`, `CookieDto`, `PreferenceDto`, `FilterDto`. Sortie avec `encodeDefaults = true` et `explicitNulls = false`. |
| Bibliothèques d'extension | `ExtensionRegistry.MANGA_LIB_VERSIONS = 1.3..1.7`, `ANIME_LIB_VERSIONS = 12.0..17.0`. Les paquets sont des APK signés (vérification apksig), convertis DEX→JAR, chargés dans un classloader isolé, avec `AndroidCompat` et aides Aniyomi/Mihon (`AniSource`, `tachiyomi.core.common`, `logcat`, `OkioZstd`). |
| Recherche et détails | `popular`, `latest`, `search` renvoient `EntriesPageDto`. `filters` renvoie les filtres de la source (`FilterDto`). `titleUpdate` renvoie en un appel `TitleUpdateDto` (détails + chapitres ou épisodes + saisons, avec erreurs partielles). `details`, `chapters`, `episodes`, `seasons`, `animeUpdate` restent disponibles séparément. |
| Manga | `pages` renvoie `PageDto` (index, url, imageUrl, headers) ; `image` télécharge la page via le client de l'extension et l'écrit dans un cache local ; `cover` fait de même pour une couverture ; `text` sert les sources de romans. |
| Anime | `videos` renvoie les `HosterDto` ; les hébergeurs à résolution paresseuse portent un `lazyKey` à repasser à `hoster`. Chaque `VideoDto` contient url, qualité, résolution, headers, sous-titres, audio, `preferred`, timestamps et `playerOptions` (noms d'options mpv). Les vidéos à adresse `"null"` sont résolues via `resolveVideo`/`getVideoUrl`. |
| Proxy local | Le code de `HostApi.kt` gère lui-même les serveurs locaux des extensions : `serverFor`/`prepare` démarrent le `HttpServer` de la source et réécrivent l'URL `localhost:1` avant de renvoyer le `VideoDto` (`videos`/`hoster`). C'est un fait du code, plus précis que la formulation de `EXTENSION-RUNTIME.md` qui attribue la réécriture à l'app. |
| Pont C/JNI | `YomuJVM.h/.c` : `yomu_jvm_is_bundled()`, `yomu_jvm_start(class_path, data_dir, tmp_dir, max_heap_mb)`, `yomu_jvm_call(method, params_json)`, `yomu_jvm_free(char*)`. `yomu_jvm_start` crée la VM via `JNI_CreateJavaVM` (symbole cherché à l'exécution), enregistre les natives, trouve `yomu.host.NativeBridge` et appelle `start`. `yomu_jvm_call` attache le thread appelant à la JVM et appelle `NativeBridge.call`. |
| Services natifs | `YomuHostServices.h/.c` enregistre les natives `JavaScriptCore`, WKWebView, TLS, images/PDF ; `yomu_set_web_handler`, `yomu_set_tls_handlers`, `yomu_set_image_services`, `yomu_install_image_services`. `YomuImageServices.c` utilise CoreGraphics/ImageIO. `HostWebViews.swift` pilote des WKWebView attachées à la fenêtre ; `HostTls.swift` utilise Network.framework ; `HostPageScripts.swift` fournit les scripts Android WebView. `ModuleRuntime.swift` exécute les sources JavaScript (`js:`) dans JavaScriptCore avec les mêmes méthodes d'hôte. |
| Threads et mémoire | `ExtensionRuntime.swift` : 8 threads de travail + 1 thread prioritaire + 1 thread d'événements, piles de 64 Mo, tas max 768 Mo. `YomuJVM.c` lance la JVM avec `-Xmx768m`, `-Xss4m`, `-Xms128m`, `-XX:+UseSerialGC`, `-XX:-UsePerfData`, `-XX:-BytecodeVerificationRemote/Local`, `-XX:+UnlockDiagnosticVMOptions`, encodage UTF-8. |
| Boot et paquets | Au démarrage, `ExtensionRuntime.swift` lit les JAR de `Runtime/app/` (JAR de l'hôte en premier), déballe `Runtime/java-home.aar` dans Application Support via AppleArchive, positionne `JAVA_HOME`, crée les répertoires de données/temp et installe les services natifs. `JavaHome.swift` marque le dossier `java.home` comme exclu des sauvegardes. `YomuJVM.h` n'expose pas d'arrêt de la JVM : elle vit jusqu'à la fin du processus. |
| Données côté app | `host-cache.json` conserve les dernières listes installées/sources pour l'affichage avant le démarrage de la JVM. L'hôte possède les paquets, sources, préférences et caches ; les données bibliothèque/progression de Tachidoku sont côté app. |
| Prompt Cloudflare | `CloudflareSolver.swift` tente une vérification cachée dans une WKWebView ; `CloudflarePrompt.swift` et `YomuAppShims.swift` affichent une vue SwiftUI `CloudflareView` quand la vérification demande une action. Après succès, les cookies de clairance sont envoyés à l'hôte (`setCookies`) et la requête est réessayée. |

### 2.3 Workflow de build de Tachidoku (`.github/workflows/extension-runtime.yml`)

| Job | Runner | Faits |
|---|---|---|
| `tests` | `macos-26` | Choisit Xcode 26.4.1 (ou 26.4), lance les tests unitaires sur simulateur iOS, deux tentatives, timeout 45 min. |
| `jvm` | `macos-15` | `workflow_dispatch` ou commit contenant `[ipa]` ; matrice `ios-device`, `ios-simulator`, timeout 240 min. Utilise `.github/ios/build-jvm.sh` : OpenJDK 27u tag `jdk-27.0.1.1-ga`, recette `NucleusFramework/openjdk-mobile` au commit `3419b7a39841edbccdf58ba0a301340d76e73f6d`, modules `java.base java.logging java.management jdk.unsupported java.xml jdk.zipfs jdk.charsets jdk.localedata`, boot JDK 27, autoconf, libffi 3.5.2, support Gluon ; produit `static/libjvm.a`, natifs, `include/jni.h`, `lib/` (java.home). Cache GitHub par clé. |
| `host` | `ubuntu-latest` | Toujours sur push et dispatch, timeout 30 min, JDK 21. Checkout `Suwayomi/Suwayomi-Server` au commit `4081b05f02456ec099c85127dfa5253e968d48a7` dans `ExtensionHost/vendor/suwayomi`. Épingle `android-jar` au commit `8d4db0594605e6567a39e4537564d9b5e7e90b7e` avec SHA-256. Applique `vendor-network.patch` à `NetworkHelper.kt`. Lance `:host:iosRuntimeJars` (3 tentatives). Smoke test et broad sweep sur des extensions réelles (non bloquants). Téléverse `host-jars`. |
| `ipa` | `macos-26` | `needs: [jvm, host]`, dispatch ou `[ipa]`, timeout 90 min, Xcode 26.4.1. Télécharge `jvm-ios-device` et `host-jars`, crée `Runtime/java-home.aar` avec `aa archive`, copie les JAR dans `runtime/app/`, écrit `runtime.xcconfig` : `-force_load` de chaque `*.a`, `-Wl,-export_dynamic`, `-lz -lc++`, frameworks `Security`, `SystemConfiguration`, `JavaScriptCore`, `STRIP_STYLE = non-global`, `DEAD_CODE_STRIPPING = NO`. Lance `.github/ios/build-ipa.sh` et téléverse un IPA non signé. |

**Sécurité de build (faits).** L'épingle d'`android-jar` est motivée dans le workflow : le JAR republié le 2026-12-22 n'a plus `android.view.MotionEvent`, alors que Suwayomi-Server 4081b05 en a besoin. Le checkout Suwayomi est épinglé au même commit que celui utilisé par `syncSuwayomiSources`.

## 3. Architecture cible

**Hypothèse.** On garde les paquets et les composants d'Anikku, on ajoute une couche d'interface de moteur, et on isole tout ce qui touche à la JVM dans un module iOS dédié.

```text
┌──────────────────────────────────────────────────────────────────────┐
│ iosApp (Xcode, Swift/UIKit minimal)                                  │
│  AppDelegate, UIViewController hébergeant ComposeUIViewController   │
│  + services natifs non UI (WKWebView/TLS/ImageIO si réutilisés)    │
└───────────────────────────────┬──────────────────────────────────────┘
                                │
┌───────────────────────────────▼──────────────────────────────────────┐
│ :app-ui (commonMain Compose Multiplatform)                           │
│  écrans Anikku, Bibliothèque, détails, lecteurs, réglages            │
└───────────────┬───────────────────────────────┬──────────────────────┘
                │                               │
┌───────────────▼──────────────┐  ┌─────────────▼──────────────────────┐
│ :presentation-core           │  │ :extension-engine-api (commonMain) │
│ :i18n* (Compose resources)   │  │ ExtensionEngine + DTO + erreurs    │
└───────────────┬──────────────┘  └─────────────┬──────────────────────┘
                │                               │ implémentations
┌───────────────▼──────────────┐  ┌─────────────▼──────────────────────┐
│ :domain (KMP)                │  │ :extension-engine-tachidoku        │
│ bibliothèque, règles métier  │  │  iosMain : adaptateur JSON +       │
└───────┬──────────────────────┘  │  cinterop vers le pont C/JNI       │
        │                         └─────────────┬──────────────────────┘
┌───────▼──────────────────────┐                │
│ :data (KMP)                  │  ┌─────────────▼──────────────────────┐
│ SQLDelight, cache, réseau    │  │ Runtime Tachidoku (réutilisé)      │
│ préférences, tâches          │  │  ExtensionHost JARs (Kotlin/JVM)   │
└───────┬──────────────────────┘  │  OpenJDK Zero statique + java.home │
        │                         │  YomuJVM.c / YomuHostServices.c    │
┌───────▼──────────────────────┐  │  services WKWebView/TLS/ImageIO/JS │
│ :source-api (KMP)            │  └────────────────────────────────────┘
│ contrats internes des        │  ┌────────────────────────────────────┐
│ sources et modèles communs   │  │ :extension-engine-mock (tests/UI)  │
└──────────────────────────────┘  └────────────────────────────────────┘
```

**Règles de dépendance (hypothèses).**

- `:extension-engine-api` ne dépend d'aucun type Android, JVM ou Swift. Ses opérations sont `suspend`, ses données sont sérialisables et versionnées.
- `:app-ui` et `:domain` ne voient que `ExtensionEngine` et des modèles du domaine. Aucun import de `yomu.host.*`, `eu.kanade.tachiyomi.*` du moteur, JNI ou JVM dans le code commun de l'UI.
- `:extension-engine-tachidoku` est la seule zone qui connaît `HostApi`, les DTO JSON, le pont C et les JAR. Le substituer par `MockEngine`, `RemoteEngine` ou un autre moteur ne change ni les écrans ni le domaine.
- Le code Android d'Anikku ( loader d'extensions actuel, `mpv-android-lib`, `AndroidCompat` côté app) reste dans `androidMain` ou hors du chemin iOS. Sur Android, l'implémentation de `ExtensionEngine` peut continuer d'utiliser le chargeur existant.
- L'hôte Xcode ne contient pas d'écran : il héberge Compose et, au besoin, des services UIKit/WebKit/TLS sans SwiftUI.
- `references/` reste en lecture seule ; les fichiers Tachidoku réutilisés sont copiés dans le projet avec leur provenance et les licences applicables (voir [LICENCES.md](LICENCES.md)).

## 4. Migration de l'interface Anikku vers Compose Multiplatform

**Principe (hypothèse).** On garde les composables, le thème Material 3, les libellés traduits et les parcours Anikku. On remplace les API Android par leurs équivalents multiplateformes ou par des services de plateforme injectés. Aucun écran n'est réécrit en SwiftUI.

### 4.1 Remplacements d'API, module par module

| Sujet | Faits dans Anikku | Remplacement proposé (hypothèse) |
|---|---|---|
| Chaînes et dessins | `moko-resources` (`MR`, `AMR`, etc.), 1 572 références dans l'UI ; `R.string`, `R.drawable`, `vectorResource` dans les composables et `MangaCover.kt` ; modules `i18n*` avec `androidTarget()` seulement. | Ajouter les cibles iOS à `moko-resources` si la version 0.26.0 les prend en charge, ou migrer vers `composeResources` de Compose Multiplatform. Remplacer `R.*` et `vectorResource` par des ressources Compose (images, vecteurs, `ImageVector`). Le contenu des traductions Anikku reste sous Apache-2.0. |
| Navigation | Voyager dans 132 fichiers de `app` et 41 de `presentation` ; `LibraryTab` utilise `rememberScreenModel` et `navigator.push`. | Garder Voyager si l'artefact multiplateforme fonctionne sur iOS avec la version Compose retenue. Sinon, isoler la navigation derrière une petite abstraction de routes et de pile, puis adapter. Les `ScreenModel` et la logique d'état ne sont pas réécrits. |
| Images et couvertures | Coil 3 dans 16 fichiers de l'UI ; `MangaCover.kt` utilise `SubcomposeAsyncImage` ; fetchers/cache personnalisés (`MangaCoverFetcher`, `MangaCoverKeyer`). | Coil 3 en `commonMain` avec moteur réseau KMP (Ktor Darwin sur iOS) au lieu d'OkHttp ; porter les fetchers/cache derrière `expect`/`actual`. Pour le premier jalon, couvertures factices locales sans réseau. |
| `Context` et services | 66 fichiers de `eu/kanade/presentation` emploient `LocalContext`, `Context`, `AndroidView`, WebView, `LocalResources` ou `LocalConfiguration`. `Localize.kt` résout les chaînes via `LocalContext`. `LibraryScreenModel` importe `Application`/`Context`. | Fournisseur de services de plateforme (`PlatformServices`) : toasts, presse-papiers, partage, ouverture d'URI, langue, fond d'écran. `Localize.kt` passe par les ressources Compose. WebView (Cloudflare, connexion, page source) passe par WKWebView dans une vue UIKit exposée à Compose, ou par l'écran Compose dédié. |
| Bibliothèques Compose Android-only | Paging Compose, material-motion, constraintlayout-compose, compose-webview, richeditor, aboutLibraries, color picker, rating bar, grille, Glance (`presentation-widget`). | Remplacer ou retarder : pagination simple dans le domaine, `LazyVerticalGrid`/`FlowRow`, WKWebView, éditeur enrichi différé, page d'attributions statique. Glance n'a pas de cible iOS : widgets reportés. |
| Injection de dépendances | `Injekt` dans `LibraryScreenModel`, `LibraryItem` et une partie du domaine/UI. | Retirer `Injekt` des modules communs ; injection par constructeur et conteneur multiplateforme (Koin ou assemblage manuel). |
| `presentation-core` | Module Android Compose avec `compose.activity`, Paging et trois fichiers liés à la plateforme (`Localize.kt`, `Scrollbar.kt`, `AdaptiveSheet.kt`). | Convertir en bibliothèque KMP `commonMain` + `iosMain` : ressources Compose, `ViewConfiguration` remplacé par une constante ou `expect`/`actual`, feuilles modales Material 3 multiplateformes, sans Paging ni `compose.activity`. |
| `:app` et hôte iOS | Activité Android, `BackHandler`, `Application`, WorkManager et un grand nombre d'écrans dans `:app`. | Déplacer les composables et modèles d'écran dans des source sets communs (ou `:app-ui`). Créer un projet Xcode minimal avec un `UIViewController` hébergeant `ComposeUIViewController` ; zones sûres, clavier, cycle de vie et tâches de fond dans `iosMain`. |
| Prompt Cloudflare | `CloudflarePrompt.swift` / `CloudflareView` sont en SwiftUI dans Tachidoku. | Réécrire ce seul écran en Compose (feuille ou écran avec WKWebView) et laisser le reste des services Tachidoku non UI. Le résolveur caché (`CloudflareSolver`) peut rester un service natif. |

### 4.2 Ordre de migration de l'UI (hypothèse)

1. **Noyau visuel commun** : `presentation-core` réduit, thème, ressources de chaînes et composants de la Bibliothèque (périmètre du jalon 1, §9).
2. **Écran Bibliothèque** : `LibraryContent`, `LibraryToolbar`, onglets, grilles compacte/confortable, liste, badges et couvertures, avec données factices.
3. **Coquille et navigation** : onglets principaux, pile de navigation, transitions, retour.
4. **Écrans de contenu** : détails manga/anime, chapitres/épisodes, lecteurs, historique, catalogues, recherche, réglages.
5. **Écrans dépendant des services** : WebView/Cloudflare, extensions et dépôts (branchés sur `ExtensionEngine`), sauvegardes, trackers, téléchargements, attributions.

**Hypothèses à valider.** Support iOS effectif de Compose Multiplatform/Material 3 aux versions d'Anikku, de Voyager, `moko-resources`, Paging, Coil 3, interopérabilité UIKit, polices, RTL, accessibilité et performance des longues grilles. En cas de blocage, isoler la bibliothèque derrière une abstraction au lieu de réécrire les écrans.

## 5. Passage de `domain`, `data` et `source-api` en Kotlin Multiplatform

### 5.1 Faits

- `domain` (187 fichiers) contient les interactors et modèles ; `Manga` importe Compose `@Immutable`, `Serializable`, `java.time.Instant`, `Injekt` ; `Anime` est un alias de `Manga` ; 21 fichiers utilisent Android/JVM (Paging, `java.time`, `Serializable`, `StorageManager`/`PackageManager`).
- `data` (37 fichiers) porte le schéma SQLDelight (`data/src/main/sqldelight/`), les migrations, les repositories, le cache, le réseau et les téléchargements ; driver Android, SQLCipher, OkHttp, Paging et WorkManager sont liés à Android.
- `source-api` (49 fichiers) est déclaré multiplateforme mais n'a que `androidTarget()`. Son `commonMain` importe `android.net.Uri`, Compose, `Application`, `Context`, `Serializable`, RxJava 1, OkHttp, JSoup et `MessageDigest` (`docs/ANALYSE.md`).
- `source-local` n'a que `commonMain` et `androidMain` ; ses gestionnaires d'images/couverture/épisode sont Android.
- Le schéma SQLDelight, les migrations et les interactors du domaine décrivent les règles métier Anikku (bibliothèque, catégories, chapitres, épisodes, historique, téléchargements, suivi, migration).
- Côté moteur, Tachidoku renvoie des DTO JSON (`EntryDto`, `ItemDto`, `VideoDto`, etc.) qui ne sont pas les classes `source-api` d'Anikku.

### 5.2 Actions proposées (hypothèses)

| Module | Blocages | Action |
|---|---|---|
| `domain` | `java.time`, `Serializable`, annotations Compose, Injekt, Paging, types issus de `source-api`. | Passer en `commonMain` ; `kotlinx-datetime` pour `Instant`, `kotlinx.serialization` ou mappers de stockage, retirer Compose des modèles métier ou utiliser le runtime Compose multiplateforme, injection par constructeur. Définir des interfaces de repositories propres au domaine. Adapter les DTO du moteur vers les modèles du domaine. |
| `data` | Driver SQLite Android, SQLCipher, chemins, OkHttp, Paging, WorkManager. | Cibles iOS et driver SQLDelight natif ; stockage chiffré iOS à choisir (à valider) ; conserver schéma et migrations. Remplacer OkHttp par Ktor Client (moteur Darwin), préférences par stockage multiplateforme et Keychain pour les secrets, WorkManager par `BGTaskScheduler` + tâches à l'ouverture (limites iOS). |
| `source-api` | Cible Android unique, imports Android/JVM, RxJava/OkHttp, classes d'extension. | Séparer les modèles purs et les contrats utiles à l'app en `commonMain`, sans `Context` ni Android ; abstraction réseau. Pour iOS, l'exécution des extensions n'est pas dans `source-api` : `ExtensionEngine` fournit des DTO sérialisables que le domaine convertit. Conserver les contrats comme référence pour Android et les sources internes. |
| `source-local` | Implémentations Android des images, fichiers, filtres. | Porter `commonMain` d'abord ; fichiers et images derrière des interfaces avec implémentations `iosMain`. |
| `core-*` | Utilitaires Android, OkHttp/Okio, WebView, archives, torrent. | Diviser en code pur commun et adaptateurs de plateforme ; ne porter que le nécessaire au fil des jalons. `core-metadata` (2 DTO `@Serializable`) est déjà réutilisable. |

**Point clé (hypothèse).** Pour que l'UI reste identique, le domaine expose les mêmes notions qu'Anikku (source, œuvre, chapitre/épisode, hoster, flux, page). L'adaptateur Tachidoku traduit les DTO du moteur vers ces notions ; il ne fait pas fuiter `EntryDto`/`YomuSourceInfo` dans les composables. Les identifiants de source du moteur (paquet + id numérique) sont conservés comme clé stable et associés à l'identifiant de source du domaine.

## 6. Appeler le moteur de Tachidoku depuis Kotlin

### 6.1 Faits — chaîne existante

Aujourd'hui, Tachidoku appelle le moteur ainsi : Swift (`ExtensionRuntime.swift`) → fonctions C (`YomuJVM.h`) → JNI → JVM → `yomu.host.NativeBridge.start` / `NativeBridge.call` → `HostApi.call`. Les réponses remontent en JSON. Les services inverses (WebView, TLS, images, JavaScript) passent par des fonctions C enregistrées comme natives JVM (`YomuHostServices.c`) et implémentées côté app par des fichiers Swift/C (`HostWebViews.swift`, `HostTls.swift`, `HostPageScripts.swift`, `YomuImageServices.c`, `ModuleRuntime.swift`).

- `ExtensionRuntime.swift` possède un pool de threads (8 travailleurs, 1 prioritaire, 1 pour les événements), chacun avec une pile de 64 Mo. `yomu_jvm_start` doit être appelé sur un thread à grande pile ; `yomu_jvm_call` attache le thread appelant à la JVM.
- `ExtensionRuntime.swift` trie les JAR (JAR de l'hôte en premier), déballe `java-home.aar` dans Application Support via AppleArchive, positionne `JAVA_HOME`, crée `ExtensionHost/` dans Application Support et dans tmp, installe les services natifs puis démarre la JVM. Il y a un appel `ready` prioritaire avant de charger l'hôte.
- Le C vérifie les exceptions Java et renvoie un JSON d'erreur ; Kotlin/Swift doit libérer le `char*` avec `yomu_jvm_free`. Les conversions UTF-8/JNI sont déjà dans `YomuJVM.c`.
- `HostApi.call` s'exécute dans `runBlocking` ; il n'y a ni jeton d'annulation ni méthode d'arrêt de la JVM dans l'API C.
- Le prompt Cloudflare de Tachidoku est en SwiftUI (`CloudflareView`) ; la résolution cachée utilise une WKWebView et un stockage de cookies de l'app.

### 6.2 Architecture Kotlin/Native proposée (hypothèses)

```text
:app-ui / :domain (commonMain)
        │  suspend + Flow (ExtensionEngine)
        ▼
TachidokuExtensionEngine (iosMain)
  ├─ kotlinx.serialization : DTO JSON ↔ modèles ExtensionEngine
  ├─ file d'appels : 8 travailleurs + priorité + événements, piles 64 Mo
  ├─ cinterop YomuJVM.h / YomuHostServices.h (klib généré)
  └─ appel direct des fonctions C
        │  YomuJVM.c + YomuHostServices.c + YomuImageServices.c (compilés dans la cible iOS)
        ▼
JNI → OpenJDK Zero → NativeBridge → HostApi (JAR de l'hôte)
        ▲
        │  callbacks natifs (WKWebView, TLS, ImageIO, JavaScriptCore)
Services Swift/C non UI réutilisés (HostWebViews, HostTls, HostPageScripts, ...)
```

**Intégration Kotlin/Native ↔ C (hypothèse).**

- Créer un module KMP `:extension-engine-tachidoku` avec `iosMain` et une cible `iosArm64` (plus `iosSimulatorArm64`/`iosX64` pour le build sans JVM). Un fichier `.def` cinterop expose `YomuJVM.h` et `YomuHostServices.h` ; Kotlin/Native appelle `yomu_jvm_is_bundled`, `yomu_jvm_start`, `yomu_jvm_call`, `yomu_jvm_free` comme des fonctions C ordinaires, avec des chaînes UTF-8 et `toKString()`.
- Compiler les fichiers C de Tachidoku (`YomuJVM.c`, `YomuHostServices.c`, `YomuImageServices.c`) dans la cible Xcode de l'app, ou dans une bibliothèque statique liée avec le framework KMP. Les symboles C référencés par le klib doivent être résolus à l'édition de liens finale. Les bibliothèques statiques OpenJDK (`libjvm.a`, natifs, `libffi.a`) restent liées uniquement dans le build appareil avec `-force_load` et `-Wl,-export_dynamic`.
- **Swift ↔ Kotlin** : Kotlin/Native n'appelle pas Swift directement. Pour réutiliser `HostWebViews.swift`, `HostTls.swift`, `HostPageScripts.swift`, `HostTls` et `JavaHome.swift` sans les réécrire, exposer une petite façade C (`@_cdecl` en Swift) ou des classes `@objc` : par exemple une fonction d'installation des services (WebView/TLS/images) appelée par Kotlin avant `yomu_jvm_start`, et une fonction d'extraction de `java-home.aar`. Ces fonctions ne contiennent aucun écran.
- **Alternative** : porter les services en Kotlin/Native avec `platform.WebKit`, `platform.Network`, `platform.CoreGraphics`, `platform.JavaScriptCore`. Cela évite la façade Swift mais demande de traduire les callbacks C bloquants/blocants (TLS) et les API AppleArchive. Pour le premier branchement, garder les services Swift/C existants est le chemin le plus court ; les déplacer plus tard derrière la même interface.
- **Threads** : ne jamais appeler `yomu_jvm_call` sur le thread principal Compose. Créer un exécuteur dédié avec des threads à pile de 64 Mo (par exemple via un petit lanceur `pthread`/`NSThread` exposé par C ou Swift), avec 8 travailleurs, un thread prioritaire pour `ready`/`cookies` et un thread d'événements. Exposer les appels comme fonctions `suspend` Kotlin via un dispatcher/coroutine qui attend le résultat sans bloquer l'UI. Les appels JVM sont synchrones : l'annulation Kotlin ne peut qu'ignorer le résultat tardif ; le travail dans l'hôte continue (le host a ses propres délais, dont 40 s pour résoudre un flux).
- **Cycle de vie** : `TachidokuExtensionEngine` expose un état (`NotBundled`, `Starting`, `Ready`, `Failed`) et une liste de capacités. `start()` est idempotent et relance un échec au prochain appel. `yomu_jvm_is_bundled()` faux (build simulateur sans runtime) → état `NotBundled`, l'app utilise `MockEngine` ou masque les extensions. Il n'existe pas d'arrêt de JVM : `stop()` ne peut que marquer le moteur indisponible et vider ses files ; la VM meurt avec le processus.
- **Simulateur** : le workflow Tachidoku construit aussi un artefact `jvm-ios-simulator`, mais son job IPA n'utilise que `jvm-ios-device` et sa doc indique que le simulateur n'a pas le runtime. Tenter plus tard de lier l'artefact simulateur est une hypothèse à valider (taille, piles, stabilité). Le jalon 1 n'en dépend pas.
- **Cloudflare** : l'app Compose affiche l'écran/feuille de vérification (WKWebView dans une vue UIKit) ; le moteur reçoit une erreur typée `CloudflareRequired(url)` (type hôte `CloudflareChallengeException`), l'app résout, envoie les cookies (`setCookies`) et relance l'appel. Le résolveur caché de Tachidoku peut rester un service natif ; son stockage de cookies doit être partagé avec le moteur (Kotlin) et non avec le `ExtensionStore` SwiftUI de Tachidoku.
- **WebView d'extension** : `HostWebViews` attache les WKWebView à la fenêtre ; dans une app Compose, la fenêtre est celle de l'hôte UIKit, donc le mécanisme est réutilisable. Les événements remontent à l'hôte via `webViewEvent`.
- **JavaScript** : `ModuleRuntime.swift` traite les sources `js:` dans JavaScriptCore avec les mêmes méthodes ; le brancher plus tard derrière `ExtensionEngine` (capacité `javascript`). L'hôte JVM garde Rhino pour les extensions Kotlin qui utilisent QuickJS.

### 6.3 Formats de `HostApi.call` (faits du code)

**Paramètres.** `HostApi.call(method, paramsJson)` reçoit un objet JSON plat. Presque toutes les valeurs sont des **chaînes** : `Params` lit `jsonPrimitive.content`, convertit les booléens avec `toBooleanStrictOrNull()` et les entiers avec `toInt()`. Les structures (filtres, cookies, `hoster`) sont elles-mêmes des chaînes JSON. `source` est l'identifiant numérique de la source en chaîne ; `package` est optionnel et permet de ne charger que le paquet de l'extension. Un paramètre requis manquant renvoie une erreur `Missing parameter`.

**Réponses.** Succès : objet ou liste JSON du DTO attendu, avec les valeurs par défaut écrites et les `null` omis (`encodeDefaults = true`, `explicitNulls = false`). Échec : objet dont le premier champ est `error`, suivi de `type`, `trace` optionnel et `url` optionnel (défi Cloudflare). Erreurs C : `NotBundled`, `NotStarted`, `AttachFailed`, `NullResult`, `OutOfMemory`, `VMCreationFailed`. L'adaptateur Kotlin doit tester le préfixe `{"error":` avant de décoder un succès, comme le fait Tachidoku.

Exemples de forme (pas du code) :

```text
// ready
params: {}
résultat: {"ok":true}

// search (filters est une chaîne JSON contenant une liste de FilterDto)
params: {"source":"123456","package":"eu.kanade.tachiyomi.animeextension.en.exemple","page":"1","query":"frieren","filters":"[]"}
résultat: {"entries":[{"url":"/anime/frieren","title":"Frieren","thumbnailUrl":"https://...","genres":["Aventure"],"status":0,"initialized":false,"memo":"{...}","hasSeasons":false,"seasonNumber":1.0}],"hasNextPage":true}

// titleUpdate
params: {"source":"123456","package":"...","url":"/anime/frieren","title":"Frieren","memo":"{...}","seasons":"false"}
résultat: {"details":{...},"items":[{"url":"/episode/1","name":"Épisode 1","number":1.0,"dateUpload":0,"filler":false,"memo":"{...}"}],"seasons":[]}

// videos -> liste de HosterDto ; un hébergeur paresseux porte lazyKey
params: {"source":"123456","package":"...","url":"/episode/1","name":"Épisode 1","number":"1","summary":"","filler":"false","memo":"{...}"}
résultat: [{"name":"Lecteur","url":"","videos":[{"url":"https://.../master.m3u8","quality":"1080p","headers":{"Referer":"https://..."},"subtitles":[{"url":"...","lang":"fr"}],"audio":[],"preferred":true,"timestamps":[],"playerOptions":{}}]},{"name":"Serveur 2","url":"","videos":[],"lazyKey":"[...]"}]

// erreur Cloudflare
{"error":"...","type":"CloudflareChallengeException","trace":"...","url":"https://site/..."}
```

**Paramètres principaux par méthode.** `repo` (`url`) ; `installed` () ; `install` (`package`, `repo`, et en installation directe `apkUrl`, `jarUrl`, `versionName`, `versionCode`, `libVersion`, `nsfw`, `repoName`, `signingKey`, `name`, plus `trust`, `dex2jar`) ; `uninstall` (`package`) ; `sources` (`package` optionnel) ; `warm` (`package`) ; `popular`/`latest` (`source`, `package` optionnel, `page`) ; `search` (plus `query`, `filters`) ; `filters` (`source`, `package`) ; `details` (`source`, `package`, `url`, `title`, `memo` optionnel, `seasons` pour anime) ; `chapters`/`episodes`/`seasons` (`url`, `title`, `memo`, `seasons` pour anime) ; `chapters` (`source`, `package`, `url`, `title`, `memo`) ; `pages` (`source`, `package`, `url`, `name`, `scanlator`, `number`, `dateUpload`, `memo`) ; `image` (`source`, `package`, `index`, `url`, `imageUrl` optionnel, `cachePath` optionnel) ; `cover` (`source`, `package`, `url`, `cachePath` optionnel) ; `videos` (`source`, `package` et paramètres d'épisode : `url`, `name`, `number`, `scanlator`, `dateUpload`, `summary`, `previewUrl`, `filler`, `memo`) ; `hoster` (`source`, `package`, `hoster` = `lazyKey` JSON) ; `preferences`/`setPreference` (`source`, `package`, clé/valeur) ; `setCookies` (`url`, `cookies` JSON) ; `cookies`/`clearCookies` (`url` optionnel) ; `webViewEvent` (`id`, `type`, `data` JSON).

**DTO clés (faits, `Dto.kt`).**

| DTO | Champs |
|---|---|
| `SourceDto` | `id`, `name`, `lang`, `kind` (`MANGA`/`ANIME`), `packageName`, `supportsLatest`, `baseUrl` optionnel, `headers` (pour les couvertures), `novel`. |
| `EntryDto` | `url` (clé relative à la source), `title`, `thumbnailUrl`, `author`, `artist`, `description`, `genres`, `status`, `initialized`, `memo` (à renvoyer tel quel), `hasSeasons`, `seasonNumber`. |
| `EntriesPageDto` | `entries`, `hasNextPage`. |
| `TitleUpdateDto` | `details`, `detailsError`, `items` (chapitres ou épisodes), `itemsError`, `seasons`, `seasonsError`. |
| `ItemDto` | `url`, `name`, `number`, `dateUpload`, `scanlator`, `summary`, `previewUrl`, `filler`, `memo`. |
| `PageDto` | `index`, `url`, `imageUrl` optionnelle, `headers`. |
| `ImageDto` | `path`, `contentType`, `size` (fichier écrit dans le cache de l'hôte). |
| `HosterDto` | `name`, `url`, `videos` (liste de `VideoDto`), `error`, `lazyKey`. |
| `VideoDto` | `url`, `quality`, `resolution`, `headers`, `subtitles` (`TrackDto` url/lang), `audio`, `preferred`, `timestamps` (`start`, `end`, `name`, `type`), `playerOptions` (options mpv). |
| `FilterDto` | `type` (`header`, `separator`, `select`, `text`, `checkbox`, `tristate`, `sort`, `group`), `name`, `values`, `index`, `text`, `checked`, `children`. |
| `PreferenceDto` | `key`, `type` (`list`, `multiSelect`, `switch`, `checkbox`, `text`), `title`, `summary`, `enabled`, `entries`, `entryValues`, `value`, `checked`, `values`. |

### 6.4 Interface `ExtensionEngine` (hypothèse)

L'interface vit dans `commonMain` ; l'adaptateur Tachidoku est une implémentation parmi d'autres. Elle ne cite aucun type du moteur.

| Bloc | Opérations | Rôle de l'adaptateur Tachidoku |
|---|---|---|
| État et capacités | État observable, version de contrat, capacités (`anime`, `manga`, `novel`, `javascript`, `localProxy`, `cloudflare`). | Vérifie `yomu_jvm_is_bundled`, démarre la JVM, expose `Ready`/`NotBundled`/`Failed`. |
| Cycle de vie | `start()`, `stop()` (meilleur effort). | Démarre la VM sur thread à grande pile ; `stop` vide les files, la JVM reste chargée. |
| Paquets et dépôts | Lire un dépôt, lister installés, installer/mettre à jour/désinstaller, exposer métadonnées et icône. | Appelle `repo`, `installed`, `install`, `uninstall` ; transmet la clé de signature et les paramètres d'installation directe ; expose la progression. |
| Sources | Lister les sources, filtrer par type (anime/manga), icône, langue. | `sources` ; conserve la clé `package + id`. |
| Catalogues | Populaire, dernier, recherche paginée, filtres. | `popular`, `latest`, `search`, `filters` ; convertit `entries` et `filters`. |
| Détails | Mise à jour combinée d'une œuvre (détails + chapitres/épisodes + saisons), avec erreurs partielles. | `titleUpdate` ; l'app fusionne les données connues et les marques lues, comme la logique Anikku/Tachidoku. |
| Manga | Pages, téléchargement de page/couverture, texte de roman. | `pages`, `image`, `cover`, `text` ; l'app lit le fichier cache ou affiche l'image. |
| Anime | Détails, saisons, épisodes, hébergeurs, flux, résolution paresseuse. | `titleUpdate`, `seasons`, `episodes`, `videos`, `hoster` ; le proxy local est déjà démarré et réécrit par l'hôte ; l'app ne fait que lire `VideoDto`. |
| Préférences | Lire/écrire/réinitialiser les préférences de source. | `preferences`, `setPreference`. |
| Cloudflare et cookies | Signaler un défi, fournir les cookies de clairance, relancer. | Lève `CloudflareRequired(url)` sur `CloudflareChallengeException`, appelle `setCookies`/`cookies`, puis l'app relance l'appel initial. |
| WebView d'extension | Événements et commandes de la WebView d'extension. | Réutilise `HostWebViews`/`HostPageScripts` ; `webViewEvent`. |
| Erreurs | Erreurs typées : réseau, introuvable, Cloudflare, échec d'extension, non pris en charge, signature, délai, annulation, moteur absent. | Traduit `ErrorDto` et les erreurs C ; joint le `type` et un extrait de trace pour les journaux. |

**Choix de conception (hypothèses).**

- L'interface expose des fonctions `suspend` et des `Flow` pour l'état et la progression ; les appels peuvent être lancés en parallèle (8 travailleurs côté moteur). L'annulation arrête l'attente côté Kotlin, pas le travail dans la JVM.
- Les modèles de `ExtensionEngine` (source, entrée, page, hoster, flux, filtre) sont des données sérialisables stables, propres à l'interface. L'adaptateur mappe vers les modèles du domaine Anikku ; aucune classe `SourceDto`/`EntryDto` ne remonte dans l'UI.
- Pour les extensions manga et anime, le même contrat sert les deux : `kind` distingue `MANGA` et `ANIME` ; `source-api` d'Anikku sert aux modèles/contrats internes et à Android, pas à exécuter les extensions sur iOS.
- `MockEngine` fournit des sources, catalogues, détails, épisodes, hosters et flux factices déterministes pour le simulateur et les tests d'UI.
- `TachidokuExtensionEngine` est l'unique module qui dépend de JNI/C/OpenJDK ; le remplacer par un moteur distant ou propre ne change pas l'UI.

## 7. Workflow de compilation (hypothèses à partir des faits de §2.3)

**Objectif.** Construire sur GitHub Actions : (a) les JAR de l'hôte sur Ubuntu ; (b) la JVM OpenJDK iOS sur un runner macOS ; (c) l'application Compose Multiplatform sur macOS, en deux variantes : simulateur sans JVM pour le développement UI, appareil avec JVM + JAR + services pour les extensions ; (d) les tests et les contrôles de licence.

| Job | Runner | Déclenchement | Contenu | Artefacts |
|---|---|---|---|---|
| `host` | `ubuntu-latest`, JDK 21 | Chaque push et dispatch | Copier `ExtensionHost/` autorisé dans le projet ; checkout `Suwayomi/Suwayomi-Server` au commit `4081b05…` ; épingler `android-jar` au commit `8d4db059…` + SHA-256 ; appliquer `vendor-network.patch` ; `./gradlew :host:iosRuntimeJars` ; tests unitaires de l'hôte et smoke tests non bloquants ; vérifier que les en-têtes MPL-2.0 et les licences sont présents dans les sources/JAR. | `host-jars` (JAR de l'hôte + dépendances runtime, sans GraalJS/JCEF/zstd natif/webp-imageio). |
| `jvm` | `macos-15` (ou plus récent), JDK 27 pour le boot | `workflow_dispatch` ou tag de release ; cache GitHub | Matrice `ios-device` (obligatoire) et `ios-simulator` (optionnel, plus tard). Lancer `build-jvm.sh` avec OpenJDK 27u, recette `NucleusFramework/openjdk-mobile` au commit `3419b7a3…`, modules `java.base java.logging java.management jdk.unsupported java.xml jdk.zipfs jdk.charsets jdk.localedata`, `patch-java-home.sh`, libffi/Gluon épinglés. Timeout 240 min ; cache par hash du script, des modules, du tag JDK et de la recette. | `jvm-ios-device` (et `jvm-ios-simulator` si activé) : `static/*.a`, `include/`, `lib/` (java.home). |
| `ios-simulator` | `macos-26` ou runner avec Xcode compatible | Chaque push (rapide) | Compiler le framework KMP (`iosSimulatorArm64`, éventuellement `iosX64`) et l'hôte Xcode minimal ; lancer `xcodebuild` sur simulateur. **Sans** bibliothèques JVM ni `Runtime/` : `yomu_jvm_is_bundled()` renvoie faux, l'app utilise `MockEngine`. Peut exécuter les tests UI Compose et produire des captures. | `.app` simulateur, résultats de tests. |
| `ios-device` | `macos-26` avec Xcode 26.4.1 (ou version validée) | `workflow_dispatch`, tag, ou commit `[ipa]` ; nécessite `host` et `jvm` | Télécharger `jvm-ios-device` et `host-jars` ; créer `Runtime/java-home.aar` avec `aa archive` ; copier les JAR dans `Runtime/app/` ; écrire l'xcconfig de liaison : `-force_load` de tous les `*.a`, `-Wl,-export_dynamic`, `-lz -lc++`, frameworks `Security`, `SystemConfiguration`, `JavaScriptCore`, plus ceux de l'app (WebKit, Network, AVFoundation, CoreGraphics, ImageIO, UIKit) ; lancer la phase Gradle `embedAndSignAppleFrameworkForXcode` ; compiler les sources C/JNI et les services Swift ; archiver et produire l'IPA (non signé pour test, ou signé avec secrets pour TestFlight). | IPA, journal de build, archive de symboles/dSYM. |
| `tests` | `macos-26` et `ubuntu-latest` | Chaque push | Tests JVM de l'hôte ; tests Kotlin communs de l'adaptateur avec des réponses JSON fixes (sans JVM) ; tests de l'UI ou de la Bibliothèque sur simulateur ; vérification de licence (fichiers MPL, textes, offre de source). | Rapports de tests. |
| `release-source` | `ubuntu-latest` | Tag de release | Publier une archive source (code du projet, `ExtensionHost/`, patchs, recette OpenJDK épinglée, scripts, liste des fichiers MPL) et l'URL d'offre de source. | Archive source + notes de release. |

**Intégration Kotlin/Compose dans Xcode (hypothèse).** Le projet Xcode de l'app contient une phase « Run Script » qui appelle la tâche Gradle d'embarquement du framework KMP (`embedAndSignAppleFrameworkForXcode`) avant la compilation Swift ; le framework contient l'UI Compose (`ComposeUIViewController`), le domaine, les données et `ExtensionEngine`. L'hôte Xcode minimal expose le `UIViewController` Compose et compile les fichiers C/JNI ; les services Swift non UI (TLS, WKWebView, etc.) sont ajoutés à la cible. Les bibliothèques statiques OpenJDK ne sont liées que dans la variante appareil, via l'xcconfig généré, pour ne pas alourdir le simulateur.

**Liaison des symboles C (hypothèse).** Le klib cinterop généré à partir de `YomuJVM.h`/`YomuHostServices.h` déclare les fonctions `yomu_*`. Leur implémentation doit être liée dans la cible Xcode (fichiers C compilés dans l'app ou bibliothèque statique). Pour la variante appareil, `-force_load` garde `yomu_jvm_start` et ses dépendances, et `-Wl,-export_dynamic` garde `JNI_CreateJavaVM` et les natives trouvables. Il faut vérifier l'ordre de liaison entre framework KMP (statique ou dynamique) et objets C ; un prototype est nécessaire.

**Simulateur et moteur (hypothèse).** Le build simulateur peut compiler le même code Kotlin/Native et appeler `yomu_jvm_is_bundled()` (faux) sans lier OpenJDK. Le job `jvm` de Tachidoku produit déjà un artefact `ios-simulator` ; l'utiliser dans un build simulateur pour tester le moteur réel est une piste à prototyper, pas un acquis : la doc de Tachidoku indique que le simulateur n'a pas le runtime et que son IPA n'utilise que `ios-device`.

**Cache et coûts (hypothèse).** Le build OpenJDK est le poste le plus long (jusqu'à 240 min sans cache). Le mettre en cache par clé (script, modules, tag JDK, recette) et ne le déclencher que sur dispatch/tag ou changement de recette. Les jobs `host` et `ios-simulator` doivent rester rapides (moins de 30-40 min) pour la boucle de développement. Vérifier la disponibilité de `aa archive` (Apple Archive) et d'`autoconf` sur les runners, comme le fait Tachidoku.

**Sécurité de chaîne d'approvisionnement.** Épingler tous les checkouts et artefacts par commit/SHA-256 : Suwayomi `4081b05…`, `android-jar` `8d4db059…`, recette OpenJDK `3419b7a3…`, JDK `jdk-27.0.1.1-ga`, libffi 3.5.2, support Gluon. Refuser les mises à jour silencieuses de `android-jar` (le workflow Tachidoku documente une incompatibilité apparue le 2026-12-22 avec `android.view.MotionEvent`). Conserver les journaux et les checksums dans les artefacts de build.

## 8. Lecteur vidéo

### 8.1 Faits

- Anikku Android lit avec mpv (`mpv-android-lib`, `PlayerActivity`, `PlayerViewModel`, `AniyomiMPVView`) et FFmpegKit ; il gère aussi TorrServer et Cast.
- Tachidoku lit avec AVPlayer, avec les en-têtes HTTP fournis par l'extension. Le `VideoDto` du moteur contient `url`, `quality`, `resolution`, `headers`, `subtitles`, `audio`, `preferred`, `timestamps` et `playerOptions` (noms d'options mpv).
- Le proxy local des flux d'extension est géré dans l'hôte (`serverFor`/`prepare`) : le `VideoDto` renvoyé porte déjà le port réel. Les champs `playerOptions` et `timestamps` ne sont pas interprétés par AVPlayer.
- Tachidoku ne télécharge pas les animes hors ligne. AVPlayer est un framework système iOS ; libmpv est sous GPL-2.0+ par défaut, MPVKit sous GPL-3.0, FFmpeg sous LGPL-2.1+ sans composants GPL.

### 8.2 Architecture proposée (hypothèses)

- Définir une interface de lecture indépendante du lecteur : ouvrir un flux (`url`, `headers`, sous-titres, pistes audio, timestamps), lire/pauser, chercher une position, suivre position/état, libérer. Elle vit en `commonMain`.
- **iOS, première étape : AVPlayer.** Une implémentation `iosMain` place `AVPlayerLayer` ou `AVPlayerViewController` dans une vue UIKit exposée à Compose, avec les contrôles et l'habillage Anikku en Compose. Les en-têtes sont passés à l'asset AVURLAsset ; les flux protégés passent par le proxy local déjà réécrit par le moteur.
- **Sous-titres et pistes** : AVPlayer gère HLS, MP4/MOV, WebVTT/TTML et les pistes HLS ; les sous-titres ASS/SSA, MKV et certains codecs demanderont libmpv ou une conversion. Les `timestamps` (générique) peuvent être affichés par l'UI Compose au-dessus du lecteur.
- **libmpv, option ultérieure.** Deuxième implémentation de la même interface, dans une vue UIKit, si les flux réels ne passent pas avec AVPlayer. Décision conditionnée par la licence (§4 de LICENCES.md) et par la distribution (App Store vs hors App Store). Les `playerOptions` mpv seront exploitables seulement dans cette variante.
- **Hors périmètre initial** : téléchargements d'animes, TorrServer/torrents, Google Cast (SDK iOS séparé), PiP/arrière-plan (à ajouter avec AVPlayer/AVAudioSession), lecteur externe. Les prévoir derrière des interfaces dédiées.
- **Pont avec le moteur** : le lecteur reçoit un descripteur de flux issu de `VideoDto` ; il ne connaît ni les extensions ni la JVM. L'app libère le flux et le proxy à la fin de la lecture ou lors d'un changement de qualité.

## 9. Jalons

**Hypothèses de planning.** Durées pour une personne à temps plein avec un Mac et Xcode ; à ajuster après le jalon 1. L'ordre valide d'abord l'interface Compose Multiplatform (risque le plus visible), puis branche le moteur Tachidoku déjà développé en réutilisant ses composants sous autorisation. Le moteur n'est pas nécessaire au premier jalon.

### 9.1 Jalon 1 — Bibliothèque Anikku sur simulateur iOS avec données factices (une semaine)

**Objectif.** Afficher l'écran Bibliothèque repris d'Anikku dans une app Compose Multiplatform sur le simulateur iOS, sans base de données, sans réseau, sans JVM et sans moteur d'extensions. Ce jalon valide la chaîne d'outils Compose iOS et le rendu ; il ne prouve pas encore l'exécution des extensions.

**Périmètre.**

- Projet Xcode minimal dont le seul rôle UIKit/Swift est d'héberger `ComposeUIViewController` (et zones sûres/cycle de vie).
- Composants Bibliothèque d'Anikku (barre d'outils, onglets de catégories, grille compacte ou confortable, liste, badges, couvertures) portés en `commonMain`, avec le thème Material 3 d'Anikku.
- Une douzaine d'œuvres factices dans deux ou trois catégories, avec titres, couvertures factices locales, compteurs de chapitres non lus et badges. Coil et le réseau ne sont pas requis : couvertures en aplats ou images embarquées.
- Chaînes de l'écran en français via une ressource multiplateforme minimale ou `composeResources` ; migration complète de `moko-resources` hors périmètre.
- Aucune dépendance à `LibraryScreenModel`, `Injekt`, `DownloadManager`, `CoverCache`, Voyager, Paging, SQLDelight ou WorkManager dans ce périmètre. Les données viennent d'un petit magasin en mémoire derrière une interface de repository remplaçable.
- Aucun fichier Tachidoku n'est nécessaire pour ce jalon.

**Découpage indicatif.**

| Jour | Travail | Résultat attendu |
|---|---|---|
| 1 | Vérifier Xcode, simulateur, JDK/Gradle et versions Kotlin/Compose Multiplatform ; créer les modules KMP et l'hôte Xcode ; afficher un écran Compose vide. | Compose s'affiche sur le simulateur. |
| 2 | Convertir le noyau visuel minimal (`presentation-core` réduit, thème, ressources de chaînes) et `LibraryContent` avec ses sous-composants, sans services Android. | Le code de la Bibliothèque compile en `commonMain`. |
| 3 | Ajouter les données factices, onglets, grille/liste, badges et couvertures locales ; remplacer `LocalContext` et les ressources Android. | L'écran complet se rend avec les données factices. |
| 4 | Intégrer l'hôte iOS, les zones sûres, densité, tailles de texte, thèmes clair/sombre ; corriger les écarts. | App lançable sur simulateur. |
| 5 | Vérifier depuis un clone propre, capturer des écrans, noter les blocages (Voyager, Coil, moko-resources) et décider la suite. | Jalon accepté ou écarts documentés. |

**Critères d'acceptation.**

- L'app démarre sur le simulateur iOS et affiche la Bibliothèque avec titre, catégories, grille ou liste d'au moins douze œuvres factices et badges lisibles.
- Les écrans sont des composables Compose Multiplatform repris d'Anikku (Apache-2.0) ; Swift ne contient que l'hôte minimal, pas d'écran SwiftUI.
- Aucun composant du moteur Tachidoku n'est requis ; aucune JVM n'est liée.
- Les mentions Apache-2.0 et « fichier modifié » sont ajoutées aux fichiers Anikku adaptés.
- Le build est reproductible sur un Mac propre et documenté.

**Risques et repli.** Voyager bloquant → écran racine unique ; `moko-resources` bloquant → ressources Compose ou chaînes françaises temporaires ; Coil bloquant → couvertures locales ; absence de Mac/Xcode → jalon reporté (le simulateur ne peut pas être vérifié sur Linux). Toute extension du périmètre (réseau, base, moteur) remet en cause le délai d'une semaine.

### 9.2 Jalons suivants (hypothèses)

| Jalon | Durée indicative | Contenu | Critère de sortie |
|---|---|---|---|
| J2 — Socle KMP et Bibliothèque réelle | 2 à 3 semaines | `domain` minimal et `data` SQLDelight avec driver iOS ; repository de bibliothèque réel ; injection par constructeur ; navigation de base ; Coil KMP pour les couvertures ; chaînes multiplateformes ; build simulateur en CI ; tests. | La Bibliothèque lit et écrit une base locale sur simulateur ; écrans détail et réglages de base ; Android compile toujours. |
| J3 — `ExtensionEngine` et branchement Tachidoku | 4 à 6 semaines | Définir `ExtensionEngine` et les DTO communs ; `MockEngine` ; importer `ExtensionHost/` et le runtime Tachidoku (avec autorisation et licences MPL) ; cinterop C/JNI ; boot JVM sur appareil ; installer une extension réelle depuis un dépôt ; catalogues, filtres, `titleUpdate`, saisons/épisodes, `videos`/`hoster`, pages manga ; prompt Cloudflare en Compose ; fallback `NotBundled` sur simulateur. | Sur appareil, installer une extension Aniyomi et obtenir catalogues, détails, épisodes, hébergeurs et un flux lisible via `ExtensionEngine` ; sur simulateur, `MockEngine` pilote les mêmes écrans. |
| J4 — Écrans anime/manga et lecteur | 3 à 4 semaines | Écrans détails anime, saisons, épisodes, sélection hébergeur/qualité ; lecteur AVPlayer avec en-têtes et proxy local ; lecteur manga (pages) ; historique, progression, trackers MAL/AniList, sauvegarde/restauration, réglages ; tâches au retour au premier plan. | Un flux réel d'anime est lu sur appareil ; la progression et la sauvegarde fonctionnent ; les limites d'iOS sont documentées. |
| J5 — Industrialisation et conformité | 2 à 4 semaines | Workflow complet (`host` sur Ubuntu, `jvm` macOS avec cache, `ios-device`, `release-source`) ; tests de l'hôte et de l'adaptateur ; audit des licences et page d'attributions ; offre de source OpenJDK/Suwayomi ; option runtime simulateur ; sources JavaScript (`js:`) si retenues ; décision libmpv ; préparation App Store. | Build release reproductible ; IPA appareil avec runtime ; dossier de licences complet ; audit juridique et de sécurité. |

**Piste parallèle dès la semaine 1.** Rassembler la preuve écrite de l'autorisation Tachidoku et son périmètre ; préparer `LICENSES/`, `THIRD_PARTY_NOTICES` et le registre des fichiers MPL ; demander à l'auteur si possible un `LICENSE` explicite ; vérifier les licences des bibliothèques et des composants de build (Gluon, libffi, JNA, stubs Android).

## 10. Risques et points à valider

**Juridiques et conformité.**

- Périmètre exact de l'autorisation de Tachidoku : code original, redistribution dans une app App Store, durée, sous-traitance ; l'autorisation n'efface pas les licences Suwayomi/AndroidCompat/OpenJDK.
- Conformité MPL-2.0 des fichiers Suwayomi synchronisés, adaptés ou remplacés : maintenir les en-têtes, le registre des modifications, l'offre de source et les textes de licence ; faire confirmer la liste des fichiers concernés ([LICENCES.md](LICENCES.md), §7).
- OpenJDK GPL-2.0+CE en liaison statique iOS : offre de source, notices, portée de l'exception Classpath ; licence de la recette `openjdk-mobile`, de Gluon et de libffi.
- Licences des dépendances transitives (Injekt, stubs Android, logcat, JNA, NanoHTTPD) et des bibliothèques UI KMP, à confirmer dans les POM/archives.
- Si libmpv/MPVKit est ajouté : GPL-2.0+/GPL-3.0 et compatibilité App Store ; décision produit et revue juridique.

**Techniques.**

- Liaison Kotlin/Native ↔ C ↔ JNI : génération cinterop, compilation des sources C dans Xcode, `-force_load`/`-export_dynamic`, ordre de liaison du framework KMP, symboles `JNI_CreateJavaVM` cherchés par `dlsym` dans le build sans JVM.
- Façade Swift/C pour les services non UI (TLS, WKWebView, ImageIO, AppleArchive) et remplacement du prompt Cloudflare SwiftUI par Compose ; partage du stockage de cookies avec le moteur.
- Threads à pile de 64 Mo et 8 travailleurs : portée dans Kotlin/Native, absence de blocage du thread principal Compose ; annulation coopérative seulement.
- Runtime réel sur simulateur : le job Tachidoku construit un artefact `ios-simulator`, mais son IPA/app de développement ne l'utilise pas ; taille, mémoire et stabilité à démontrer.
- Support iOS effectif des versions Compose Multiplatform/Material 3, Voyager, Coil 3, `moko-resources`, Paging et interopérabilité UIKit ; fallback prévu jalon 1.
- Compatibilité des extensions réelles avec l'hôte (bibliothèques manga 1.3-1.7, anime 12-17), y compris celles que Tachidoku marque non testées ; réseau/Cloudflare changeant ; `host` testé par smoke tests non bloquants.
- AVPlayer sur les flux réels (MKV, HLS, pistes audio, ASS/SSA, en-têtes) ; `playerOptions` mpv ignorés par AVPlayer.
- Coût et fragilité du build OpenJDK (jusqu'à 4 h sans cache), taille de l'IPA, mémoire de la JVM (768 Mo max) sur appareils anciens, versions Xcode.
- Déterminisme des checkouts épinglés (Suwayomi, `android-jar`, recette OpenJDK) et conservation des artefacts de licence.
