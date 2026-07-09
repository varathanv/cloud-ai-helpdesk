# Cloud Deployment Configuration Guide

This document details the configuration requirements and step-by-step procedures for deploying the **Cloud AI Smart Helpdesk Ticketing Platform** directly into production cloud environments.

---

## 1. Managed Database Requirements
The application requires a managed MySQL database instance. Do not attempt to run a local or unmanaged MySQL server. 

### Recommended Cloud Database Services:
- **AWS**: Amazon RDS MySQL
- **GCP**: Google Cloud SQL for MySQL
- **Azure**: Azure Database for MySQL Flexible Server
- **Railway**: Railway MySQL Database Service
- **Render**: Render Managed MySQL / PostgreSQL (External Host)

### Seeding default values:
The application's `DatabaseInitializer` automatically seeds default database values (default users and knowledge base articles) on startup when it detects empty tables. 
If manual database schema migrations are desired, execute the provided `database.sql` script directly on your managed MySQL database using an external SQL Client (e.g., DBeaver, MySQL Workbench) prior to booting the container.

---

## 2. Environment Variables Specification
The application reads all configurations strictly from environment variables at runtime. You must supply these variables in your target cloud console:

| Environment Variable | Description | Recommended Production Value / Format |
| :--- | :--- | :--- |
| `DB_URL` | Cloud MySQL JDBC Endpoint | `jdbc:mysql://<your-db-host>:<port>/<dbname>?useSSL=true&requireSSL=true&serverTimezone=UTC` |
| `DB_USERNAME` | Master Database Username | High-privilege database user created on provision |
| `DB_PASSWORD` | Secure Database Password | Cryptographically secure password |
| `JWT_SECRET` | 256-bit Token Encryption Key | Secure 64-character hexadecimal key (e.g., generated via `openssl rand -hex 32`) |
| `JWT_EXPIRATION` | Token validity duration (ms) | `86400000` (24 Hours) |
| `PORT` | Dynamic port binding (Optional) | Mapped automatically by orchestrators, defaults internally to `8080` |

---

## 3. Platform Deployment Guides

### A. Deploying to Railway (Recommended for Quick Deploy)
Railway automatically detects the `Dockerfile` in the root repository.
1. Log in to the Railway Console and click **New Project**.
2. Select **Provision MySQL** to spin up a managed database.
3. Once the database is ready, copy the connection variables.
4. Click **New** > **GitHub Repo** and connect this repository.
5. In the Service settings, navigate to the **Variables** tab and inject:
   - `DB_URL` = `jdbc:mysql://${{MYSQLHOST}}:${{MYSQLPORT}}/${{MYSQLDATABASE}}?useSSL=true&requireSSL=true`
   - `DB_USERNAME` = `${{MYSQLUSER}}`
   - `DB_PASSWORD` = `${{MYSQLPASSWORD}}`
   - `JWT_SECRET` = `<Generate a secure 64-char hex key>`
   - `JWT_EXPIRATION` = `86400000`
6. Railway maps the `PORT` variable automatically and exposes the web app over a secure HTTPS domain (e.g. `https://your-app.up.railway.app`).

---

### B. Deploying to Render
1. Provision a **Render MySQL** service (or use an external managed database connection).
2. Go to **Dashboard** > **New** > **Web Service**.
3. Link your GitHub repository.
4. Set the runtime environment to **Docker**.
5. Choose the **Instance Type** (e.g. Starter).
6. Under **Advanced**, add the environment variables:
   - `DB_URL` = `jdbc:mysql://<host>:<port>/<database-name>?useSSL=true`
   - `DB_USERNAME` = `<db-username>`
   - `DB_PASSWORD` = `<db-password>`
   - `JWT_SECRET` = `<secure-secret>`
   - `JWT_EXPIRATION` = `86400000`
7. Render will automatically build the `Dockerfile`, bind the container to the dynamic `$PORT`, and deploy it behind their HTTPS edge proxy.

---

### C. Deploying to AWS (ECS Fargate & RDS)
1. **Database**: Spin up an Amazon RDS MySQL Instance. Save the DB Endpoint, Username, and Password. Ensure your VPC Security Group allows inbound traffic on port `3306` from the ECS tasks.
2. **Registry**: Authenticate and push the Docker image to AWS Elastic Container Registry (ECR):
   ```bash
   aws ecr get-login-password --region <region> | docker login --username AWS --password-stdin <acc-id>.dkr.ecr.<region>.amazonaws.com
   docker tag helpdesk-app:latest <acc-id>.dkr.ecr.<region>.amazonaws.com/helpdesk-app:latest
   docker push <acc-id>.dkr.ecr.<region>.amazonaws.com/helpdesk-app:latest
   ```
3. **Task Definition**: Create a new ECS Task Definition using the Fargate launch type. In the container definition, point to your ECR image and add the required environment variables:
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION`.
4. **Service**: Launch an ECS Service inside your VPC. Deploy it behind an Application Load Balancer (ALB). Configure the ALB listener on port `443` with an ACM SSL Certificate, forwarding secure traffic to the target group mapped to container port `8080`.

---

### D. Deploying to Google Cloud (Cloud Run & Cloud SQL)
1. **Database**: Provision a Google Cloud SQL MySQL instance. Configure public/private IP or Cloud SQL Auth Proxy access.
2. **Registry**: Submit the build to Artifact Registry:
   ```bash
   gcloud builds submit --tag gcr.io/<gcp-project-id>/helpdesk-app
   ```
3. **Deploy Container**: Execute the deploy command to Cloud Run:
   ```bash
   gcloud run deploy helpdesk-app \
       --image gcr.io/<gcp-project-id>/helpdesk-app \
       --platform managed \
       --allow-unauthenticated \
       --set-env-vars="DB_URL=jdbc:mysql://<cloud-sql-ip>:3306/helpdesk_cloud?useSSL=true,DB_USERNAME=<user>,DB_PASSWORD=<password>,JWT_SECRET=<secret>,JWT_EXPIRATION=86400000"
   ```
4. Cloud Run provisions an auto-scaling container, handles SSL termination, and routes HTTPS traffic to port `8080`.

---

### E. Deploying to Azure (App Service & Azure Database for MySQL)
1. **Database**: Provision an Azure Database for MySQL Flexible Server. Configure connection firewalls to allow Azure services access.
2. **App Service**: Create an Azure App Service (Web App for Containers) on Linux.
3. Configure the App Service Deployment Center to fetch your Docker image from Azure Container Registry (ACR) or Docker Hub.
4. In **Settings** > **Configuration** add the environment variables:
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION`.
5. Azure App Service automatically handles the HTTPS certificates and routes the container traffic safely.

---

## 4. HTTPS and Cookie Security Architecture
For secure cloud transmission, the frontend and backend communicate strictly over **HTTPS**:
1. **SSL Termination**: Edge load balancers handle incoming HTTPS handshakes on port `443` and forward HTTP traffic to the application on container port `8080`.
2. **Forwarded Headers**: The application application property `server.forward-headers-strategy=native` ensures the Spring Boot container correctly intercepts header fields (`X-Forwarded-Proto`, `X-Forwarded-For`) to handle redirects securely under the parent HTTPS protocol.
3. **HttpOnly Secure Cookies**: The application sets the authentication token (`JWT-TOKEN`) with the `Secure` flag enabled. This prevents browsers from transmitting the cookie over unencrypted channels, mitigating man-in-the-middle attacks.
