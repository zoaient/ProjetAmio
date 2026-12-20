# LightWatch

## SDK et versions utilisés

- Android SDK : `compileSdk 33` (API 33)
- Android minimum : `minSdk 26` (Android 8.0)
- Android cible : `targetSdk 29` (Android 10)
- Java : 11 (compatibilité source et cible)
- Android Gradle Plugin : `7.4.2`
- Gradle : `7.5`

## Prérequis

- Un JDK 11
- Android SDK avec la plateforme Android 33 installée
- Android Studio configuré avec ces composants

## Compiler et lancer dans Android Studio

1. Ouvrez le dossier du projet (`ProjetAmio`) dans Android Studio.
2. Synchronisez le projet avec Gradle si Android Studio le demande.
3. Vérifiez que la plateforme Android SDK 33 est installée.
4. Sélectionnez la configuration `app` et un émulateur ou un appareil Android
   connecté, puis cliquez sur **Run**.

Pour compiler sans lancer l'application, choisissez **Build > Make Project**.
Pour générer un APK de débogage, choisissez **Build > Build Bundle(s) / APK(s) >
Build APK(s)**. L'APK est généré dans
`app/build/outputs/apk/debug/app-debug.apk`.

La compilation peut aussi être lancée depuis la racine avec `gradle assembleDebug`.


## Tests

Pour exécuter les tests unitaires, lancez `gradle test` depuis la racine du projet
ou utilisez la tâche Gradle `app > Tasks > verification > test` dans Android Studio.


## Avancement 

TP 1,2,3 et 4 sans les parties facultatives.