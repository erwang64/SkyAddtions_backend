# SkyAddition — Backend (Spring Boot 3 · JDK 21)

API REST de la vitrine de scènes MSFS 2024 **SkyAddition** : catalogue de scènes, Dev Updates, upload de captures d'écran et espace d'administration sécurisé par JWT.

## Lancer en développement local

1. **Démarrer la base MySQL via Docker** (exposée sur le port `3307` en local pour éviter tout conflit avec un MySQL existant sur `3306`) :
   ```powershell
   docker compose up -d
   ```

2. **Lancer le backend Spring Boot** dans le terminal :
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   L'API écoute sur `http://localhost:8080`.

### Compte Admin par défaut (dev)
Créé automatiquement au premier lancement si aucun administrateur n'existe en base :
- **Identifiant** : `admin`
- **Mot de passe** : `skyaddition2024` *(modifiable depuis l'onglet « Sécurité Compte » dans `/admin` ou via les variables `APP_ADMIN_USERNAME` / `APP_ADMIN_PASSWORD`)*

## Déploiement en production (Docker)

1. Copier `.env.example` vers `.env` et renseigner les mots de passe / secret JWT.
2. Lancer l'ensemble de la stack (MySQL + Backend JDK 21 + Frontend Nginx) :
   ```bash
   docker compose -f docker-compose.prod.yml --env-file .env up -d --build
   ```
