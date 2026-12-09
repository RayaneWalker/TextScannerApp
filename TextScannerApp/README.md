# TextScannerApp — Application Android OCR

Application Android native développée en **Java** et **XML** (avec **ViewBinding** et **Material Components**) permettant de capturer des photos avec la caméra, d'appliquer un filtre de numérisation de document, d'extraire le texte hors ligne grâce à **ML Kit**, et de gérer un historique local consultable et recherchable avec **Room**.

---

## Fonctionnalités

- **Capture photo** : lancement de l'appareil photo via `ACTION_IMAGE_CAPTURE` et `FileProvider` (`com.textscanner.app.fileprovider`).
- **Extraction de texte (OCR)** : reconnaissance de texte (caractères latins) 100 % hors ligne via **ML Kit Text Recognition** (`16.0.1`).
- **Mode Scan (Document Enhancement)** : traitement d'image dans `ImageUtils.applyScanEffect()` :
  1. Conversion en niveaux de gris (`ColorMatrix`),
  2. Seuillage adaptatif local (bloc 15×15) pour réduire les ombres,
  3. Amélioration du contraste (`contrast = 1.8f`, `brightness = -30f`).
- **Historique local (Room + LiveData)** : sauvegarde du chemin de l'image, du texte extrait, de l'horodatage et de l'état du mode Scan dans la table `scan_history`.
- **Recherche et gestion** : recherche plein texte dans l'historique (`HistoryActivity`), vue détaillée (`DetailActivity`), copie dans le presse-papiers, suppression unitaire (appui long) ou suppression complète.

---

## Architecture du projet

```text
TextScannerApp/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/textscanner/app/
│       │   ├── activities/
│       │   │   ├── SplashActivity.java      # Écran de démarrage animé
│       │   │   ├── MainActivity.java        # Caméra, mode Scan, OCR, aperçu
│       │   │   ├── HistoryActivity.java     # Historique complet + recherche
│       │   │   └── DetailActivity.java      # Détail d'un scan enregistré
│       │   ├── adapters/
│       │   │   └── HistoryAdapter.java      # Liste avec DiffUtil
│       │   ├── database/
│       │   │   ├── ScanEntity.java          # Entité Room (table scan_history)
│       │   │   ├── ScanDao.java             # Requêtes SQL / LiveData
│       │   │   ├── ScanDatabase.java        # Singleton RoomDatabase
│       │   │   └── ScanRepository.java      # Accès asynchrone via ExecutorService
│       │   └── utils/
│       │       ├── OCRHelper.java           # Wrapper ML Kit Text Recognition
│       │       └── ImageUtils.java          # Filtre Scan, chargement/formatage
│       └── res/                             # Layouts XML, drawables, menus, values, xml
├── build.gradle
├── settings.gradle
└── gradle/wrapper/gradle-wrapper.properties
```

---

## Stack technique

| Composant | Technologie / Version |
|---|---|
| Langage | Java 8 (`VERSION_1_8`) |
| Interface | XML + ViewBinding + Material Components `1.12.0` |
| SDK Android | `minSdk 24` (Android 7.0) / `compileSdk` & `targetSdk 34` (Android 14) |
| Build | Android Gradle Plugin `8.2.2`, Gradle `8.2` |
| OCR | `com.google.mlkit:text-recognition:16.0.1` |
| Base de données | Room `2.6.1` + LiveData / ViewModel `2.8.2` |
| Chargement d'images | Glide `4.16.0` |

---

## Installation et compilation

### Prérequis
- Android Studio (version compatible AGP `8.2.2`, ex. Hedgehog ou plus récent)
- Android SDK 34
- JDK 8+ (ou JDK embarqué d'Android Studio)

### Étapes
1. Cloner le dépôt et l'ouvrir dans Android Studio.
2. Vérifier le chemin du SDK dans `local.properties` (non versionné) :
   ```properties
   sdk.dir=C:\\Users\\VOTRE_NOM\\AppData\\Local\\Android\\Sdk
   ```
3. Synchroniser Gradle pour télécharger les dépendances.
4. Lancer l'application sur un appareil physique (recommandé pour la caméra) ou un émulateur Android (API 24+).

---

## Permissions Android

Déclarées dans `app/src/main/AndroidManifest.xml` :
- `CAMERA` : capture de photos.
- `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`) et `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) : accès/sauvegarde sur les anciennes versions d'Android.
- `READ_MEDIA_IMAGES` : accès aux images sur Android 13+ (API 33+).
