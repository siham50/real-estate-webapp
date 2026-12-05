# Urbanet - plateforme immobilière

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

## Démarrage avec Docker

### Prérequis

- Docker Desktop avec Docker Compose.
- Ports disponibles : `8081` pour le frontend, `8080` pour l’API et `3307` pour MySQL avec la configuration proposée.

À la racine du projet, créez votre configuration à partir de l’exemple :

```powershell
Copy-Item .env.example .env
```

Renseignez les valeurs dans `.env`. Les mots de passe MySQL doivent correspondre entre `MYSQL_ROOT_PASSWORD` et `SPRING_DATASOURCE_PASSWORD` si `SPRING_DATASOURCE_USERNAME=root`. Configurez aussi SMTP pour les fonctions qui envoient des codes ou des e-mails. Ne publiez pas votre fichier `.env` ni ses secrets.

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
