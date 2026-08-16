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

## Organisation

Le projet est un monolithe modulaire organisé par domaines : `auth`, `users`, `catalog` et `shared` pour le premier lot. Les prochains lots ajouteront `cart`, `orders`, `payments`, `providers`, `promotions`, `notifications` et `admin`.

Les changements de base de données passent exclusivement par des migrations Flyway versionnées.
