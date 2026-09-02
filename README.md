# Mon EDT RT — appli Android pour ton emploi du temps ADE

Appli Android native (Kotlin) qui :
- télécharge ton flux iCal ADE (`data=...`),
- garde uniquement les cours de ton groupe (2A) + groupe 2 entier + classe entière,
- affiche l'emploi du temps trié par jour,
- vérifie les changements **toutes les heures** en arrière-plan et envoie une **notification** si un cours est ajouté, supprimé, ou modifié (horaire/salle),
- fonctionne hors-ligne en affichant la dernière version connue au lancement.

## Comment l'ouvrir et la compiler

1. Installe **Android Studio** (gratuit) : https://developer.android.com/studio
2. `File > Open`, sélectionne le dossier `AdeSchedule` (celui qui contient ce README).
3. Android Studio va te proposer de générer le **Gradle Wrapper** automatiquement (ce dossier n'en contient pas pour rester léger) — accepte, ça télécharge Gradle tout seul.
4. Laisse la synchronisation Gradle se terminer (ça télécharge les dépendances, connexion internet nécessaire).
5. Branche ton téléphone Android en USB avec le **débogage USB** activé (Paramètres > Options pour développeurs), ou utilise un émulateur.
6. Clique sur ▶️ Run.

Aucune compétence en dev n'est requise pour ces étapes, juste un peu de patience au premier démarrage (téléchargement des dépendances).

## Où sont les réglages importants

Tout est centralisé dans `app/src/main/java/com/example/adeschedule/Config.kt` :

```kotlin
const val ICS_URL = "..."       // ton flux iCal permanent
const val GROUP_TOKEN = "Gr2A"  // ton (sous-)groupe
const val SYNC_INTERVAL_HOURS = 1L
```

- **Si tu changes de groupe** (2B, une autre année...) : change juste `GROUP_TOKEN`.
- **Si ADE régénère ton URL** : remplace `ICS_URL`.
- **Si tu veux vérifier plus/moins souvent** : change `SYNC_INTERVAL_HOURS` (Android n'autorise pas moins de 15 minutes, donc `0.25` minimum en pratique — voir remarque ci-dessous si tu veux descendre sous 1h).

## Important — confidentialité

Ton URL `ICS_URL` contient un jeton personnel qui donne accès en lecture à ton planning. Elle est actuellement écrite en clair dans le code :

- Ne publie pas ce projet sur un dépôt GitHub public sans la retirer.
- Ne partage pas l'APK compilé avec d'autres personnes (elles auraient accès à ton flux, même si c'est juste en lecture).

## Comment ça marche (pour comprendre le code)

- `IcsParser.kt` — parseur ICS fait maison (pas de dépendance externe) : il "déplie" les lignes RFC5545, puis extrait UID / SEQUENCE / SUMMARY / LOCATION / DESCRIPTION / DTSTART / DTEND de chaque `VEVENT`.
- `ScheduleRepository.kt` — télécharge le flux, filtre par `GROUP_TOKEN`, et compare la nouvelle liste à celle sauvegardée (`SharedPreferences`) pour détecter les ajouts/suppressions/modifications.
- `SyncWorker.kt` — tâche `WorkManager` programmée pour tourner en arrière-plan toutes les heures (respecte les contraintes batterie d'Android).
- `NotificationHelper.kt` — construit et envoie les notifications Android.
- `MainActivity.kt` — écran principal : affiche le cache immédiatement, relance une vérification réseau, permet de tirer vers le bas pour forcer un rafraîchissement manuel.

## Limite technique (pas un bug)

Android ne permet pas à une appli de vérifier en tâche de fond plus souvent que toutes les **15 minutes**, et peut retarder l'exécution en mode veille profonde pour économiser la batterie. Une vérification toutes les heures, comme configuré ici, est fiable ; en dessous de 15-30 min, le système ignore la demande. Pour un flux quasi temps réel, la meilleure garantie reste d'ouvrir l'appli (elle vérifie aussi à chaque ouverture et via le tire-vers-le-bas).

## Si Android te bloque les notifications ou la synchro en arrière-plan

Certains téléphones (Xiaomi, Huawei, Samsung en mode économie d'énergie agressif...) tuent les tâches de fond des applis pas "whitelistées". Si les notifs n'arrivent pas :
1. Va dans Paramètres > Batterie > Mon EDT RT > désactive l'optimisation de batterie / autorise l'activité en arrière-plan.
2. Vérifie que la permission "Notifications" est bien accordée (Paramètres > Applis > Mon EDT RT > Notifications).
