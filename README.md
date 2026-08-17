# AP Care API

Backend métier partagé par les applications web et mobile AP Care.

## Stack

- Java 21
- Spring Boot 4
- Spring Security
- Spring Data JPA
- PostgreSQL
- Flyway
- Maven

## Démarrage local

```bash
docker compose up -d postgres
./mvnw spring-boot:run
```

L'API écoute par défaut sur `http://localhost:8080`. La sonde de santé est disponible sur `GET /actuator/health`.

## Configuration

Copier les variables documentées dans `.env.example` dans votre environnement. Aucun secret réel ne doit être commité.

## Paiements Djomy

Le fournisseur par défaut est `mock`. Il permet de tester tout le tunnel localement sans compte marchand et confirme immédiatement le paiement.

Pour activer la sandbox Djomy, définir :

```bash
PAYMENT_PROVIDER=djomy
DJOMY_BASE_URL=https://sandbox-api.djomy.africa
DJOMY_CLIENT_ID=...
DJOMY_CLIENT_SECRET=...
WEB_BASE_URL=https://adresse-https-du-frontend
```

L’intégration suit le contrat public Djomy : authentification HMAC-SHA256, paiement avec redirection via `POST /v1/payments/gateway`, et webhook signé sur `POST /api/v1/public/payments/djomy/webhook`. Configurer cette dernière URL dans l’espace marchand en version V2. Les retours et annulations Djomy exigent des URLs HTTPS en dehors du mode simulé.

## Organisation

Le projet est un monolithe modulaire organisé par domaines : `auth`, `users`, `catalog`, `cart`, `orders`, `payments` et `shared`. Les prochains lots ajouteront `providers`, `promotions`, `notifications` et `admin`.

Les changements de base de données passent exclusivement par des migrations Flyway versionnées.
