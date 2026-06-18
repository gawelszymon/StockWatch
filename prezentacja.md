# Prezentacja projektu Stock Watcher

## O co chodzi w tym projekcie

Prosta i konkretna aplikacja do sledzenia wybranych spolek.  
Pomysl byl taki, zeby uzytkownik nie musial przebijac sie przez przeladowane ekrany, tylko od razu widzial to, co najwazniejsze: swoja watchliste, wykres i aktualizacje cen.

To rozwiazanie jest skierowane do osob, ktore chca miec szybki podglad rynku bez zbednych funkcji.

## Co potrafi aplikacja

Najwazniejsze funkcjonalnosci:

- rejestracja i logowanie,
- utrzymanie sesji po zalogowaniu,
- wlasna watchlista per uzytkownik,
- dodawanie i usuwanie spolek z watchlisty,
- wyszukiwanie spolek po nazwie/symbolu,
- podglad wykresu dla wybranej spolki,
- strumieniowe odswiezanie cen przez SSE.
- symulowany mechanizm przewidywania trendu spółki

Przeplyw jest prosty: logowanie -> dashboard -> wybieram spolke -> widze wykres i odswiezane dane.

## Jak to zostalo zrealizowane

System jest podzielony na czytelne warstwy:

- **frontend** obsluguje widoki i interakcje,
- **backend** udostepnia API i logike biznesowa,
- **baza danych** trzyma uzytkownikow i watchliste,
- **integracja z API zewnetrznym** dostarcza dane o spolkach.

Dzieki temu kazdy element ma swoje odpowiedzialnosci i da sie go rozwijac niezaleznie.

## Technologie - frontend

Frontend jest oparty o:

- React + Vite,
- React Router (nawigacja po widokach),
- Axios (REST API, `withCredentials`),
- EventSource (SSE),
- Recharts (wizualizacja wykresow).

To zestaw, ktory jest lekki, szybki i dobrze pasuje do aplikacji typu dashboard.

## Technologie - backend

Backend zostal zbudowany na:

- Java 21,
- Spring Boot 3,
- Spring Web (REST + SSE),
- Spring Data JPA + Hibernate,
- Jakarta Validation,
- JWT + cookies,
- MySQL.

Do tego dochodzi AOP (zdarzenia domenowe), co pomaga w logowaniu i utrzymaniu porzadku w logice biznesowej.

## Paradygmat Jakarta - jak jest realizowany

W praktyce projekt korzysta ze standardu `jakarta.*`, ktory jest domyslny dla Spring Boot 3.

Najwazniejsze obszary:

- `jakarta.persistence` - encje i mapowanie do bazy,
- `jakarta.validation` - walidacja danych wejsciowych,
- `jakarta.servlet` - praca z HTTP i cookies.

Dzieki temu kod backendu jest oparty o standard i latwiej go utrzymac lub rozwijac.

## Paradygmat JPA - jak jest realizowany

JPA odpowiada za warstwe persystencji:

- encje: `User`, `WatchlistItem`,
- repozytoria: `UserRepository`, `WatchlistItemRepository`,
- relacja user -> watchlista,
- unikalnosc symbolu w watchliscie danego uzytkownika.

W praktyce oznacza to, ze pracujemy glownie na obiektach Java, a nie na recznie pisanym SQL przy kazdej operacji.

## Polaczenie z zewnetrznym API gieldowym (Alpha)

Aplikacja laczy sie z **Alpha Vantage** (czesto skrotowo nazywanym po prostu Alpha), czyli publicznym API do danych rynkowych.

W projekcie wykorzystywany jest przede wszystkim mechanizm wyszukiwania:

- backend wysyla zapytanie do `https://www.alphavantage.co/query`,
- uzywa funkcji `SYMBOL_SEARCH`,
- przekazuje `keywords` i `apikey`,
- mapuje odpowiedz do formatu aplikacji.

Wazne: jesli API key nie jest ustawiony albo Alpha chwilowo nie odpowiada, backend ma fallback lokalny. Dzieki temu aplikacja nie "wysiada" i dalej daje uzytkownikowi sensowne wyniki.

## Architektura systemu

Na poziomie logicznym:

1. Uzytkownik korzysta z frontendu (React).
2. Frontend komunikuje sie z backendem przez REST i SSE.
3. Backend zapisuje dane uzytkownika i watchlisty w MySQL.
4. Backend pobiera dane wyszukiwania spolek z Alpha Vantage.

Na poziomie wdrozeniowym:

- frontend i backend dzialaja jako osobne deploymenty w Kubernetes,
- sa wystawione przez Ingress (sciezki `/` i `/api`),
- obrazy sa wersjonowane i trzymane w ECR.

## Schemat endpointow

"maping" API - kontrast backendu:

```text
AUTH
POST   /api/v1/auth/register        -> rejestracja konta
POST   /api/v1/auth/login           -> logowanie (ustawienie cookies)
POST   /api/v1/auth/refresh         -> odswiezenie tokenu dostepu
POST   /api/v1/auth/logout          -> wylogowanie
GET    /api/v1/auth/me              -> dane zalogowanego uzytkownika

WATCHLIST
GET    /api/v1/watchlists/me                -> lista obserwowanych spolek
POST   /api/v1/watchlists/me/items          -> dodanie spolki do watchlisty
DELETE /api/v1/watchlists/me/items/{symbol} -> usuniecie spolki z watchlisty

MARKET
GET    /api/v1/companies/search?q=...                    -> wyszukiwanie spolki (Alpha Vantage)
GET    /api/v1/markets/quotes?symbols=AAPL,MSFT          -> aktualne ceny dla listy symboli
GET    /api/v1/markets/charts/{symbol}?range=1D&interval=1m -> dane wykresu

STREAMING (SSE)
GET    /api/v1/stream/prices?symbols=AAPL,MSFT
       Content-Type: text/event-stream
       -> cykliczne eventy "prices" do frontendu
```

## Schemat bazy danych

Model danych jest prosty i celowo ograniczony do tego, co potrzebne:

```text
+---------------------+             +------------------------------+
|        users        | 1         N |       watchlist_items        |
+---------------------+-------------+------------------------------+
| id (PK)             |             | id (PK)                      |
| email (UNIQUE)      |             | user_id (FK -> users.id)     |
| password_hash       |             | symbol                       |
| created_at          |             | company_name                 |
+---------------------+             | created_at                   |
                                    +------------------------------+

UNIQUE CONSTRAINT: (user_id, symbol)
-> ten sam uzytkownik nie moze dodac dwa razy tego samego symbolu.
```

## Infrastruktura i wdrozenie (AWS + Terraform + Kubernetes)

Infrastruktura w AWS jest stawiana przez Terraform:

- VPC + podsieci,
- EKS (klaster Kubernetes),
- ECR (repozytoria obrazow),
- RDS MySQL (baza produkcyjna).

Po stronie Kubernetes:

- namespace dla aplikacji,
- deploymenty backendu i frontendu (po 2 repliki),
- serwisy wewnetrzne,
- ingress NGINX,
- configmap i secret.

To daje powtarzalny proces i latwe odtworzenie srodowiska.

## Jak wyglada infrastruktura Kubernetes (w praktyce)

W tym projekcie Kubernetes jest "warstwa operacyjna", ktora trzyma aplikacje stale dostepna.

### 1) Nodes (wezly klastra)

- Klaster EKS ma pule worker nodes (EC2), na ktorych uruchamiane sa pody.
- Kazdy node udostepnia CPU i RAM dla kontenerow.
- Przy wiekszym obciazeniu mozna skalowac node group (wiecej wezlow).

### 2) Namespaces

- `stock-watcher` - namespace aplikacyjny (backend, frontend, serwisy, ingress, sekrety).
- `ingress-nginx` - kontroler ingress, czyli warstwa wejscia HTTP/HTTPS.
- `cert-manager`, `kube-system`, `default` itd. - przestrzenie systemowe i infrastrukturalne.

Namespace porzadkuje zasoby i ulatwia operacje (monitoring, logi, RBAC, izolacja).

### 3) Deployments -> ReplicaSets -> Pods

- `Deployment` opisuje stan docelowy aplikacji (np. backend: 2 repliki, frontend: 2 repliki).
- Kubernetes tworzy pod spodem `ReplicaSet`, ktory pilnuje liczby podow.
- `Pod` to najmniejsza jednostka uruchomieniowa (kontener backendu albo frontendu).

W praktyce:

- gdy pod padnie, ReplicaSet automatycznie uruchamia nowy,
- przy update obrazu Deployment robi rolling update (bez twardego zatrzymania calej uslugi),
- w razie problemu mozliwy jest rollback do poprzedniej wersji.

### 4) Services i Ingress

- `Service` (ClusterIP) wystawia stabilny adres wewnetrzny dla deploymentu.
- Backend i frontend maja osobne Service.
- `Ingress` (NGINX) kieruje ruch:
  - `/` -> frontend,
  - `/api` -> backend.

To pozwala uzytkownikowi wejsc jednym adresem, mimo ze pod spodem dzialaja oddzielne komponenty.

### 5) Config i sekrety

- `ConfigMap` trzyma konfiguracje niesekretna (np. cors, environment).
- `Secret` trzyma dane wrazliwe (DB password, JWT secret, API key).
- Pody dostaja to jako zmienne srodowiskowe.

### 6) Schemat przeplywu ruchu

```text
Uzytkownik
   |
   v
[Ingress NGINX]
   |--------------------> [Service frontend] -> [Pods frontend x2]
   |
   +--------------------> [Service backend]  -> [Pods backend x2] -> [RDS MySQL]
                                                  |
                                                  +-> [Alpha Vantage API]
```

## Dlaczego taka konfiguracja daje High Availability i low latency

### High Availability

- **Wiele replik** backendu i frontendu - awaria jednego poda nie zatrzymuje systemu.
- **Self-healing** ReplicaSet - uszkodzony pod jest automatycznie odtwarzany.
- **Readiness/Liveness probes** - ruch trafia tylko do zdrowych instancji.
- **Rolling update + rollback** - wdrozenia bez dlugiego downtime i szybki powrot przy bledzie.
- **Rozdzielenie warstw** (frontend/backend/DB) - awaria jednego komponentu nie "zabija" calej aplikacji.

### Low latency

- **Routing po Ingress + Service** jest prosty i lokalny wewnatrz klastra.
- **Replikacja podow** zmniejsza kolejki zapytan przy skokach ruchu.
- **Podzial odpowiedzialnosci** (frontend statyczny, backend API, osobna baza) ogranicza bottlenecki.
- **SSE** wysyla aktualizacje cen push-em, bez ciaglego odpytywania (mniej narzutu i szybsza reakcja UI).
- **AWS EKS + RDS w jednym regionie** ogranicza opoznienia sieciowe miedzy backendem i baza.

## Proces wdrazania krok po kroku

1. **Docker build** frontendu i backendu.
2. **Push obrazow** do ECR.
3. **Apply manifestow** na EKS (`kubectl apply`).
4. **Podpiecie sekretow** (DB, JWT, API key).
5. **Podmiana image tagow** na aktualny commit.
6. **Rollout i health checks**.
7. **Routing przez ingress** do frontendu i backendu.

Docelowo w calym procesie mialo pomagac CI/CD w GitHub Actions:

- CI sprawdza build backendu i frontendu,
- CD automatyzuje publikacje obrazow i deployment na klaster.

## Dlaczego aplikacja musi byc High Availability

W aplikacjach gieldowych dane szybko sie zmieniaja i liczy sie ciaglosc dostepu.  
Jesli system przestaje dzialac w kluczowym momencie, uzytkownik traci aktualny obraz sytuacji.

Dlatego projekt jest nastawiony na HA:

- replikacja backendu i frontendu,
- readiness/liveness probes,
- rolling updates i rollback,
- oddzielenie warstw i mozliwosc niezaleznego skalowania,
- ograniczanie skutkow awarii zewnetrznego API przez fallback.

## Jak projekt spelnia teorie CAP

Zgodnie z blueprintem priorytet to:

- **Consistency - REQUIRED**
- **Availability - REQUIRED**
- **Partition tolerance - Optional**

Jak to wyglada praktycznie:

- **C (spojnosc):** dane kont i watchlisty sa trzymane relacyjnie w MySQL, z ograniczeniami i kontrola przez JPA.
- **A (dostepnosc):** wiele replik, probe zdrowia i mechanizmy Kubernetes podtrzymuja dzialanie uslugi.
- **P (podzial sieci):** nie jest osia projektu (to nie jest architektura wieloregionowa AP), ale system ma podstawowe zabezpieczenia operacyjne i fallbacki.

W skrocie: w tym projekcie najwazniejsze sa C + A, zgodnie z zasada 2/3 CAP moze byc spelnione.

## Ogolnie

Stock Watcher to praktyczny projekt full-stack, ktory laczy:

- prosty i czytelny frontend,
- solidny backend na Spring Boot/Jakarta,
- JPA i baze MySQL,
- integracje z Alpha Vantage,
- nowoczesne wdrozenie cloudowe na AWS przez Terraform i Kubernetes.

Finalnie aplikacja realizuje cel biznesowy: szybki, stabilny i wygodny monitoring wybranych spolek.
