# Attendance: clock in / clock out with location, photo and authenticator

    backend/  Spring Boot 4.1, Java 21 (REST API)
    web/      React + Vite (employee + admin)
    mobile/   React Native with Expo (employee)

## How it works
1. An admin adds sites (latitude, longitude, radius) and employees.
2. First sign-in: the employee adds the account to Microsoft/Google Authenticator and sets a new password.
3. Later sign-ins need email, password and the 6-digit code.
4. Each clock in/out sends GPS position and a live photo. The server checks accuracy (100 m or better)
   and that the position is inside one of the employee's sites, then stamps its own time.

## Run it locally
Backend (needs Java 21 and Maven):

    cd backend
    mvn test
    mvn spring-boot:run -Dspring-boot.run.profiles=dev

Web:

    cd web
    npm install
    npm run dev        # http://localhost:5173

Dev admin: `admin@example.com` / `ChangeMe!12345` (dev profile only). Add a site with
"Use my current location", then add an employee and sign in as that employee to clock in.
(The first admin account has no site, so it cannot clock in.)
Desktop browsers often report poor accuracy; test clocking on a phone.

Mobile (phone and computer on the same Wi-Fi, Expo Go app or a development build):

    cd mobile
    npm install
    EXPO_PUBLIC_API_URL=http://YOUR-COMPUTER-IP:8080 npx expo start

## Production
- Serve everything over HTTPS (browsers block camera and location otherwise). Put `web/dist`
  and `/api` behind the same domain, for example with Nginx.
- Run without the dev profile and set: APP_JWT_SECRET, APP_ENCRYPTION_KEY, DB_URL, DB_USER,
  DB_PASSWORD (PostgreSQL), APP_PHOTO_DIR, ADMIN_EMAIL, ADMIN_PASSWORD.
- Sign in as the admin straight away so nobody else can set up that authenticator.

## Before real employees use it
- Add Flyway migrations, database and photo backups, and rate limiting at the proxy.
- Add an audit trail and a way for managers to correct a forgotten clock out
  (a clock in older than 16 hours is currently left open and a new one is allowed).
- GPS can be faked. Android mock locations are rejected in the mobile app, but the web app cannot
  detect spoofing and a modified client can lie. For stronger proof add device attestation or an
  office Wi-Fi / QR check.
- Photos are stored for review only; there is no face matching. They are deleted after 90 days.
- Get written consent for photo and location collection and have HR/legal check the rules
  for each country and state where you use it.
