# Cloud Deployment and Maintenance Guide (Step-by-Step)

This guide is now fully aligned with the current stack:

- Backend: Spring Boot
- Frontend: React/Vite
- Registry: Amazon ECR
- Cluster: Amazon EKS
- Database: Amazon RDS MySQL (production default)
- CI/CD: GitHub Actions
- Ingress: NGINX + TLS

---

## 1) Deployment Modes

There are two supported Kubernetes modes:

1. **Production mode (recommended)**: EKS + RDS (managed DB)
2. **Learning mode (optional)**: EKS + in-cluster MySQL StatefulSet

Production mode is the default in CI/CD and in this document.

---

## 2) Repository Mapping

- Infra (AWS): `infra/terraform`
- K8s manifests (production): `k8s/kustomization.yaml`
- K8s manifests (learning with MySQL pod): `k8s/kustomization.learning.yaml`
- CI: `.github/workflows/ci.yml`
- CD: `.github/workflows/cd.yml`

---

## 3) Prerequisites (install first)

On your local machine:

- `terraform >= 1.6`
- `kubectl`
- `aws` CLI (authenticated with account that can create EKS/RDS/ECR/VPC)
- `docker`
- `git`

Cloud prerequisites:

- AWS account
- Public domain name (Route53 recommended)
- GitHub repository with Actions enabled

---

## 4) Provision AWS Infrastructure (Terraform)

### Step 4.1: Configure variables

```bash
cd infra/terraform
cp terraform.tfvars.example terraform.tfvars
```

Edit `terraform.tfvars`:

- `project_name`
- `aws_region`
- `database_password`

### Step 4.2: Apply Terraform

```bash
terraform init
terraform plan
terraform apply
```

Save outputs:

- `eks_cluster_name`
- `backend_ecr_repository_url`
- `frontend_ecr_repository_url`
- `rds_endpoint`

These values are required in later steps.

---

## 5) Connect to EKS Cluster

```bash
aws eks update-kubeconfig --name <eks_cluster_name> --region <aws_region>
kubectl get nodes
```

If nodes are visible, cluster access works.

---

## 6) Install Ingress and TLS Controllers

### Step 6.1: Install NGINX ingress

```bash
kubectl apply -f https://raw.githubusercontent.com/kubernetes/ingress-nginx/main/deploy/static/provider/cloud/deploy.yaml
kubectl get pods -n ingress-nginx
```

Wait until all ingress pods are `Running`.

### Step 6.2: Install cert-manager

```bash
kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.15.3/cert-manager.yaml
kubectl get pods -n cert-manager
```

Create your `ClusterIssuer` for Let's Encrypt (recommended for automatic cert renewals).

---

## 7) Prepare Runtime Configuration (RDS-first)

### Step 7.1: Build JDBC URL

Use RDS endpoint from Terraform output:

```text
jdbc:mysql://<rds-endpoint>:3306/stock_watcher?useSSL=true&serverTimezone=UTC
```

### Step 7.2: Create Kubernetes backend secret manually (for first manual deploy)

```bash
kubectl create namespace stock-watcher --dry-run=client -o yaml | kubectl apply -f -

kubectl create secret generic backend-secret \
  --namespace stock-watcher \
  --from-literal=DATABASE_URL='jdbc:mysql://<rds-endpoint>:3306/stock_watcher?useSSL=true&serverTimezone=UTC' \
  --from-literal=DB_USERNAME='stock_user' \
  --from-literal=DB_PASSWORD='<db-password>' \
  --from-literal=JWT_SECRET_KEY='<strong-secret>' \
  --from-literal=ALPHA_VANTAGE_API_KEY='' \
  --dry-run=client -o yaml | kubectl apply -f -
```

Apply non-secret config:

```bash
kubectl apply -f k8s/backend-configmap.yaml
```

---

## 8) Build and Push Docker Images to ECR

Login:

```bash
aws ecr get-login-password --region <aws_region> | docker login --username AWS --password-stdin <aws_account_id>.dkr.ecr.<aws_region>.amazonaws.com
```

Backend:

```bash
docker build -t <backend_ecr_repository_url>:v1 ./backend
docker push <backend_ecr_repository_url>:v1
```

Frontend:

```bash
docker build -t <frontend_ecr_repository_url>:v1 ./frontend
docker push <frontend_ecr_repository_url>:v1
```

---

## 9) Deploy to Kubernetes (Production mode)

Apply base manifests:

```bash
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/backend-configmap.yaml
kubectl apply -f k8s/backend-service.yaml
kubectl apply -f k8s/backend-deployment.yaml
kubectl apply -f k8s/frontend-service.yaml
kubectl apply -f k8s/frontend-deployment.yaml
kubectl apply -f k8s/ingress.yaml
```

Set exact runtime images:

```bash
kubectl set image deployment/backend backend=<backend_ecr_repository_url>:v1 -n stock-watcher
kubectl set image deployment/frontend frontend=<frontend_ecr_repository_url>:v1 -n stock-watcher
```

Verify rollout:

```bash
kubectl rollout status deployment/backend -n stock-watcher --timeout=180s
kubectl rollout status deployment/frontend -n stock-watcher --timeout=180s
kubectl get pods -n stock-watcher
```

---

## 10) Public DNS + HTTPS

1. Get ingress controller load balancer:
   ```bash
   kubectl get svc -n ingress-nginx
   ```
2. Point DNS record (e.g. `stock.example.com`) to that LB.
3. Update host in `k8s/ingress.yaml` (`stock.example.com`).
4. Re-apply:
   ```bash
   kubectl apply -f k8s/ingress.yaml
   ```
5. Validate:
   - `https://stock.example.com` serves frontend
   - `https://stock.example.com/api/...` serves backend
   - TLS certificate is valid

---

## 11) GitHub Actions CI/CD (Production mode)

### CI (`ci.yml`)

- Builds backend with Maven
- Builds frontend with npm
- Runs on push and pull request

### CD (`cd.yml`)

- Builds and pushes backend/frontend images to ECR
- Applies production K8s manifests (without in-cluster MySQL)
- Injects backend secrets dynamically
- Updates deployment images to current commit SHA
- Waits for rollout completion

### Required GitHub Secrets

- `AWS_GITHUB_ROLE_ARN`
- `AWS_REGION`
- `EKS_CLUSTER_NAME`
- `ECR_BACKEND_REPOSITORY`
- `ECR_FRONTEND_REPOSITORY`
- `DATABASE_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET_KEY`
- `ALPHA_VANTAGE_API_KEY`

---

## 12) Learning Mode (Optional In-Cluster MySQL)

Use this mode only for experiments, not production.

1. Create `mysql-secret` from `k8s/mysql-secret.example.yaml`
2. Apply MySQL manifests:
   ```bash
   kubectl apply -f k8s/mysql-service.yaml
   kubectl apply -f k8s/mysql-statefulset.yaml
   ```
3. Point backend `DATABASE_URL` to:
   `jdbc:mysql://mysql.stock-watcher.svc.cluster.local:3306/stock_watcher?...`

Or use:

```bash
kubectl apply -k k8s --dry-run=client
kubectl apply -f k8s/mysql-service.yaml
kubectl apply -f k8s/mysql-statefulset.yaml
```

---

## 13) Maintenance Runbook (Practical)

Daily checks:

- `kubectl get pods -n stock-watcher`
- `kubectl get ingress -n stock-watcher`
- `kubectl logs deployment/backend -n stock-watcher --tail=200`
- health endpoint `/healthz`

Rollback:

```bash
kubectl rollout undo deployment/backend -n stock-watcher
kubectl rollout undo deployment/frontend -n stock-watcher
```

Operational cadence:

- Rotate secrets every 60-90 days
- Apply dependency updates monthly
- Test DB restore quarterly
- Keep at least 2 backend and 2 frontend replicas

---

## 14) Go-Live Checklist

- [ ] Terraform state has remote backend + locking
- [ ] RDS backups enabled and restore tested
- [ ] HTTPS is active and certificate auto-renew works
- [ ] CI and CD both pass on `main`
- [ ] Rollback tested in cluster
- [ ] Basic alerts configured (5xx, restart spikes, latency)
