# Licences et obligations des composants réutilisés

> **Portée.** Inventaire des composants réutilisés dans l'application iOS d'Anikku (interface Compose Multiplatform + moteur d'extensions de Tachidoku + lecteur). Il complète [ARCHITECTURE.md](ARCHITECTURE.md).
>
> **Avertissement.** Ce document est un inventaire technique et une synthèse des obligations ; ce n'est pas un avis juridique. Faire valider la distribution (App Store, source des composants MPL/GPL, OpenJDK) par une personne compétente avant publication.
>
> **Convention.** **Fait** = licence ou mention lue dans les dépôts référencés. **À confirmer** = licence ou périmètre non tranché dans les sources disponibles.

## 1. Synthèse

| Composant | Origine / version | Licence | Utilisation prévue | Obligations principales |
|---|---|---|---|---|
| Anikku (`android-reference/`) | Commit de la branche d'import ; `LICENSE`, copyrights Javier Tomás 2015, Mihon 2024, Aniyomi 2024 | **Apache-2.0** | UI, domaine, données, `source-api`, ressources | Copie de la licence, avis de copyright conservés, fichiers modifiés signalés, pas de `NOTICE` détecté dans le dépôt. |
| Aniyomi (`references/aniyomi/`) | Branche `master` du clone de référence | **Apache-2.0** | Modèles/contrats `source-api` et logique réutilisée | Mêmes obligations Apache-2.0 ; conserver les mentions des fichiers repris ; marquer les modifications. |
| Tachidoku (`references/tachidoku/`) | Commit `61c02c32c0f5cb6a7320c5804314159466a1d625` | **Autorisation de l'auteur** (déclarée par le porteur du projet) ; **aucun fichier `LICENSE`** dans le dépôt | Moteur d'extensions (`ExtensionHost/`), ponts C/JNI, services natifs non UI, adaptateur `ExtensionEngine` | Conserver une preuve écrite de l'autorisation et son périmètre. Le code original est couvert par cette autorisation, pas par une licence publique. Les composants tiers inclus restent soumis à leurs licences (Suwayomi, AndroidCompat, OpenJDK, bibliothèques). Marquer la provenance Tachidoku. |
| Suwayomi-Server | Commit `4081b05f02456ec099c85127dfa5253e968d48a7` (checkout de build) | **MPL-2.0** (racine) ; parties d'origine Tachiyomi/Mihon sous **Apache-2.0** (`server/src/main/kotlin/eu/kanade/tachiyomi/LICENSE`) ; modifications Suwayomi sous MPL-2.0 (README lignes 231-237) | Fichiers synchronisés dans l'hôte, couche de compatibilité, code adapté | Copyleft par fichier MPL-2.0 : source disponible (y compris pour l'exécutable), fichiers modifiés sous MPL, notices conservées, informer les destinataires. Pour les parties Apache-2.0 : licence, copyrights, modifications signalées. Aucun `NOTICE` détecté. |
| AndroidCompat et AndroidCompat:Config | Sous-projets de Suwayomi-Server au même commit ; 370 fichiers Kotlin/Java, dont 6 dans `Config` | Origine **Apache-2.0** (TachiWeb/TachiWeb-Server, copyright Andy Bao et contributeurs) ; modifications Suwayomi sous **MPL-2.0** (README Suwayomi) | Compilés depuis `vendor/suwayomi/AndroidCompat` et embarqués dans les JAR de l'hôte | Deux textes de licence et mentions de copyright ; fichiers modifiés MPL-2.0 ; source disponible ; pas de `NOTICE` détecté. |
| OpenJDK iOS | OpenJDK 27u, tag `jdk-27.0.1.1-ga`, recette `NucleusFramework/openjdk-mobile` commit `3419b7a39841edbccdf58ba0a301340d76e73f6d` | **GPL-2.0 avec exception Classpath** (OpenJDK ; à confirmer pour la recette et les patches) | `libjvm.a`, natifs JDK, `java.home` embarqués dans l'IPA | Fournir le code source correspondant du JDK distribué (y compris patches et scripts de build), conserver les notices ; l'exception Classpath autorise la liaison de l'app sous une autre licence. Vérifier les bibliothèques tierces de build (libffi 3.5.2, support Gluon). |
| libffi | 3.5.2, téléchargé par `build-jvm.sh` | MIT (à confirmer dans l'archive) | Liaison statique du runtime | Conserver la notice de licence. |
| Support mobile Gluon | `mobile-support-20250106.zip` | À confirmer | En-têtes CUPS pour le build JVM | Vérifier la licence avant distribution du binaire. |
| Bibliothèques de l'hôte et runtime | Voir §5 | Apache-2.0, MIT, BSD, MPL-2.0 selon la bibliothèque (à confirmer version par version) | JAR de l'hôte et du runtime | Conserver licences et attributions ; page de tiers ; vérifier les POM des artefacts téléchargés. |
| Interface Compose Multiplatform | Compose Multiplatform, Kotlin, Voyager, Coil 3, Ktor, SQLDelight, kotlinx, Koin, moko-resources | Principalement **Apache-2.0** (à confirmer selon versions) | UI, domaine, données, réseau, ressources | Licences et attributions ; page de tiers multiplateforme. |
| Frameworks Apple | AVFoundation/AVPlayer, WebKit, Network, Security, JavaScriptCore, UIKit, CoreGraphics, ImageIO, AppleArchive, Foundation, System | Frameworks système Apple | Hôte UIKit, WebView, TLS, images, lecteur, décompression | Conditions du SDK Apple et de l'App Store ; aucun code copyleft distribué avec l'app. |
| Lecteur vidéo optionnel | libmpv / MPVKit / FFmpeg (seulement si ajouté) | libmpv : **GPL-2.0+** par défaut ; MPVKit : **GPL-3.0** ; FFmpeg : **LGPL-2.1+** sans composants GPL, GPL sinon | Remplacement du lecteur AVPlayer si nécessaire | Voir §4 : obligations GPL et risque App Store. |
| Extensions et dépôts tiers | Keiyoushi, dépôts Aniyomi, APK installés par l'utilisateur | Licences propres à chaque extension/dépôt | Installées à la demande, non embarquées | Ne pas livrer d'extensions dans l'app ; afficher la provenance ; respecter les conditions des sites. |

## 2. Anikku et Aniyomi — Apache-2.0

**Faits.** `android-reference/LICENSE` et `references/aniyomi/LICENSE` contiennent Apache License 2.0. Les copyrights Anikku sont Javier Tomás (2015), Mihon Open Source Project (2024), Aniyomi Open Source Project (2024). Aucun `NOTICE` n'a été trouvé dans ces dépôts. Aniyomi contient des en-têtes Apache dans 44 fichiers sources.

**Obligations (Apache-2.0, section 4) — hypothèses de mise en œuvre.**

- Fournir une copie de la licence à chaque destinataire (par exemple `LICENSE` et la page d'attributions de l'app).
- Conserver les avis de copyright, brevets, marques et attributions d'origine.
- Signaler clairement les fichiers modifiés (en-tête ou fichier de modifications daté).
- Inclure une copie de `NOTICE` s'il existe : aucun n'a été détecté dans Anikku/Aniyomi ; ne pas en inventer.
- Ne pas utiliser les marques des projets d'une manière qui suggère une approbation (section 6).
- Les œuvres dérivées peuvent être distribuées sous d'autres conditions, à condition de respecter ces obligations (pas de copyleft par fichier).

## 3. Tachidoku — autorisation de l'auteur et composants tiers

**Faits.**

- Le dépôt `references/tachidoku` ne contient ni `LICENSE`, ni `NOTICE`, ni mention de licence dans `README.md` ; GitHub ne détecte aucune licence.
- Le porteur du projet déclare que l'auteur de Tachidoku a autorisé la réutilisation de son code. Cette autorisation est extérieure au dépôt.
- Le code Tachidoku réutilisé comprend notamment `ExtensionHost/` (hôte, registry, DTO, API), `Tachidoku/ExtensionRuntime/` (pont C/JNI, services TLS/WebView/images, runtime) et des adaptations de code Suwayomi/Mihon/Aniyomi.
- Tachidoku embarque des sources Suwayomi-Server (MPL-2.0/Apache-2.0), AndroidCompat et OpenJDK sans recopier leurs textes de licence dans son propre dépôt.

**Hypothèses et obligations.**

- Conserver par écrit l'autorisation de l'auteur : date, identité, dépôt/commit couvert, droit de copier, modifier et distribuer, y compris dans une application distribuée sur l'App Store, et durée. Idéalement, demander à l'auteur d'ajouter un `LICENSE` explicite au dépôt ; sinon joindre le courriel/accord au dossier de conformité.
- L'autorisation porte sur le code original de Tachidoku. Elle ne remplace pas les licences des composants tiers : Suwayomi/AndroidCompat restent MPL-2.0/Apache-2.0, OpenJDK reste GPL-2.0+CE, les bibliothèques gardent leurs licences.
- Marquer les fichiers repris de Tachidoku avec leur provenance et l'autorisation (par exemple dans `THIRD_PARTY_NOTICES` et dans un en-tête pour les fichiers originaux).
- Ne pas réutiliser les icônes, polices, images ou marques de Tachidoku sans vérifier qu'elles sont couvertes ou remplaçables.
- Pour tout fichier dérivé de Suwayomi : conserver l'en-tête MPL/Apache existant, ajouter un en-tête MPL-2.0 s'il manque, indiquer les modifications et fournir le source correspondant.

## 4. Lecteur vidéo et composants GPL

**Faits.**

- Tachidoku lit les vidéos avec AVPlayer (framework système Apple) ; Anikku Android utilise mpv (`mpv-android-lib`) et FFmpegKit Android.
- `VideoDto` transporte aussi des `playerOptions` inspirés des options mpv et des `timestamps` de générique ; AVPlayer ne les interprète pas tous.
- libmpv est distribué sous GPL-2.0+ par défaut. MPVKit (paquet iOS courant) est sous GPL-3.0. FFmpeg est sous LGPL-2.1+ s'il est compilé sans composants GPL, sous GPL sinon.

**Obligations.**

- **AVPlayer/AVFoundation** : aucun code copyleft dans l'app ; respecter les conditions du SDK Apple et de l'App Store. C'est le choix initial recommandé.
- **libmpv/MPVKit** : si intégré, l'app devient une œuvre soumise aux obligations GPL correspondantes (distribution du code source de l'app sous GPL compatible, notices, aucun ajout de restrictions). La GPL-3.0 est généralement considérée comme incompatible avec les conditions de l'App Store (restrictions d'installation/DRM) ; une revue juridique est obligatoire. Envisager alors une distribution hors App Store ou une licence commerciale si l'auteur de libmpv/MPVKit en propose une.
- **FFmpeg** : garder la notice de licence, fournir le code source ou une offre écrite pour les composants LGPL/GPL utilisés, permettre le remplacement/reliaison des bibliothèques LGPL ; un build statique iOS demande une analyse juridique spécifique.
- N'ajouter libmpv qu'après mesure des limites d'AVPlayer sur les flux réels et décision explicite sur la licence de l'app entière.

## 5. Bibliothèques et composants transitifs

**Faits.** L'hôte Tachidoku compile avec le catalogue de versions de Suwayomi (AndroidCompat) et un ensemble de bibliothèques : Kotlin, kotlinx.serialization/coroutines, OkHttp/Okio, Injekt, RxJava 1, JSoup, xmlutil, ASM, apksig, NanoHTTPD, Rhino, aircompressor, stubs Android, AndroidCompat. Le runtime iOS exclut GraalJS/Truffle, JCEF/KCEF, zstd natif et webp-imageio (`ExtensionHost/host/build.gradle.kts`). L'UI et le socle KMP utiliseront Compose Multiplatform, Kotlin/Native, Ktor (moteur Darwin), Coil 3, Voyager, SQLDelight, Koin, moko-resources.

**Licences connues ou attendues (à confirmer dans les POM/archives avant distribution).**

| Bibliothèque | Licence attendue | Remarque |
|---|---|---|
| Kotlin, kotlinx-coroutines, kotlinx-serialization, Ktor, Compose Multiplatform, Coil 3, Voyager, SQLDelight, Koin, moko-resources | Apache-2.0 | Vérifier version par version ; conserver les attributions. |
| OkHttp, Okio | Apache-2.0 | Utilisés par l'hôte et AndroidCompat. |
| Injekt (fork Mihon), RxJava 1, apksig, aircompressor | Apache-2.0 | Vérifier le POM pour Injekt. |
| JSoup | MIT | Conserver la notice. |
| ASM | BSD-3-Clause | Conserver la notice. |
| Rhino | MPL-2.0 | Utilisé à la place de QuickJS/GraalJS pour JavaScript côté hôte ; source disponible pour le JAR redistribué. |
| NanoHTTPD | BSD-3-Clause (à confirmer) | Utilisé par certaines extensions anime ; vérifier la version 2.3.1. |
| JNA | Apache-2.0 ou LGPL-2.1+ (double licence à confirmer) | Conservé dans les JAR de l'hôte pour AndroidCompat ; vérifier le POM. |
| Stubs Android (`com.github.Suwayomi:android-jar:1.0.0`) | À confirmer | Épinglé au commit `8d4db0594605e6567a39e4537564d9b5e7e90b7e` et SHA-256 ; vérifier la licence des stubs. |
| Logcat, autres petites bibliothèques reprises dans `ExtensionHost/host/src/main/kotlin/logcat` | À confirmer | Identifier l'origine et la licence avant distribution. |

**Obligations communes.** Tenir la liste des dépendances et de leurs licences dans le dépôt ; joindre les textes de licence ; proposer une page d'attributions dans l'app (remplacer `aboutLibraries` Android-only par une page multiplateforme ou une liste statique) ; pour toute bibliothèque MPL/GPL, fournir le source correspondant et conserver les notices.

## 6. OpenJDK et runtime embarqué

**Faits.** Le workflow construit OpenJDK 27u (`jdk-27.0.1.1-ga`) avec la recette `NucleusFramework/openjdk-mobile` au commit `3419b7a3…`, l'interpréteur Zero, pour `ios-device` et `ios-simulator`. Le build applique `patch-java-home.sh` (lecture de `JAVA_HOME`) et produit des bibliothèques statiques liées avec `-force_load`, `-Wl,-export_dynamic`, `STRIP_STYLE=non-global`, `DEAD_CODE_STRIPPING=NO`. `java.home` (~12 000 fichiers) est livré dans `java-home.aar` et déballé au premier lancement.

**Hypothèses d'obligations.**

- L'OpenJDK est sous GPL-2.0 avec exception Classpath. Distribuer `libjvm.a`, les natifs JDK et `java.home` impose de fournir le code source correspondant (OpenJDK utilisé + patches + scripts de build suffisants pour reproduire le binaire) et de conserver les notices.
- L'exception Classpath permet normalement de lier l'application sous une autre licence ; cette analyse doit être validée pour un embarquement statique iOS.
- Vérifier la licence de la recette `openjdk-mobile`, de `libffi` (MIT attendu) et du support Gluon ; joindre leurs notices et sources si requis.
- Ne pas publier l'IPA sans une offre de source claire (URL de dépôt/tag et archive) pour OpenJDK, Suwayomi et les fichiers MPL modifiés.

## 7. Fichiers Suwayomi-Server concernés (MPL-2.0 / Apache-2.0)

**Faits.** Le dépôt Suwayomi-Server (commit `4081b05f02456ec099c85127dfa5253e968d48a7`) contient `LICENSE` (MPL-2.0) à la racine et `server/src/main/kotlin/eu/kanade/tachiyomi/LICENSE` (Apache-2.0). Son README (lignes 231-237) précise : AndroidCompat vient de TachiWeb-Server, Apache-2.0, copyright 2019 Andy Bao et contributeurs ; des parties de Mihon/Tachiyomi sont adoptées sous Apache-2.0, copyright 2015 Javier Tomás ; **les modifications des deux bases sont sous MPL-2.0** comme le reste du projet. Aucun fichier `NOTICE` n'a été trouvé dans Suwayomi-Server.

### 7.1 Fichiers synchronisés par `syncSuwayomiSources`

Le build de Tachidoku (`ExtensionHost/host/build.gradle.kts`) copie depuis `vendor/suwayomi/server/src/main/kotlin` vers `build/generated/suwayomi-src` :

- **33 fichiers de code + `LICENSE`** sous `eu/kanade/tachiyomi/` (liste exacte ci-dessous) ;
- **5 fichiers** sous `suwayomi/tachidesk/manga/impl/util/` :

```text
eu/kanade/tachiyomi/App.kt
eu/kanade/tachiyomi/LICENSE
eu/kanade/tachiyomi/network/HttpException.kt
eu/kanade/tachiyomi/network/JavaScriptEngine.kt
eu/kanade/tachiyomi/network/MemoryCookieJar.kt
eu/kanade/tachiyomi/network/NetworkHelper.kt   (modifié par .github/ios/vendor-network.patch avant copie)
eu/kanade/tachiyomi/network/OkHttpExtensions.kt
eu/kanade/tachiyomi/network/PersistentCookieJar.kt
eu/kanade/tachiyomi/network/PersistentCookieStore.kt
eu/kanade/tachiyomi/network/ProgressListener.kt
eu/kanade/tachiyomi/network/ProgressResponseBody.kt
eu/kanade/tachiyomi/network/interceptor/RateLimitInterceptor.kt
eu/kanade/tachiyomi/network/interceptor/SpecificHostRateLimitInterceptor.kt
eu/kanade/tachiyomi/network/interceptor/UncaughtExceptionInterceptor.kt
eu/kanade/tachiyomi/network/interceptor/UserAgentInterceptor.kt
eu/kanade/tachiyomi/source/ConfigurableSource.kt
eu/kanade/tachiyomi/source/PreferenceScreen.kt
eu/kanade/tachiyomi/source/Source.kt
eu/kanade/tachiyomi/source/SourceFactory.kt
eu/kanade/tachiyomi/source/UnmeteredSource.kt
eu/kanade/tachiyomi/source/model/Filter.kt
eu/kanade/tachiyomi/source/model/FilterList.kt
eu/kanade/tachiyomi/source/model/MangasPage.kt
eu/kanade/tachiyomi/source/model/UpdateStrategy.kt
eu/kanade/tachiyomi/source/online/HttpSource.kt
eu/kanade/tachiyomi/source/online/ParsedHttpSource.kt
eu/kanade/tachiyomi/source/online/ResolvableSource.kt
eu/kanade/tachiyomi/util/JsoupExtensions.kt
eu/kanade/tachiyomi/util/PkceUtil.kt
eu/kanade/tachiyomi/util/chapter/ChapterRecognition.kt
eu/kanade/tachiyomi/util/chapter/ChapterSanitizer.kt
eu/kanade/tachiyomi/util/lang/CoroutinesExtensions.kt
eu/kanade/tachiyomi/util/lang/Hash.kt
eu/kanade/tachiyomi/util/lang/StringExtensions.kt
suwayomi/tachidesk/manga/impl/util/AndroidManifestParser.kt
suwayomi/tachidesk/manga/impl/util/BytecodeEditor.kt
suwayomi/tachidesk/manga/impl/util/ChildFirstURLClassLoader.kt
suwayomi/tachidesk/manga/impl/util/lang/JsonObject.kt
suwayomi/tachidesk/manga/impl/util/lang/RxCoroutineBridge.kt
```

**Licence de ces fichiers.** Les fichiers `eu/kanade/tachiyomi/**` viennent de Tachiyomi/Mihon (Apache-2.0) ; Suwayomi y a ajouté des modifications couvertes par MPL-2.0 (README). `NetworkHelper.kt` est en plus modifié par Tachidoku (patch : `setUserAgent`, réglages du dispatcher OkHttp, suppression du logging). Les cinq fichiers `suwayomi/tachidesk/**` sont du code Suwayomi sous MPL-2.0 (en-tête MPL présent pour `RxCoroutineBridge.kt` et `BytecodeEditor.kt` ; les autres n'ont pas d'en-tête lisible mais relèvent du même dépôt). **Conserver les deux licences (MPL-2.0 et Apache-2.0), les notices et le patch.**

### 7.2 AndroidCompat et AndroidCompat:Config

Tout le sous-projet `vendor/suwayomi/AndroidCompat` est compilé tel quel : 370 fichiers Kotlin/Java au total, dont 6 dans `AndroidCompat/Config` (385 fichiers avec les ressources et scripts de build). Origine Apache-2.0 (TachiWeb/TachiWeb-Server, copyright Andy Bao et contributeurs) ; modifications Suwayomi sous MPL-2.0 (README Suwayomi). Le sous-projet ne contient pas de fichier `LICENSE` propre : reprendre le `LICENSE` MPL-2.0 racine et le texte Apache-2.0, avec les crédits Andy Bao/TachiWeb et Suwayomi.

### 7.3 Fichiers Suwayomi modifiés ou adaptés, versionnés dans Tachidoku

**Adaptations explicites (MPL-2.0) :**

| Fichier dans Tachidoku | Preuve dans le code | Traitement |
|---|---|---|
| `.github/ios/vendor-network.patch` (s'applique à `eu/kanade/tachiyomi/network/NetworkHelper.kt`) | Patch fourni dans le dépôt | Le fichier patché reste MPL-2.0 ; conserver le patch comme forme source préférée de la modification. |
| `ExtensionHost/host/src/main/kotlin/yomu/host/ApkConverter.kt` | Commentaire : « Adapted from Suwayomi-Server's PackageTools and Extension (MPL-2.0) » | MPL-2.0 ; conserver/ajouter l'en-tête MPL-2.0 et l'attribution des modifications. |
| `ExtensionHost/host/src/main/kotlin/yomu/host/HostRuntime.kt` | Commentaire : « Mirrors the extension-related part of Suwayomi-Server's ServerSetup » ; utilise AndroidCompat/Koin | MPL-2.0 par prudence (adaptation) ; en-tête MPL-2.0 et notice de modification. |
| `ExtensionHost/host/src/main/kotlin/eu/kanade/tachiyomi/network/Requests.kt` | Commentaire : « Suwayomi's copy of this file, completed with the suspend request helpers Aniyomi's extensions-lib 16 adds » | Copie modifiée d'un fichier Suwayomi : MPL-2.0 (et attribution Apache-2.0 pour l'origine Tachiyomi) ; en-tête MPL + modifications. |
| `ExtensionHost/host/src/main/kotlin/eu/kanade/tachiyomi/source/CatalogueSource.kt` et `source/model/{SManga,SMangaImpl,SChapter,SChapterImpl,SMangaUpdate,Page}.kt` | Fichiers Suwayomi exclus du sync et remplacés par « the host's copies, which add tachiyomix 1.7's model members and lazy updates » (`host/build.gradle.kts`, `source/Source.kt`) | Copies/adaptations de fichiers Suwayomi : MPL-2.0 (origine Apache-2.0) ; en-têtes et registre des modifications. |
| `ExtensionHost/host/src/main/kotlin/suwayomi/tachidesk/manga/impl/util/source/GetSource.kt` | Même nom et même paquet que le fichier Suwayomi, mais contenu stand-in (« Stand-in for Suwayomi's source cache ») | MPL-2.0 par prudence tant qu'un diff n'a pas prouvé une réécriture indépendante ; l'upstream porte un en-tête MPL-2.0. |

**Remplacements homonymes exclus du sync (à statuer par diff avec Suwayomi) :**

- `ExtensionHost/host/src/main/kotlin/eu/kanade/tachiyomi/AppInfo.kt` (commentaire « Replaces Suwayomi's AppInfo.kt » ; semble réécrit, pas copié).
- `ExtensionHost/host/src/main/kotlin/eu/kanade/tachiyomi/network/interceptor/CloudflareInterceptor.kt` (commentaire « Replaces Suwayomi's CloudflareInterceptor » ; implémentation propre sans FlareSolverr).

Pour ces deux fichiers, indiquer dans un registre de provenance s'ils sont réécrits ou dérivés. En cas de dérivation, appliquer MPL-2.0 ; s'ils sont réellement indépendants, les laisser sous la licence du projet avec la preuve du diff.

**Candidats à vérifier par comparaison avec l'upstream (aucune mention explicite de copie trouvée) :**

- `ExtensionHost/host/src/main/kotlin/yomu/host/ExtensionRegistry.kt` (installation/chargement d'extensions, même rôle que `Extension.kt` côté Suwayomi).
- `ExtensionHost/host/src/main/kotlin/yomu/host/RepoIndex.kt` (lecture des index de dépôts).
- `ExtensionHost/host/src/main/kotlin/yomu/host/api/HostApi.kt` (API propre à Tachidoku, mais utilise les classes synchronisées et des bouts de logique Suwayomi, dont `serverFor`/`prepare`).
- Stubs Android locaux : `ExtensionHost/host/src/main/java/android/graphics/{Bitmap,BitmapFactory,Canvas,ImageCodec,Matrix,Paint,Rect,RectF,Typeface}.java`, `android/graphics/pdf/PdfRenderer.java`, `android/os/{Build,ParcelFileDescriptor}.java`, `android/text/StaticLayout.java`, `android/webkit/WebViewFactory.java`, `org/chromium/support_lib_glue/SupportLibReflectionUtil.java`. `Paint.java` et `Typeface.java` portent un en-tête Apache-2.0 (AOSP) ; les autres n'ont pas d'en-tête. Comparer avec `AndroidCompat/src/main/java` et avec AOSP avant de fixer leur licence.
- Paquets `ExtensionHost/host/src/main/kotlin/logcat/**`, `mihon/core/common/**`, `tachiyomi/core/common/**` : bibliothèques tierces ou code Mihon/Tachiyomi ; identifier l'origine exacte et la licence (Apache-2.0 pour Mihon/Tachiyomi, à confirmer pour `logcat`).
- Les sources Aniyomi sous `eu/kanade/tachiyomi/animesource/**` et `AniyomiUtilKt.java` ne viennent pas de Suwayomi : origine Aniyomi (Apache-2.0), conserver les notices et marquer les modifications.

## 8. Checklist de conformité avant distribution

**À faire dans le dépôt (hypothèses de mise en œuvre).**

- [ ] Conserver les textes `LICENSE` MPL-2.0 et Apache-2.0, les copyrights et les notices dans `THIRD_PARTY_NOTICES` et dans la page d'attributions de l'app.
- [ ] Conserver la preuve écrite de l'autorisation de Tachidoku (date, auteur, périmètre, commits) et l'ajouter au dossier de conformité ; demander à l'auteur un `LICENSE` explicite si possible.
- [ ] Marquer chaque fichier Tachidoku repris (provenance + autorisation) et chaque fichier Suwayomi modifié (en-tête MPL-2.0 + date + description).
- [ ] Publier une source correspondante complète par version distribuée : dépôt/tag, `ExtensionHost/`, patch `vendor-network.patch`, checkout Suwayomi épinglé `4081b05…`, commit `android-jar`, recette OpenJDK `3419b7a3…`, `build-jvm.sh`, `patch-java-home.sh`, build Xcode et scripts.
- [ ] Fournir l'offre de source OpenJDK (GPL-2.0+CE) et les notices libffi/Gluon.
- [ ] Inventorier les licences des dépendances Maven/Gradle/CocoaPods réellement embarquées (POM, LICENCE) et les ajouter à la page d'attributions.
- [ ] Ne pas embarquer d'extensions tierces ni de contenu protégé dans l'app.
- [ ] Ne pas embarquer `cloud-api-1.0.0.jar` (aucune licence) ni les parties Cloud/Sync de Tachimanga.
- [ ] Ne pas ajouter libmpv/MPVKit/FFmpeg sans décision de licence de l'app entière et revue juridique.
- [ ] Faire valider par un juriste la distribution App Store : OpenJDK statique, MPL-2.0, GPL éventuel, marques et attributions.

**Composants non utilisés dans cette architecture (pour éviter toute confusion) :** Tachimanga-Server (MPL-2.0), le JAR `cloud-api-1.0.0.jar` de Tachimanga (sans licence), Sorayomi (MPL-2.0), `mpv-android-lib`/FFmpegKit Android (non portables tels quels), le composant Cloud/Sync retiré des sources MPL de Tachimanga.
