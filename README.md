# LocationTracker

## Description du projet

LocationTracker est une application Android developpee en Java permettant de detecter la position geographique d'un smartphone via le GPS et de transmettre les coordonnees vers un serveur distant. Le serveur, developpe en PHP avec une base de donnees MySQL, recoit les donnees et les enregistre en base. L'application illustre la communication entre une application mobile et un backend web dans un mini systeme de geolocalisation connecte.

---

## Architecture generale

Le projet est compose de deux parties distinctes qui communiquent via le protocole HTTP.

La partie serveur contient une base de donnees MySQL stockant les positions, des classes PHP organisees en couches separees, et un script PHP constituant le point d'entree des requetes envoyees par le smartphone.

La partie mobile contient les permissions Android necessaires, la logique de recuperation des coordonnees GPS via le LocationManager, et l'envoi des donnees au serveur via la bibliotheque Volley.

---

## Structure du projet serveur

```
localisation/
├── classe/
│   └── Position.php
├── connexion/
│   └── Connexion.php
├── dao/
│   └── IDao.php
├── service/
│   └── PositionService.php
└── createPosition.php
```

---

## Base de donnees

La base de donnees se nomme `localisation` et contient une table `position` avec les champs suivants :

- `id` : identifiant auto-incremente
- `latitude` : coordonnee nord-sud de type DOUBLE
- `longitude` : coordonnee est-ouest de type DOUBLE
- `date_position` : date et heure d'envoi de type DATETIME
- `imei` : identifiant unique de l'appareil emetteur de type VARCHAR

---

## Fonctionnement du serveur PHP

**Classe Position**

La classe `Position` represente l'objet metier manipule cote serveur. Chaque instance correspond a une ligne de la table `position`. Les attributs sont prives et accessibles via des getters et setters afin de respecter les principes de l'encapsulation orientee objet.

**Classe Connexion**

La classe `Connexion` centralise la connexion a la base de donnees via PDO. Elle etablit la connexion au demarrage et la met a disposition des autres classes via la methode `getConnexion()`. Le mode d'erreur PDO est configure en mode exception pour faciliter le debogage.

**Interface IDao**

L'interface `IDao` definit le contrat CRUD que toute classe de service doit respecter. Elle declare les methodes `create`, `update`, `delete`, `getById` et `getAll`, rendant l'architecture extensible et coherente.

**Classe PositionService**

La classe `PositionService` implemente `IDao` et fournit la methode `create()` qui insere une position en base via une requete SQL preparee. Les noms de table et de colonnes sont entoures de backticks pour eviter les conflits avec les mots reserves MySQL, notamment le mot `position` qui est reserve par le moteur de base de donnees. L'utilisation de parametres nommes protege contre les injections SQL.

**Script createPosition.php**

Ce script constitue le point d'entree HTTP. Il recoit les parametres envoyes par l'application Android via une requete POST, valide la presence des champs requis, instancie un objet `Position`, appelle le service pour l'insertion, et retourne une reponse JSON confirmant le succes ou signalant une erreur avec un message explicite.

---

## Fonctionnement de l'application Android

**Permissions**

Trois permissions sont declarees dans le manifeste :

- `ACCESS_FINE_LOCATION` pour acceder au GPS
- `ACCESS_COARSE_LOCATION` pour une localisation moins precise
- `INTERNET` pour communiquer avec le serveur

Les permissions de localisation sont demandees dynamiquement au demarrage via `ActivityCompat.requestPermissions()` et le resultat est traite dans `onRequestPermissionsResult()`.

**Identifiant de l'appareil**

Plutot que d'utiliser l'IMEI du telephone, inaccessible depuis Android 10 pour les applications tierces, l'application genere un identifiant unique via `UUID.randomUUID()` au premier lancement et le persiste dans les `SharedPreferences`. Cet identifiant reste stable entre les sessions et remplit le meme role que l'IMEI dans la base de donnees.

**Interface utilisateur**

L'interface est organisee en plusieurs cartes `MaterialCardView`. La premiere carte affiche les coordonnees GPS en temps reel : latitude, longitude, altitude et precision. La deuxieme carte affiche l'identifiant de l'appareil, l'horodatage de la derniere position et le statut de la transmission code par couleur. Un bouton d'envoi manuel permet de forcer la transmission de la position actuelle sans attendre une nouvelle mise a jour GPS. Un bouton de reinitialisation efface toutes les donnees affichees. Un journal d'activite horodate en bas de l'ecran trace tous les evenements GPS et reseau dans l'ordre chronologique inverse.

**Securite reseau**

Un fichier de configuration de securite reseau `network_security_config.xml` est declare dans le manifeste pour autoriser explicitement le trafic HTTP non chiffre vers l'adresse `10.0.2.2`, qui correspond au localhost de la machine hote depuis l'emulateur Android.

**Recuperation du GPS**

Le `LocationManager` est configure pour ecouter les mises a jour du fournisseur GPS avec un intervalle minimum de 60 secondes et un deplacement minimum de 150 metres. La methode `onLocationChanged()` est declenchee a chaque nouvelle position disponible, met a jour tous les champs de l'interface, active le bouton d'envoi et declenche automatiquement la transmission vers le serveur.

**Envoi des donnees**

La methode `sendLocationToServer()` construit une requete HTTP POST via Volley contenant quatre parametres : latitude, longitude, date_position et imei. La reponse JSON du serveur est affichee dans le journal d'activite et via un Toast. En cas d'echec reseau, un message d'erreur est affiche et consigne dans le journal.

**Journal d'activite**

Un `StringBuilder` accumule les evenements horodates et les affiche dans un TextView a police monospace. Les entrees sont inserees en tete de liste pour que les evenements les plus recents apparaissent en premier, facilitant le suivi en temps reel de l'activite de l'application.

---

## Differences par rapport au sujet original

- Identifiant de l'appareil genere via UUID persistant dans les SharedPreferences au lieu de l'IMEI, inaccessible depuis Android 10
- Interface entierement redessinee avec des cartes MaterialCardView et un theme vert fonce
- Ajout d'un bouton d'envoi manuel permettant de transmettre la position a la demande
- Ajout d'un bouton de reinitialisation effacant les donnees affichees
- Ajout d'un journal d'activite horodate tracant tous les evenements GPS et reseau
- Gestion explicite du rappel de permissions via `onRequestPermissionsResult()`
- Reponse serveur au format JSON avec statut et message detaille
- Validation des champs requis cote serveur avant insertion
- Configuration de securite reseau explicite via `network_security_config.xml`
- Noms de table et de colonnes entoures de backticks dans les requetes SQL pour eviter les conflits avec les mots reserves MySQL

---

## Installation et configuration

**Serveur :**
1. Placer le dossier `localisation` dans le repertoire `htdocs` de XAMPP
2. Demarrer Apache et MySQL via le panneau de controle XAMPP
3. Ouvrir phpMyAdmin et executer le script SQL fourni
4. Verifier que la table `position` a bien ete creee

**Application Android :**
1. Remplacer `YOUR_SERVER_IP` dans `MainActivity.java` par `10.0.2.2` pour l'emulateur ou par l'adresse IP locale du poste pour un appareil physique
2. Compiler et lancer l'application sur l'emulateur Android Studio
3. Accepter les permissions de localisation demandees au demarrage
4. Simuler une position GPS via les Extended Controls de l'emulateur
5. Verifier l'insertion dans phpMyAdmin apres transmission

---

## Technologies utilisees

- Langage Android : Java
- Environnement : Android Studio
- SDK minimum : API 24 (Android 7.0)
- Bibliotheque reseau : Volley 1.2.1
- Serveur : PHP avec PDO
- Base de donnees : MySQL via phpMyAdmin
- Composants principaux : LocationManager, LocationListener, UUID, SharedPreferences, StringRequest, MaterialCardView, network-security-config
