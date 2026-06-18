# Rodzaje API używane w aplikacji

## 1) REST API (główne API aplikacji)

Aplikacja korzysta z REST API jako podstawowego sposobu komunikacji frontend <-> backend.  
To podejście dobrze pasuje do operacji CRUD i autoryzacji opartej o cookies/JWT (logowanie, pobieranie danych użytkownika, watchlista, dane rynkowe).

**W kodzie - endpointy REST:**
- [AuthController](backend/src/main/java/com/zti/stockwatcher/api/AuthController.java)
- [WatchlistController](backend/src/main/java/com/zti/stockwatcher/api/WatchlistController.java)
- [MarketController](backend/src/main/java/com/zti/stockwatcher/api/MarketController.java)
- [frontend/src/api.js](frontend/src/api.js) - wywołania `api.get`, `api.post`, `api.delete` (Axios)

**REST API komunikacja z API Alpha:** backend komunikuje się po REST także z zewnętrznym API Alpha Vantage przez `RestClient`:
- [MarketService](backend/src/main/java/com/zti/stockwatcher/service/MarketService.java)
- [AppConfig](backend/src/main/java/com/zti/stockwatcher/config/AppConfig.java)

## 2) SSE (Server-Sent Events) - strumieniowanie cen

Poza klasycznym REST aplikacja korzysta też z SSE (Server-Sent Events) do jednostronnego streamingu aktualizacji cen z backendu do frontendu.

**Dlaczego SSE zamiast np. WebSocket?**  
W tym przypadku aplikacja potrzebuje głównie push z serwera do klienta (bez dwukierunkowej, ciągłej komunikacji), więc SSE jest prostsze i wystarczające.

**Dowody w kodzie (SSE):**
- [StreamController](backend/src/main/java/com/zti/stockwatcher/api/StreamController.java) - `produces = MediaType.TEXT_EVENT_STREAM_VALUE`, `SseEmitter`
- [frontend/src/api.js](frontend/src/api.js) - `createPriceStream(...)` i `new EventSource(...)`



## 3) Baza danych i warstwa ORM (JPA/Hibernate)

Projekt używa relacyjnej bazy **MySQL**.  
Dostęp do bazy jest realizowany przez warstwę **ORM**: **Spring Data JPA + Hibernate**, dzięki czemu backend operuje na encjach i repozytoriach zamiast pisać ręcznie SQL dla typowych operacji.

**Dowody w kodzie (DB + ORM):**
- [backend/pom.xml](backend/pom.xml) - `spring-boot-starter-data-jpa` oraz `mysql-connector-j`
- [application.yml](backend/src/main/resources/application.yml) - konfiguracja `spring.datasource.*` i `spring.jpa.*`
- [User](backend/src/main/java/com/zti/stockwatcher/model/User.java), [WatchlistItem](backend/src/main/java/com/zti/stockwatcher/model/WatchlistItem.java) - encje JPA (`@Entity`, relacje, kolumny)
- [UserRepository](backend/src/main/java/com/zti/stockwatcher/repository/UserRepository.java), [WatchlistItemRepository](backend/src/main/java/com/zti/stockwatcher/repository/WatchlistItemRepository.java) - repozytoria `JpaRepository`

**Jak wygląda połączenie aplikacji z bazą:**
- Backend odczytuje `DATABASE_URL`, `DB_USERNAME`, `DB_PASSWORD` i na tej podstawie tworzy połączenie JDBC do MySQL (konfiguracja w `application.yml`).
- Hibernate mapuje encje (`User`, `WatchlistItem`) na tabele i przy starcie aktualizuje schemat (`ddl-auto: update`).
- Serwisy aplikacyjne korzystają z repozytoriów JPA, a te wykonują zapytania do MySQL.

**Środowiska uruchomieniowe (lokalnie i chmura):**
- Kubernetes: backend dostaje zmienne przez `backend-secret`/`backend-config` i działa z MySQL jako `StatefulSet` + `Service` - patrz [backend-deployment.yaml](k8s/backend-deployment.yaml), [mysql-statefulset.yaml](k8s/mysql-statefulset.yaml), [mysql-service.yaml](k8s/mysql-service.yaml).
- W wariancie produkcyjnym przykładowy secret wskazuje na zewnętrzny endpoint RDS (`...rds.amazonaws.com`) z SSL - patrz [backend-secret.example.yaml](k8s/backend-secret.example.yaml).



## 4) Technologia Jakarta i jej użycie w projekcie

### Czym jest Jakarta?

**Jakarta (Jakarta EE)** to standard Java dla aplikacji serwerowych (web, API, persistence, walidacja, servlet itp.).  
W praktyce w nowoczesnych projektach (jak Spring Boot 3+) najczęściej korzysta się z API `jakarta.*`, a framework (tu Spring) dostarcza implementację i integrację.

Najważniejsze cechy Jakarta używane tutaj:
- **Jakarta Persistence (JPA)** - mapowanie encji Java <-> tabele SQL.
- **Jakarta Validation** - walidacja danych wejściowych adnotacjami.
- **Jakarta Servlet** - obsługa elementów HTTP na poziomie serwera (np. `HttpServletResponse`).
- **Standaryzacja API** - kod bazuje na standardzie (`jakarta.*`), a nie na vendor-specific API.

### Czym jest JPA?

**JPA (Jakarta Persistence API)** to standard mapowania obiektowo-relacyjnego (ORM) w Javie.  
Pozwala opisywać dane jako klasy/encje (`@Entity`) i relacje między nimi, a framework (np. Hibernate) tłumaczy to na operacje SQL wykonywane na bazie danych.

### Jak Jakarta jest realizowana w Twoim projekcie?

Projekt jest oparty o Spring Boot 3.3.5, który używa przestrzeni nazw `jakarta.*`:
- [backend/pom.xml](backend/pom.xml) - `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-web`.

Konkretne miejsca użycia:
- **JPA / Persistence:**  
  [User](backend/src/main/java/com/zti/stockwatcher/model/User.java), [WatchlistItem](backend/src/main/java/com/zti/stockwatcher/model/WatchlistItem.java)  
  (`@Entity`, `@Table`, `@Id`, `@ManyToOne`, `@JoinColumn` z `jakarta.persistence`).
- **Validation:**  
  [AuthDtos](backend/src/main/java/com/zti/stockwatcher/api/dto/AuthDtos.java), [WatchlistDtos](backend/src/main/java/com/zti/stockwatcher/api/dto/WatchlistDtos.java), [AuthController](backend/src/main/java/com/zti/stockwatcher/api/AuthController.java)  
  (`@Email`, `@NotBlank`, `@Size`, `@Valid`).
- **Servlet API (HTTP response/cookies):**  
  [AuthController](backend/src/main/java/com/zti/stockwatcher/api/AuthController.java), [CookieFactory](backend/src/main/java/com/zti/stockwatcher/security/CookieFactory.java)  
  (`jakarta.servlet.http.HttpServletResponse`).

### Struktura katalogowa projektu (warstwa Jakarta backend)

Główny kod backendu:
- `backend/src/main/java/com/zti/stockwatcher/`

Kluczowe pakiety:
- `api/` - kontrolery HTTP (REST/SSE), wejście do aplikacji.
- `api/dto/` - kontrakty request/response + walidacja `jakarta.validation`.
- `model/` - encje JPA (`jakarta.persistence`) mapowane na tabele MySQL.
- `repository/` - repozytoria Spring Data JPA (`JpaRepository`), operacje DB.
- `service/` - logika biznesowa.
- `security/` - JWT, cookies, kontekst autoryzacji (`HttpServletResponse` itp.).
- `config/` - konfiguracja beanów i aplikacji.
- `exception/` - obsługa błędów API.
- `events/` - eventy domenowe / AOP.

Konfiguracja środowiska:
- `backend/src/main/resources/application.yml` - datasource/JPA i pozostałe ustawienia runtime.

## 5) Logowanie, debugowanie i śledzenie aplikacji

W projekcie logowanie jest realizowane głównie przez mechanizm **eventów domenowych** oparty o AOP (Aspect-Oriented Programming):
- Metody biznesowe są oznaczane adnotacją `@TrackEvent` (np. logowanie użytkownika, rejestracja, operacje watchlisty, wyszukiwanie rynku).
- Aspekt [DomainEventAspect](backend/src/main/java/com/zti/stockwatcher/events/DomainEventAspect.java) przechwytuje wywołanie metody, publikuje `DomainEvent`, a następnie zapisuje log:
  - `INFO` dla sukcesu,
  - `WARN` dla błędu (z treścią komunikatu wyjątku).

**Najważniejsze miejsca w kodzie:**
- [TrackEvent](backend/src/main/java/com/zti/stockwatcher/events/TrackEvent.java)
- [DomainEvent](backend/src/main/java/com/zti/stockwatcher/events/DomainEvent.java)
- [DomainEventAspect](backend/src/main/java/com/zti/stockwatcher/events/DomainEventAspect.java)
- Przykłady użycia adnotacji: [AuthService](backend/src/main/java/com/zti/stockwatcher/service/AuthService.java), [WatchlistService](backend/src/main/java/com/zti/stockwatcher/service/WatchlistService.java), [MarketService](backend/src/main/java/com/zti/stockwatcher/service/MarketService.java)

W Kubernetes logi backendu pobiera się standardowo z podów/deploymentu (np. `kubectl logs deployment/backend -n stock-watcher`), a stan aplikacji do monitorowania i debugowania dostępności wspiera endpoint zdrowia [HealthController](backend/src/main/java/com/zti/stockwatcher/api/HealthController.java) (`/healthz`) używany też przez readiness/liveness probe w [backend-deployment.yaml](k8s/backend-deployment.yaml).
