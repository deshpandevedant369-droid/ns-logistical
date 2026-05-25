NS LOGISTICAL SOLUTION - CLOUD DEPLOYMENT

Cloud backend:
1. Create a PostgreSQL database named fleet_logistics.
2. Build the backend:
   .tools\gradle-7.6.4\bin\gradle.bat bootJar
3. Run the backend with environment variables from cloud.env.example.
4. Put it behind HTTPS using a domain like:
   https://api.nslogisticalsolution.com/

Docker option:
1. Edit docker-compose-cloud.yml and change every placeholder password/key.
2. Run:
   docker compose -f docker-compose-cloud.yml up -d --build
3. Point your HTTPS reverse proxy/domain to backend port 8080.

Cloud customer/admin apps:
1. Build cloud installers with your real API URL:
   build-cloud-apps.cmd https://api.nslogisticalsolution.com/
2. Customer installer output:
   dist-cloud\NS Logistical Solution Cloud Setup 1.0.0.exe
3. Admin installer output:
   dist-admin-cloud\NS Admin Portal Cloud Setup 1.0.0.exe

How cloud access works:
- Customer can create company and login without a subscription key.
- Your admin portal creates the subscription/license key.
- Customer enters that key in the Subscription tab.
- Backend blocks business APIs until an active subscription exists.
- All company data is stored in central PostgreSQL with company_id separation.

Do before selling cloud:
- Use a real HTTPS certificate.
- Change NS_ADMIN_PASSWORD and NS_ADMIN_KEY.
- Enable daily PostgreSQL backups.
- Keep the admin portal URL private.
- Use code signing for Windows installers.
