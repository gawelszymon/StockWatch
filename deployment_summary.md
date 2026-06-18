# Deployment Summary

This file summarizes what was completed for deployment of the Stock Watcher project.

## 1. Architecture and Stack Alignment

The project was aligned to the following deployment stack:

- Backend: Spring Boot (Java 21, Maven)
- Frontend: React + Vite
- Database: MySQL (production target: AWS RDS)
- Containerization: Docker
- Orchestration: Kubernetes (AWS EKS)
- Registry: Amazon ECR
- CI/CD: GitHub Actions
- Ingress: NGINX Ingress Controller
- TLS automation target: cert-manager + Let's Encrypt (for DNS-based production host)

## 2. Backend Migration Impact on Deployment

Deployment-related backend changes were completed to support Spring Boot runtime:

- Python/FastAPI backend deployment flow was replaced by Java/Maven flow.
- Backend Dockerfile was replaced with a multi-stage Java build/runtime image.
- Environment model was updated to Spring format:
  - `DATABASE_URL` (JDBC format)
  - `DB_USERNAME`
  - `DB_PASSWORD`
  - `JWT_SECRET_KEY`
  - `ALPHA_VANTAGE_API_KEY`
  - `COOKIE_SECURE`
  - `CORS_ORIGINS`

## 3. Kubernetes Manifests

Deployment manifests were cleaned and updated:

- `k8s/backend-deployment.yaml`
  - Spring backend image and probes (`/healthz`) configured
  - env sourced from ConfigMap + Secret
- `k8s/frontend-deployment.yaml`
  - frontend image configured
- `k8s/backend-service.yaml`
  - ClusterIP routing to backend on `8000`
- `k8s/frontend-service.yaml`
  - ClusterIP routing to frontend on `80`
- `k8s/ingress.yaml`
  - Path-based routing:
    - `/api` -> backend service
    - `/` -> frontend service
  - Temporarily adapted for HTTP/no-DNS testing mode

### Kustomize split

- `k8s/kustomization.yaml` -> production base (RDS-first, no in-cluster MySQL)
- `k8s/kustomization.learning.yaml` -> optional learning mode with in-cluster MySQL StatefulSet

## 4. Secrets and Runtime Config

Deployment secret model was aligned to Kubernetes + Spring:

- `backend-secret` contains DB/JWT/API-key runtime values.
- `backend-config` contains non-sensitive values (environment, CORS, cookie mode, token timings).
- `k8s/backend-secret.example.yaml` updated to JDBC RDS style example.

Note:

- Real secrets should not be committed.
- Any exposed credentials should be rotated immediately.

## 5. CI/CD Pipeline Alignment

### CI (`.github/workflows/ci.yml`)

- Backend job switched to Java/Maven build.
- Frontend build kept with npm.

### CD (`.github/workflows/cd.yml`)

- Builds and pushes backend/frontend images to ECR.
- Applies production K8s manifests.
- Creates/updates backend secret from GitHub Actions secrets.
- Updates deployment images to current commit SHA.
- Waits for rollout status.

Production CD flow was cleaned to avoid automatic in-cluster MySQL deployment in the default path.

## 6. Terraform / Infra Context

Terraform structure remains in `infra/terraform` and provisions:

- VPC + subnets
- EKS cluster
- ECR repositories
- RDS instance

Outputs include values needed during deployment:

- EKS cluster name
- backend/frontend ECR repository URLs
- RDS endpoint

## 7. Cloud Deployment Documentation

`CLOUD_DEPLOYMENT.md` was refactored to a production-oriented, step-by-step guide covering:

- prerequisites
- Terraform provisioning
- EKS access
- ingress/cert-manager install
- secrets setup
- image build/push
- Kubernetes apply and rollout
- DNS/TLS path
- GitHub Actions secrets and CI/CD behavior
- maintenance and go-live checklist

## 8. Operational Troubleshooting Encountered

During deployment/testing, these issues were identified and addressed in process:

- image pull failures (`ImagePullBackOff`) due to image availability/platform mismatch
- ingress host/TLS mismatch before DNS readiness
- temporary HTTP mode requirement before DNS + cert issuance
- API/session issues likely caused by cookie security mode (`COOKIE_SECURE`) when testing over HTTP

## 9. Current Recommended Next Steps

1. Ensure backend and frontend images in ECR are built for cluster node architecture.
2. Confirm deployments are `Running` and probes pass.
3. In HTTP test mode:
   - set `COOKIE_SECURE=false`
   - set `CORS_ORIGINS` to the ELB HTTP host
4. Move to production mode:
   - create DNS host
   - update ingress host + TLS
   - enable cert-manager issuer
   - set `COOKIE_SECURE=true`
   - set `CORS_ORIGINS` to final HTTPS domain
5. Rotate all sensitive credentials if they were ever exposed.

---

This summary reflects deployment-related work and decisions captured during the implementation and cloud rollout preparation.


## 10. Kubernetes Context Clarification (from `kubens`)

The output shown by `kubens` lists **namespaces**.
Each namespace is a logical isolation area in the cluster.

- `cert-manager`
  - Contains cert-manager components responsible for certificate lifecycle:
    - requesting certificates (e.g. Let's Encrypt)
    - renewing certificates
    - managing TLS secrets

- `default`
  - Default namespace used when no namespace is specified.
  - Usually avoided for production workloads to keep environments organized.

- `ingress-nginx`
  - Contains NGINX Ingress Controller components.
  - Responsible for receiving external HTTP/HTTPS traffic and routing it to internal services according to Ingress rules.

- `kube-node-lease`
  - Internal Kubernetes namespace for node heartbeat/lease objects.
  - Helps the control plane quickly detect node availability.

- `kube-public`
  - Publicly readable namespace for cluster-level shared metadata.
  - Typically not used for application workloads.

- `kube-system`
  - Core system namespace for Kubernetes control-plane related add-ons and cluster services (e.g. DNS).
  - Critical for cluster operation.

- `stock-watcher`
  - Application namespace for this project.
  - Contains the project-specific resources:
    - backend/frontend deployments
    - services
    - ingress
    - app-related config/secrets
