# Urbanet — plateforme immobilière

Urbanet est une application de consultation et de gestion d’annonces immobilières au Maroc. Elle propose des espaces pour les particuliers, les agences et les administrateurs.

## Technologies

- **Frontend** : React, Vite, React Router, Axios, Leaflet et Three.js.
- **Backend** : Java 21, Spring Boot, Spring Security, JPA/Hibernate et Maven.
- **Base de données** : MySQL 8.
- **Déploiement local** : Docker Compose, avec Nginx pour servir le frontend.

## Fonctionnalités

- Consultation et recherche de biens et de résidences, filtres, pagination et galeries de photos.
- Création et modification d’annonces par les clients et les agences, avec images et photos panoramiques 360° facultatives.
- Espaces propriétaires pour gérer les annonces, leur archivage, les disponibilités, les demandes de visite et les avis.
- Favoris, réservations, avis, signalements et messagerie pour les clients ; messagerie et gestion des visites pour les agences.
- Inscription par e-mail avec vérification OTP, connexion Google configurable, gestion et récupération du mot de passe.
- Administration des utilisateurs, annonces, validations, signalements et messages de support.
- Pages d’aide, de contact et de conditions d’utilisation. **Les conditions actuelles sont un texte de départ à compléter et à faire valider avant une mise en service réelle.**

L’interface est actuellement en français. Aucun moteur de traduction local n’est configuré.

## Structure

```text
real-estate-webapp/
├── backend/             # API Spring Boot : controllers, services, repositories et entités
├── frontend/            # Interface React et configuration Nginx
├── uploads/             # Fichiers téléversés, montés dans le conteneur backend
├── docker-compose.yml   # Services MySQL, backend et frontend
├── .env.example         # Exemple de configuration locale
└── README.md
```

## Guide d’installation et de test

Ce guide permet de lancer une copie locale après avoir cloné le dépôt. Les commandes Docker ci-dessous fonctionnent dans PowerShell, macOS et Linux, sauf lorsque le système est précisé. Le premier démarrage télécharge les images et les dépendances : une connexion Internet est nécessaire.

### 1. Récupérer le projet

Clonez le dépôt avec son URL, puis placez-vous à sa racine :

```bash
git clone <URL_DU_DEPOT>
cd real-estate-webapp
```

Si vous possédez déjà une copie, mettez-la à jour avec `git pull` et restez à la racine du projet pour exécuter les commandes Compose.

### 2. Vérifier les prérequis

- Docker Desktop avec Docker Compose.
- Ports disponibles : `8081` pour le frontend, `8080` pour l’API et `3307` pour MySQL avec la configuration proposée.
- Un navigateur récent et, pour créer des comptes, une adresse e-mail accessible et un serveur SMTP permettant l’envoi des codes de vérification.

Le jeu de données de démonstration ci-dessous permet aussi de se connecter à trois comptes de test sans configurer SMTP. Les parcours d’inscription, de récupération de mot de passe et autres fonctions utilisant des e-mails nécessitent toujours SMTP.

Vérifiez que Docker est démarré avec `docker compose version`. Java, Maven et Node.js ne sont pas nécessaires sur la machine pour le lancement avec Docker : les images les fournissent.

### 3. Configurer l’environnement

À la racine du projet, créez votre configuration à partir de l’exemple :

```powershell
Copy-Item .env.example .env
```

Sous macOS ou Linux :

```bash
cp .env.example .env
```

Ouvrez `.env` et renseignez les variables suivantes :

- `MYSQL_ROOT_PASSWORD` : choisissez un mot de passe MySQL local ; remplacez la valeur d’exemple. Avec `SPRING_DATASOURCE_USERNAME=root`, donnez la même valeur à `SPRING_DATASOURCE_PASSWORD`.
- `MYSQL_DATABASE`, `MYSQL_PORT` et `BACKEND_PORT` : les valeurs de `.env.example` conviennent pour un premier essai si les ports sont libres.
- `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD` et `SMTP_FROM` : utilisez les paramètres d’un serveur SMTP et une adresse d’expédition autorisée. `SMTP_AUTH` et `SMTP_STARTTLS` doivent correspondre à la configuration de ce serveur. Certains fournisseurs demandent un mot de passe d’application.
- `GOOGLE_CLIENT_ID` : facultatif pour les comptes créés par e-mail ; il est nécessaire uniquement pour tester Google.

**SMTP est nécessaire pour terminer l’inscription, même sans Google**, car le code OTP est envoyé par e-mail. Sans SMTP, vous pouvez utiliser les comptes du jeu de démonstration, mais les parcours nécessitant un OTP ne peuvent pas être terminés. Ne publiez pas `.env` ni ses secrets.

### 4. Démarrer l’application

Construisez et lancez les trois services :

```powershell
docker compose up -d --build
```

- Application : <http://localhost:8081>
- API : <http://localhost:8080/api>
- MySQL : `localhost:3307` avec `MYSQL_PORT=3307`.

Les ports MySQL et backend peuvent être modifiés dans `.env`. L’adresse de l’API est actuellement définie dans `frontend/src/services/api.js` avec le port `8080` ; adaptez-la si vous changez le port backend.

Pour vérifier le démarrage :

```powershell
docker compose ps
docker compose logs --tail 100 backend
```

Après une modification du frontend ou du backend, reconstruisez le service concerné :

```powershell
docker compose up -d --build --no-deps frontend
docker compose up -d --build --no-deps backend
```

Pour arrêter les services :

```powershell
docker compose down
```

Les données MySQL sont conservées dans le volume `mysql_data` et les fichiers téléversés dans `uploads/`. La suppression du volume entraîne la perte des données qu’il contient.

### 5. Charger les données de démonstration

Le jeu de données est facultatif et réservé au développement local. Après `docker compose up -d --build`, attendez que le backend ait démarré et créé le schéma MySQL ; vérifiez avec `docker compose logs --tail 100 backend`. Depuis la racine du dépôt, ouvrez MySQL :

```bash
docker compose exec mysql-db mysql -u root -p --default-character-set=utf8mb4 real_estate_db
```

Saisissez `MYSQL_ROOT_PASSWORD` lorsque MySQL le demande. Si vous avez changé `MYSQL_DATABASE` dans `.env`, remplacez `real_estate_db` par le nom choisi. Copiez ensuite le script suivant dans l’invite MySQL :

```sql
START TRANSACTION;

-- Mot de passe commun : UrbanetDemo!2026 (hachage BCrypt).
SET @demo_hash = '$2a$10$anfwgDomJSHokxGL0F5B7.FLIDn1JoVZtvAW6h3GqVVOeDPuwDI1i';

INSERT INTO users (first_name, last_name, email, password, phone, role, is_identity_verified, is_active, local_password_set, password_revision, created_at)
SELECT 'Admin', 'Demo', 'admin.demo@urbanet.invalid', @demo_hash, '+212600000001', 'ADMIN', TRUE, TRUE, TRUE, 0, NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'admin.demo@urbanet.invalid');

INSERT INTO users (first_name, last_name, email, password, phone, role, is_identity_verified, is_active, local_password_set, password_revision, created_at)
SELECT 'Client', 'Demo', 'client.demo@urbanet.invalid', @demo_hash, '+212600000002', 'CLIENT', TRUE, TRUE, TRUE, 0, NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'client.demo@urbanet.invalid');

INSERT INTO users (first_name, last_name, email, password, phone, role, is_identity_verified, is_active, local_password_set, password_revision, created_at)
SELECT 'Agence', 'Demo', 'agence.demo@urbanet.invalid', @demo_hash, '+212600000003', 'PROFESSIONAL', TRUE, TRUE, TRUE, 0, NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'agence.demo@urbanet.invalid');

INSERT INTO agency_profiles (user_id, company_name, rc_number, ice_number, is_verified)
SELECT u.id, 'Urbanet Agence Démo', 'RC DEMO', 'ICE DEMO', TRUE FROM users u
WHERE u.email = 'agence.demo@urbanet.invalid' AND u.role = 'PROFESSIONAL' AND BINARY u.password = BINARY @demo_hash
  AND NOT EXISTS (SELECT 1 FROM agency_profiles a WHERE a.user_id = u.id);

INSERT INTO residences (owner_id, name, description, address, city, is_available, is_deleted, is_archived, verification_status, views, created_at, updated_at)
SELECT u.id, 'Résidence Démo', 'Résidence fictive pour tester Urbanet.', 'Avenue de démonstration', 'Casablanca', TRUE, FALSE, FALSE, 'VERIFIED', 0, NOW(), NOW()
FROM users u WHERE u.email = 'agence.demo@urbanet.invalid' AND u.role = 'PROFESSIONAL' AND BINARY u.password = BINARY @demo_hash
  AND NOT EXISTS (SELECT 1 FROM residences r WHERE r.owner_id = u.id AND r.name = 'Résidence Démo');

INSERT INTO properties (owner_id, title, description, type, purpose, price, surface_area, address, city, verification_status, is_deleted, is_archived, is_available, views, created_at, updated_at)
SELECT u.id, 'Appartement Démo', 'Annonce fictive proposée par l’agence de démonstration.', 'APARTMENT', 'SALE', 1200000, 85, 'Avenue de démonstration', 'Casablanca', 'VERIFIED', FALSE, FALSE, TRUE, 0, NOW(), NOW()
FROM users u WHERE u.email = 'agence.demo@urbanet.invalid' AND u.role = 'PROFESSIONAL' AND BINARY u.password = BINARY @demo_hash
  AND NOT EXISTS (SELECT 1 FROM properties p WHERE p.owner_id = u.id AND p.title = 'Appartement Démo');

INSERT INTO properties (owner_id, title, description, type, purpose, price, surface_area, address, city, verification_status, is_deleted, is_archived, is_available, views, created_at, updated_at)
SELECT u.id, 'Maison Démo', 'Annonce fictive proposée par le client de démonstration.', 'HOUSE', 'RENT', 7500, 110, 'Rue de démonstration', 'Rabat', 'VERIFIED', FALSE, FALSE, TRUE, 0, NOW(), NOW()
FROM users u WHERE u.email = 'client.demo@urbanet.invalid' AND u.role = 'CLIENT' AND BINARY u.password = BINARY @demo_hash
  AND NOT EXISTS (SELECT 1 FROM properties p WHERE p.owner_id = u.id AND p.title = 'Maison Démo');

COMMIT;
EXIT;
```

Le script ajoute trois comptes, deux biens et une résidence fictifs. Il ne vide pas la base et peut être relancé : il conserve les comptes et annonces existants au lieu de les écraser. Si une adresse de démonstration existe déjà, le compte correspondant n’est pas modifié et son mot de passe n’est pas réinitialisé ; utilisez une base locale dédiée pour éviter ces collisions.

Connectez-vous avec le mot de passe commun **`UrbanetDemo!2026`** :

- Administrateur : `admin.demo@urbanet.invalid`
- Client : `client.demo@urbanet.invalid`
- Agence : `agence.demo@urbanet.invalid`

Le client et l’agence de démonstration sont prévalidés pour tester la publication. Ces adresses sont fictives et ne reçoivent pas d’e-mails ; les comptes de démonstration ne permettent donc pas de tester la réception des OTP ou des notifications. N’utilisez jamais ce jeu de données ni ces identifiants connus sur une base partagée ou en production.

Si le script signale une table absente, attendez la fin du démarrage du backend, vérifiez ses journaux, puis relancez-le. L’import exige une base compatible avec le schéma créé par cette version de l’application.

### 6. Créer ses propres comptes de test

Le jeu de démonstration n’est pas chargé automatiquement. Pour tester les parcours d’inscription et d’envoi d’e-mails, configurez SMTP et utilisez des adresses e-mail distinctes auxquelles vous pouvez accéder.

**Compte client**

1. Ouvrez <http://localhost:8081>, cliquez sur **S’inscrire** et choisissez le compte particulier/client.
2. Renseignez le formulaire. Le mot de passe doit comporter au moins huit caractères, une majuscule, une minuscule et un caractère spécial. La photo et la description du profil sont facultatives.
3. Soumettez le formulaire, puis saisissez le code OTP reçu par e-mail pour terminer l’inscription. Connectez-vous si l’application vous le demande.
4. Dans le profil, transmettez les documents CIN nécessaires à la vérification. L’administrateur peut ensuite les approuver dans **Utilisateurs** ; cette validation est nécessaire pour publier des annonces.

**Compte agence**

1. Inscrivez-vous avec une autre adresse et sélectionnez le compte professionnel/agence.
2. Renseignez notamment le nom de l’agence, le registre du commerce et l’ICE, puis ajoutez les documents légaux demandés.
3. Validez l’adresse avec le code OTP reçu. L’administrateur peut vérifier et approuver le compte dans **Utilisateurs** ; une agence doit être validée pour publier.

**Compte administrateur local**

L’inscription publique ne permet pas de créer un administrateur. Pour une base de développement que vous contrôlez, créez d’abord un compte local par e-mail et terminez sa vérification OTP comme indiqué ci-dessus. Ensuite, ouvrez une session MySQL depuis la racine du projet :

```bash
docker compose exec mysql-db mysql -u root -p real_estate_db
```

Saisissez le mot de passe `MYSQL_ROOT_PASSWORD` lorsque MySQL le demande. Si vous avez changé `MYSQL_DATABASE` dans `.env`, remplacez `real_estate_db` dans la commande par le nom choisi. Dans l’invite MySQL, remplacez l’adresse ci-dessous par celle du compte créé pour l’administration :

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin-test@example.com';
SELECT email, role FROM users WHERE email = 'admin-test@example.com';
EXIT;
```

La requête doit modifier une ligne et le `SELECT` doit afficher `ADMIN`. Déconnectez-vous puis reconnectez-vous avec cette adresse et son mot de passe ; accédez à l’espace administrateur depuis l’application ou via <http://localhost:8081/admin>. Cette promotion est destinée uniquement à votre environnement local, pas à une base partagée ou de production.

### 7. Vérifier un parcours complet

1. Avec l’administrateur, approuvez les documents du client et le statut de l’agence dans **Utilisateurs**.
2. Connectez-vous avec le client ou l’agence, créez un bien ou une résidence et ajoutez les documents demandés.
3. Si l’annonce est en attente, approuvez-la dans **Administration → Validation Annonces**, puis vérifiez son affichage public.
4. Pour tester les visites et la messagerie, utilisez deux comptes distincts : créez un créneau avec le propriétaire, puis réservez-le ou envoyez un message depuis l’autre compte.

Pour les comptes Google, consultez la section [E-mails et authentification Google](#e-mails-et-authentification-google). Le service SMTP reste nécessaire pour les codes OTP.

## Développement

Pour exécuter le frontend en mode développement, démarrez d’abord MySQL et le backend, puis dans un autre terminal :

```powershell
cd frontend
npm install
npm run dev
```

Vite affiche l’adresse locale à utiliser, généralement <http://localhost:5173>. La compilation du frontend peut être vérifiée avec `npm run build`.

Le backend utilise Java 21 et Maven. Depuis `backend/`, `mvn test` lance les tests Maven et `mvn -DskipTests compile` vérifie la compilation. Sa connexion MySQL par défaut vise le nom Docker `mysql-db` ; pour un lancement hors Docker, fournissez une URL de base de données accessible depuis l’hôte via `SPRING_DATASOURCE_URL`.

Les tests frontend utilisent le testeur intégré à Node.js et se lancent depuis `frontend/` avec `npm test`. Ils vérifient notamment les statuts des annonces et l’ancienneté affichée sur les profils.

## Intégration continue

Le workflow GitHub Actions [CI](.github/workflows/ci.yml) se déclenche à chaque push et pull request. Il exécute en parallèle les tests frontend et leur compilation, ainsi que les tests unitaires et d’intégration du backend avec Java 21. Les tests d’intégration utilisent une base H2 temporaire et des services simulés ; aucune configuration SMTP ou Google réelle n’est nécessaire.

Hibernate est configuré avec `spring.jpa.hibernate.ddl-auto=update` pour le développement : le schéma est mis à jour au démarrage. Pour un environnement de production, prévoyez des migrations contrôlées et une stratégie de sauvegarde.

## E-mails et authentification Google

Les fonctionnalités OTP, les notifications de sécurité et les e-mails de notification nécessitent un serveur SMTP fonctionnel. Configurez `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD` et `SMTP_FROM` dans `.env` ; les options `SMTP_AUTH` et `SMTP_STARTTLS` sont aussi disponibles. Utilisez une adresse d’expédition autorisée par votre fournisseur.

Pour activer Google :

1. Dans Google Cloud, configurez l’écran de consentement et créez un identifiant OAuth de type **Application Web**.
2. Ajoutez les origines JavaScript exactes utilisées par le navigateur, par exemple `http://localhost:8081` ou l’origine Vite. Consultez la [documentation Google Identity Services](https://developers.google.com/identity/gsi/web/guides/get-google-api-clientid).
3. Placez l’identifiant dans `GOOGLE_CLIENT_ID` et renseignez la configuration SMTP dans `.env`.
4. Redémarrez les services concernés : `docker compose up -d --build backend frontend`.

L’inscription et la connexion Google utilisent une vérification par code envoyée par e-mail. Une configuration SMTP absente ou incorrecte empêche les parcours qui exigent cet envoi.

## Support et administration

Les pages `/aide`, `/contact`, `/conditions` et `/a-propos` sont accessibles depuis le pied de page. Pour envoyer un message au support, un utilisateur doit être connecté avec un compte client ou agence. Les administrateurs consultent ces messages dans **Administration → Support** et peuvent ouvrir leur logiciel de messagerie pour répondre par e-mail.

L’API `POST /api/support/messages` est réservée aux clients et agences authentifiés ; `GET /api/admin/support/messages` est réservé aux administrateurs. L’adresse de l’expéditeur est déduite de son compte connecté.

## Diagnostic

- **Modifications non visibles** : reconstruisez le service concerné, puis rechargez la page.
- **Erreur réseau** : vérifiez `docker compose ps`, les journaux backend, les ports et l’adresse de l’API dans `frontend/src/services/api.js`.
- **E-mail ou OTP non reçu** : vérifiez la configuration SMTP, les journaux backend et les courriers indésirables.
- **Google indisponible** : vérifiez l’identifiant OAuth, les origines autorisées et l’accès du backend à la configuration.
- **Base de données inaccessible** : vérifiez les variables MySQL, l’état du conteneur et les journaux. Au premier démarrage, MySQL peut prendre un moment à être prêt.

La configuration fournie cible le développement local. Avant un déploiement public, il faut notamment remplacer la clé JWT de développement, revoir les paramètres de sécurité et CORS, configurer HTTPS et protéger les secrets.
