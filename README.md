# MonLivreur

MonLivreur est une API REST Spring Boot de mise en relation entre clients et livreurs dans une même ville.

Le projet a été pensé comme un sujet de portfolio backend Java/Spring Boot, avec un périmètre métier simple à comprendre mais assez riche pour démontrer :
- authentification JWT
- sécurité par rôles
- gestion de profils métier
- workflow de demandes avec transitions de statuts
- notifications WebSocket
- système d'avis
- suggestion de livreur avec fallback local et intégration Anthropic configurable

## Fonctionnalités

### Authentification
- inscription client ou livreur
- connexion avec retour d'un token JWT

### Livreurs
- création ou mise à jour du profil livreur
- activation ou désactivation de la disponibilité
- recherche publique des livreurs disponibles par ville
- consultation publique du profil d'un livreur
- suggestion du meilleur livreur disponible selon la ville, la note et le tarif

### Demandes de livraison
- création d'une demande par un client
- changement de statut par le client ou le livreur
- historique des demandes côté client
- historique des livraisons côté livreur
- règles métier sur les transitions autorisées

### Avis
- ajout d'un avis uniquement après une livraison terminée
- consultation publique des avis d'un livreur
- recalcul automatique de `noteMoyenne` et `nombreAvis`

### Temps réel
- notifications WebSocket STOMP lors des événements importants

## Stack technique

- Java 17
- Spring Boot 3
- Spring Security + JWT
- Spring Data JPA
- PostgreSQL
- WebSocket STOMP
- Swagger / OpenAPI
- Docker + Docker Compose
- JUnit 5 + Mockito

## Rôles métier

- `CLIENT`
- `LIVREUR`
- `ADMIN`

## Structure du projet

```text
src/main/java/com/monlivreur
|- config
|- controller
|- dto
|- exception
|- model
|- repository
|- security
|- service
```

## Lancement en local

### Prérequis

- Java 17
- Maven 3.9+
- Docker Desktop

### 1. Ouvrir le projet

```bash
cd C:\Claude\folder2\monlivreur
```

### 2. Lancer PostgreSQL

```bash
docker compose up postgres
```

### 3. Lancer les tests unitaires stables

```bash
mvn "-Dtest=AuthServiceTest,LivreurServiceTest,DemandeServiceTest,AvisServiceTest" test
```

### 4. Démarrer l'application

```bash
mvn spring-boot:run
```

### 5. Ouvrir Swagger

```text
http://localhost:8080/swagger-ui.html
```

## Configuration

Les valeurs par défaut sont définies dans `src/main/resources/application.yml`.

Configuration principale :
- base PostgreSQL locale sur `localhost:5432`
- port applicatif `8080`
- JWT configuré dans `jwt.*`
- configuration Anthropic dans `anthropic.*`

### Variable d'environnement optionnelle

Pour activer la suggestion via Anthropic :

```bash
set ANTHROPIC_API_KEY=ta_cle_api
```

Si la clé n'est pas définie, l'API utilise un fallback local basé sur :
- `noteMoyenne`
- `nombreAvis`
- `tarif`

## Docker

Le projet contient :
- un `Dockerfile` multi-stage pour builder et exécuter l'application
- un `docker-compose.yml` avec :
  - `postgres`
  - `app`

Configuration utilisée côté application Docker :
- `SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/monlivreur_db`
- `SPRING_DATASOURCE_USERNAME=postgres`
- `SPRING_DATASOURCE_PASSWORD=postgres`

## Endpoints principaux

### Auth
- `POST /api/auth/register`
- `POST /api/auth/login`

### Livreurs
- `POST /api/livreurs/profile`
- `PATCH /api/livreurs/disponibilite`
- `GET /api/livreurs/search?ville=Casablanca&page=0&size=10`
- `GET /api/livreurs/{id}`
- `GET /api/livreurs/suggestion?ville=Casablanca`

### Demandes
- `POST /api/demandes`
- `PATCH /api/demandes/{id}/statut?statut=ACCEPTEE`
- `GET /api/demandes/mes-demandes`
- `GET /api/demandes/mes-livraisons`

### Avis
- `POST /api/avis`
- `GET /api/avis/livreur/{livreurId}`

## Démonstration API

Une collection Postman importable est disponible dans :

```text
postman/MonLivreur.postman_collection.json
```

Flux couvert :
- inscription et connexion d'un client
- inscription et connexion d'un livreur
- création du profil livreur
- recherche publique et suggestion
- création d'une demande
- transitions de statuts côté livreur
- ajout d'un avis côté client

Variables Postman incluses :
- `baseUrl`
- `clientToken`
- `livreurToken`
- `livreurId`
- `demandeId`

## Données de démonstration

Un seed de démonstration optionnel peut être activé pour précharger :
- un client de démo
- un livreur de démo avec profil complet
- un admin de démo
- une livraison déjà `LIVREE`
- un avis déjà créé

Activation dans `application.yml` :

```yaml
demo:
  seed:
    enabled: true
```

Comptes créés :
- `client.demo@monlivreur.local` / `secret123`
- `livreur.demo@monlivreur.local` / `secret123`
- `admin.demo@monlivreur.local` / `secret123`

## Exemple de flux métier

1. un client crée un compte
2. un livreur crée un compte
3. le livreur crée son profil et devient disponible
4. le client recherche un livreur dans sa ville
5. le client crée une demande de livraison
6. le livreur accepte puis termine la livraison
7. le client laisse un avis
8. la note moyenne du livreur est recalculée automatiquement

## Tests

Des tests unitaires JUnit 5 + Mockito couvrent :
- `AuthService`
- `LivreurService`
- `DemandeService`
- `AvisService`

CI GitHub Actions :
- workflow disponible dans `.github/workflows/ci.yml`
- exécution automatique des tests unitaires stables sur `push` et `pull_request`

## État actuel

Bloc déjà réalisé :
- `Dockerfile`
- tests unitaires des services principaux
- intégration de suggestion de livreur avec Anthropic + fallback local
- documentation Swagger accessible
- collection Postman de démonstration
- seed optionnel de données de démo

## Auteur

Projet réalisé dans un objectif de portfolio backend Java / Spring Boot.
