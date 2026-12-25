# Références

Copies de lecture seule de dépôts publics, utilisées pour le portage iOS.
Chaque dossier est un instantané cloné avec `git clone --depth 1`.
Les fichiers `LICENSE` et `NOTICE` d'origine sont conservés tels quels.

## tachimanga

- **URL** : https://github.com/tachimanga/tachimanga
- **Commit** : `bf969562e989525b0f5b87d9b253b9d8e324ae80` (branche `main`)
- **Licence** : aucune licence fournie. Le dépôt public ne contient que `README.md` ; le code source de l'application n'est pas publié.
- **Rôle** : application iOS de référence (lecteur de mangas).

## tachimanga-server

- **URL** : https://github.com/tachimanga/Tachidesk-Server
- **Commit** : `2e52214106ffab02d13ff61a620def78414a8a45` (branche `master`)
- **Licence** : Mozilla Public License 2.0 (`LICENSE`).
- **Rôle** : fork du serveur utilisé par Tachimanga.

## sorayomi

- **URL** : https://github.com/Suwayomi/Tachidesk-Sorayomi
- **Commit** : `8351b2a3b679c269fc23adc773b3ea8767196ed8` (branche `main`)
- **Licence** : Mozilla Public License 2.0 (`LICENSE`).
- **Rôle** : interface Flutter inspirée de Tachiyomi.

## suwayomi-server

- **URL** : https://github.com/Suwayomi/Suwayomi-Server
- **Commit** : `c10e0a66367bf4053de972d4f55dfeaa27f5ac41` (branche `master`)
- **Licence** : Mozilla Public License 2.0 (`LICENSE`).
- **Rôle** : serveur d'origine (Suwayomi).

## aniyomi

- **URL** : https://github.com/aniyomiorg/aniyomi
- **Commit** : `97414446b8a95994c72dd33c41c971a89d4d25b8` (branche `main`)
- **Licence** : Apache License 2.0 (`LICENSE`).
- **Rôle** : version anime de Tachiyomi, source de l'API des extensions anime.

## tachidoku

- **URL** : https://github.com/Kix0u/Tachidoku
- **Commit** : `61c02c32c0f5cb6a7320c5804314159466a1d625` (branche `main`)
- **Licence** : aucune licence fournie. Aucun fichier `LICENSE`, aucune section de licence dans le README, aucune licence détectée par GitHub. Le dépôt embarque pourtant du code issu de Suwayomi-Server (MPL-2.0 et parties Apache-2.0) via `ExtensionHost/` ; les textes de licence de Suwayomi ne sont pas recopiés.
- **Rôle** : application SwiftUI pour iOS 26 qui exécute des extensions Mihon et Aniyomi sur l'iPhone, sans serveur : JVM OpenJDK embarquée (interpréteur Zero) avec un hôte Kotlin/JVM basé sur Suwayomi-Server, interpréteur Dalvik de repli, sources JavaScript dans JavaScriptCore, et lecteur vidéo AVPlayer pour les animes. Documentation : `README.md`, `EXTENSION-RUNTIME.md`, `MIHON-PARITY.md`, `PERFORMANCE.md`.

## tachimanga-docs

- **URL** : https://github.com/tachimanga/tachimanga.github.io
- **Commit** : `f918605dfdf82250147a374c0ddd6ad57bfdf22a` (branche `main`)
- **Licence** : aucune licence fournie. Aucun fichier `LICENSE` ni mention de licence dans le site ; aucune licence détectée par GitHub.
- **Rôle** : documentation utilisateur de Tachimanga (guides, FAQ, changelogs), publiée comme site statique.

## Remarques

- Aucun des sept dépôts ne contient de fichier `NOTICE`.
- Les dépôts `tachimanga`, `tachidoku` et `tachimanga-docs` ne fournissent aucune licence.
- Le dépôt `tachimanga` est accessible, mais il ne publie pas de code source (README seulement).
- `tachidoku` réutilise du code de Suwayomi-Server (`ExtensionHost/`), notamment via un checkout de Suwayomi-Server au commit `4081b05f02456ec099c85127dfa5253e968d48a7` pendant la CI, sans inclure les fichiers de licence MPL-2.0/Apache-2.0 correspondants. À traiter avant toute réutilisation.
- Les dossiers de références ne doivent pas être modifiés.
