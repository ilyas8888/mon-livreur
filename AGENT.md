# AGENT.md

## Objet

Ce fichier résume ce qui a été fait pendant la session du `2026-04-22` sur le projet `MonLivreur`, afin de reprendre rapidement le travail dans une prochaine session.

Projet concerné :

```text
C:\Claude\folder2\monlivreur
```

## Contexte du projet

MonLivreur est une API REST Spring Boot de mise en relation entre clients et livreurs dans une même ville.

Stack :
- Spring Boot 3
- Spring Security + JWT
- PostgreSQL + JPA
- WebSocket STOMP
- Swagger / OpenAPI
- Docker

Rôles métier :
- `CLIENT`
- `LIVREUR`
- `ADMIN`

## Ce qui était déjà présent avant cette session

Les éléments suivants ont été confirmés dans le dépôt :
- `Dockerfile`
- tests unitaires pour `AuthService`, `LivreurService`, `DemandeService`, `AvisService`
- intégration Anthropic / Claude dans `SuggestionLivreurService`
- `README.md`

## Travail réalisé dans cette session

### 1. Relecture complète du projet

Les éléments suivants ont été relus avant intervention :
- `pom.xml`
- `docker-compose.yml`
- tout `src/main`
- tout `src/test`
- mémoires Claude liées au projet

### 2. Diagnostic d'exécution locale

Le démarrage de l'application a été investigué.

Problèmes identifiés :
- conflit entre PostgreSQL local Windows et PostgreSQL Docker sur le port `5432`
- erreurs d'authentification PostgreSQL au démarrage Spring

Résultat final :
- l'application démarre correctement
- Swagger répond bien sur :

```text
http://localhost:8080/swagger-ui.html
```

### 3. Nettoyage de l'encodage

De nombreuses chaînes françaises étaient mal encodées.

Des corrections ont été faites dans les zones importantes :
- DTOs de requête
- contrôleurs
- services
- gestionnaire global d'exceptions
- seed de démonstration
- README

### 4. Durcissement des règles métier

#### `DemandeService`

Améliorations apportées :
- seul un `CLIENT` peut créer une demande
- interdiction de créer plusieurs demandes actives avec le même livreur
- statuts actifs considérés :
  - `EN_ATTENTE`
  - `ACCEPTEE`
  - `EN_COURS`
- notification du livreur si le client annule une demande

#### `AvisService`

Améliorations apportées :
- seul un `CLIENT` peut laisser un avis

#### `DemandeLivraisonRepository`

Ajout de :

```java
existsByClientIdAndLivreurIdAndStatutIn(...)
```

### 5. Mise à jour des tests unitaires

Les tests ont été ajustés pour couvrir les nouvelles règles.

Suite stable actuelle :
- `AuthServiceTest`
- `LivreurServiceTest`
- `DemandeServiceTest`
- `AvisServiceTest`

Commande validée :

```powershell
mvn "-Dtest=AuthServiceTest,LivreurServiceTest,DemandeServiceTest,AvisServiceTest" test
```

Résultat final validé :
- `21` tests
- `BUILD SUCCESS`

### 6. Démonstration du projet

#### Collection Postman

Ajout de :

```text
postman/MonLivreur.postman_collection.json
```

Flux couvert :
- inscription et connexion client
- inscription et connexion livreur
- création du profil livreur
- recherche et suggestion
- création d'une demande
- transitions de statuts
- ajout d'un avis

#### Seed de démonstration

Ajout de :

```text
src/main/java/com/monlivreur/config/DemoDataSeeder.java
```

Propriété ajoutée dans `application.yml` :

```yaml
demo:
  seed:
    enabled: false
```

Quand activé, le seed crée :
- un client de démo
- un livreur de démo
- un admin de démo
- une livraison déjà `LIVREE`
- un avis déjà créé

Comptes :
- `client.demo@monlivreur.local` / `secret123`
- `livreur.demo@monlivreur.local` / `secret123`
- `admin.demo@monlivreur.local` / `secret123`

### 7. CI GitHub Actions

Ajout de :

```text
.github/workflows/ci.yml
```

Le workflow :
- se lance sur `push` et `pull_request`
- utilise Java 17
- exécute uniquement les tests unitaires stables

### 8. Réécriture du README

Le `README.md` a été réécrit pour être plus propre et plus crédible en portfolio :
- français propre
- étapes de lancement claires
- explication du seed
- explication de la collection Postman
- présentation plus professionnelle du projet

## État actuel recommandé

Le projet est dans un meilleur état pour :
- démonstration
- portfolio GitHub
- reprise de travail
- entretien technique

## Session 2026-04-23

### Tests contrôleurs corrigés et complétés

Problème : `@MockBean JwtAuthFilter` avalait toutes les requêtes sans les passer au contrôleur.

Fix appliqué sur les 4 fichiers `*ControllerIntegrationTest` :
- `excludeFilters` exclut `SecurityConfig` et `JwtAuthFilter` du scan `@WebMvcTest`
- Suppression des `@MockBean JwtAuthFilter` et `@MockBean UserDetailsService`
- `ControllerTestSecurityConfig` fournit seul la chaîne de sécurité de test

Tests ajoutés :
- `AuthControllerIntegrationTest` : `loginShouldReturnToken`, `loginShouldReturnBadRequestWhenPayloadIsInvalid`
- `DemandeControllerIntegrationTest` : `creerShouldReturnBadRequestWhenPayloadIsInvalid`
- `AvisControllerIntegrationTest` : `ajouterAvisShouldReturnBadRequestWhenNoteIsInvalid`

Résultat final : **40 tests, BUILD SUCCESS**

## Prochaine étape : Frontend Angular

 Stack : Angular 17 + Angular Material + HttpClient
 Répertoire : `monlivreur-front/` (à côté de `monlivreur/`)
 Modules : auth, livreur, demande, avis, core (intercepteur JWT, AuthGuard)
 Pages : Login/Register, recherche livreurs, dashboard client, dashboard livreur
 À faire en premier : activer CORS dans Spring Boot