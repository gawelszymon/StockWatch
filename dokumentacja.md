# Dokumentacja projektu Stock Watcher

## 1. Cel projektu

`Stock Watcher` to aplikacja webowa do wygodnego monitorowania wybranych spolek gieldowych bez nadmiarowych funkcji i przeciazonego interfejsu.  
Projekt jest nastawiony na szybki dostep do danych rynkowych, stabilne dzialanie przy duzym ruchu i prosty przeplyw uzytkownika: logowanie -> watchlista -> wykres/odswiezane ceny.

## 2. Zakres funkcjonalny

Najwazniejsze funkcjonalnosci:

- rejestracja i logowanie uzytkownika,
- utrzymanie sesji po zalogowaniu (cookie + JWT),
- indywidualna watchlista przypisana do konta,
- dodawanie i usuwanie spolek z watchlisty,
- wyszukiwarka spolek oparta o zewnetrzne API Alpha Vantage,
- podglad wykresu kursu,
- odswiezanie cen w czasie rzeczywistym przez SSE.

Glowne endpointy API:

- Auth: `/api/v1/auth/register`, `/api/v1/auth/login`, `/api/v1/auth/refresh`, `/api/v1/auth/logout`, `/api/v1/auth/me`
- Watchlista: `/api/v1/watchlists/me`, `/api/v1/watchlists/me/items`, `/api/v1/watchlists/me/items/{symbol}`
- Rynek: `/api/v1/companies/search`, `/api/v1/markets/quotes`, `/api/v1/markets/charts/{symbol}`
- Streaming: `/api/v1/stream/prices` (SSE)

## 3. Architektura systemu

Architektura aplikacji jest warstwowa i rozdziela frontend, backend, baze danych oraz integracje zewnetrzne:

- **Frontend (React + Vite)** - UI, routing i wywolywanie API.
- **Backend (Spring Boot 3 / Java 21)** - logika biznesowa, autoryzacja, API REST i SSE.
- **Baza danych (MySQL)** - persystencja uzytkownikow oraz watchlist.
- **Zewnetrzne API (Alpha Vantage)** - wyszukiwanie spolek.

W modelu cloud komponenty uruchamiane sa na Kubernetes (EKS), obrazy trzymane sa w ECR, a baza produkcyjna dziala na AWS RDS MySQL.

## 4. Technologie i stack

### Frontend

- React 18
- Vite
- React Router
- Axios (`withCredentials`) do REST
- EventSource do SSE
- Recharts do wizualizacji wykresow

### Backend

- Spring Boot 3.3.5
- Spring Web (REST + SSE)
- Spring Data JPA + Hibernate
- Jakarta Validation
- Spring AOP (zdarzenia domenowe)
- JWT (jjwt) + cookies
- MySQL Connector/J

### DevOps i infra

- Docker
- Kubernetes (manifesty + Kustomize)
- Terraform
- AWS (VPC, EKS, ECR, RDS)
- GitHub Actions (CI/CD)

## 5. Paradygmat Jakarta w projekcie

Projekt korzysta z ekosystemu `jakarta.*` dostarczanego przez Spring Boot 3:

- **Jakarta Persistence** (`jakarta.persistence`) do mapowania encji na tabele,
- **Jakarta Validation** (`jakarta.validation`) do walidacji danych wejsciowych,
- **Jakarta Servlet** (`jakarta.servlet`) do pracy z warstwa HTTP (np. cookies i odpowiedz).

Dzieki temu backend opiera sie na standardzie Jakarta, a nie na vendor-specific API.

## 6. Paradygmat JPA i model danych

Warstwa dostepu do danych jest zrealizowana przez Spring Data JPA:

- encje: `User`, `WatchlistItem`,
- relacja: `WatchlistItem` -> `User` (`ManyToOne`),
- unikalnosc: `(user_id, symbol)` w watchliscie,
- repozytoria: `JpaRepository` (np. `UserRepository`, `WatchlistItemRepository`),
- automatyczna synchronizacja schematu (`ddl-auto: update`).

Korzyosci podejscia JPA:

- mniej recznego SQL w kodzie aplikacji,
- czystsza warstwa serwisowa,
- szybsze utrzymanie i rozwoj modelu danych.

## 7. Integracja z API gieldowym Alpha Vantage

Aplikacja laczy sie z **Alpha Vantage**, czyli publicznym API rynkowym udostepniajacym m.in. notowania i wyszukiwanie instrumentow.

W tym projekcie:

- endpoint backendowy wyszukiwania spolek (`/api/v1/companies/search`) wykonuje zapytanie REST do `https://www.alphavantage.co/query`,
- uzywana funkcja: `SYMBOL_SEARCH`,
- parametry: `keywords` i `apikey`.

Wazna cecha implementacji:

- gdy klucz API nie jest skonfigurowany albo API zwroci blad, backend przechodzi na lokalny fallback (lista testowa), dzieki czemu UI nadal dziala.

## 8. Bezpieczenstwo i sesja

Model autoryzacji:

- JWT (access + refresh token),
- tokeny przekazywane przez cookies,
- `withCredentials` po stronie frontendu,
- endpointy zabezpieczone przez kontekst autoryzacji backendu.

Daje to prosty model sesyjny, przyjazny dla aplikacji webowej i latwy do wdrozenia za reverse proxy.

## 9. High Availability - dlaczego i jak

### Dlaczego HA jest krytyczne

Aplikacje gieldowe obsluguja dane wrazliwe czasowo. Nawet krotka niedostepnosc:

- pogarsza UX,
- zwieksza ryzyko blednych decyzji uzytkownika,
- obniża wiarygodnosc produktu.

### Jak projekt realizuje HA

- po **2 repliki** backendu i frontendu w Kubernetes,
- readiness/liveness probe dla automatycznego odcinania niesprawnych podow,
- rolling update i mozliwosc rollbacku deploymentu,
- fallback dla czesci danych rynkowych (ograniczenie skutkow awarii API zewnetrznego),
- separacja warstw (frontend/backend/DB), co ulatwia niezalezne skalowanie.

## 10. CAP theorem w projekcie (zgodnie z blueprint)

Wymagania blueprint:

- **Consistency - REQUIRED**
- **Availability - REQUIRED**
- **Partition tolerance - Optional (2/3)**

Interpretacja i realizacja:

- **Consistency (C):** dane watchlisty i kont uzytkownikow sa trwale i spojne (MySQL + ograniczenia relacyjne + JPA).
- **Availability (A):** wieloreplikowy frontend/backend, probe i mechanizmy rollout/rollback utrzymuja dostepnosc API.
- **Partition tolerance (P):** nie jest glownym celem architektury (brak pelnego, wieloregionowego AP). W praktyce system ogranicza skutki problemow sieciowych przez retry/fallback i zdrowe praktyki K8s, ale priorytet biznesowy to C + A.

## 11. Infrastruktura AWS i Terraform

Terraform tworzy kluczowe elementy:

- VPC z podsieciami publicznymi i prywatnymi,
- EKS (Kubernetes) z managed node group,
- repozytoria ECR (backend i frontend),
- RDS MySQL + security group i subnet group.

To daje powtarzalne, wersjonowane i audytowalne podejscie do infrastruktury (IaC).

## 12. Proces wdrazania (end-to-end)

### Etap 1: Budowa obrazow Docker

- backend: obraz Java/Spring Boot,
- frontend: obraz z buildem React/Vite i serwowaniem statycznym.

### Etap 2: Push do ECR

- obrazy tagowane SHA commita oraz `latest`,
- przechowywanie artefaktow runtime w centralnym rejestrze.

### Etap 3: Deploy na EKS (Kubernetes)

- namespace, configmap, secret,
- deployment + service dla backendu,
- deployment + service dla frontendu,
- ingress NGINX z routingiem:
  - `/api` -> backend,
  - `/` -> frontend.

### Etap 4: Baza danych

- produkcyjnie: RDS MySQL (domyslny model),
- opcjonalnie: MySQL StatefulSet in-cluster do celow naukowych/laboratoryjnych.

### Etap 5: CI/CD

- **CI**: budowa backendu i frontendu przy PR/push,
- **CD**: budowa obrazow, push do ECR, apply manifestow K8s, aktualizacja image tagow, kontrola rolloutu.

## 13. Konfiguracja srodowiska

Przykladowe zmienne runtime backendu:

- `DATABASE_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET_KEY`
- `ALPHA_VANTAGE_API_KEY`
- `CORS_ORIGINS`
- `COOKIE_SECURE`

Sekrety sa przechowywane jako Kubernetes Secret / GitHub Secrets, a nie w repozytorium.

## 14. Utrzymanie i operacje

Rekomendowane praktyki utrzymaniowe:

- monitorowanie zdrowia (`/healthz`) i logow podow,
- regularna rotacja sekretow,
- testowanie procedury rollback,
- okresowa aktualizacja zaleznosci i obrazow,
- utrzymywanie min. 2 replik krytycznych komponentow aplikacji.

## 15. Podsumowanie

`Stock Watcher` to spojny projekt full-stack, ktory laczy:

- nowoczesny frontend React,
- backend Spring Boot oparty o standardy Jakarta,
- persystencje JPA/MySQL,
- integracje z API rynkowym Alpha Vantage,
- produkcyjne podejscie do wdrozenia i utrzymania (AWS + Terraform + Kubernetes + CI/CD).

W efekcie aplikacja realizuje cel biznesowy: prosty, szybki i stabilny podglad wybranych spolek gieldowych.
