# AXIO — assistant IA côté serveur

Mod Forge **1.21.11 / 61.2.6**, Java 21. AXIO fonctionne côté serveur : les joueurs n'ont pas besoin d'installer le mod sur leur client.

## Fonctionnalités

- Réponses aux joueurs avec `/axio ask <message>`.
- Aide avec `/axio help`.
- Observations automatiques : connexion, déconnexion, messages du chat, blocs cassés/posés et mort.
- Appels Groq exécutés en arrière-plan pour ne pas bloquer le thread du serveur.
- Commentaires automatiques limités par joueur et globalement pour éviter le spam.
- Français uniquement, modèle par défaut `openai/gpt-oss-20b`.

## Configuration

1. Place `axio-1.0.0.jar` dans le dossier `mods` du serveur Forge.
2. Démarre le serveur une première fois pour générer `config/axio-common.toml`.
3. Arrête le serveur, puis renseigne `groqApiKey` avec ta clé Groq.
4. Vérifie `model = "openai/gpt-oss-20b"` et `autoComment = true`.
5. Redémarre le serveur.

**Ne publie jamais ta clé Groq** dans GitHub, le chat ou les logs.

## Compilation

Depuis ce dossier, avec Java 21 et Gradle 9.5 :

```bash
gradle build
```

Le JAR est généré dans `build/libs/axio-1.0.0.jar`.
