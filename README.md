# 🏔️ Altitude – Ton Expédition & Suivi d'Objectifs Alpin

> *« Fais de ta vie un rêve, et d'un rêve, une réalité. »*

**Altitude** est une application Android moderne et immersive conçue pour transformer tes projets de vie, tes objectifs à long terme et tes habitudes quotidiennes en une véritable **ascension alpine**. 

Inspirée par la haute montagne et le défi des sommets (4 810 m), l'application convertit ta progression en mètres d'altitude, fait évoluer une scène 3D interactive en temps réel et célèbre chaque étape franchie comme un nouveau camp de base conquis.

---

## 📸 Aperçu de l'Application

<p align="center">
  <img src="./screenshots/app_main.png" width="31%" alt="Vue Principale & Sommet" />
  <img src="./screenshots/mountain_3d.png" width="31%" alt="Scène 3D Alpine Immersive" />
  <img src="./screenshots/dashboard_projects.png" width="31%" alt="Tableau de Bord & Objectifs" />
</p>

---

## ✨ Fonctionnalités Clés

### ⛰️ Moteur 3D OpenGL ES 3.0 Interactif
- **Scène Alpine Procédurale** : Rendu 3D personnalisé (relief montagneux, forêts de sapins, lacs glaciaires, sentiers d'ascension, tentes de camp et drapeau sommital).
- **Cycle Jour / Nuit & Météo Dynamique** : Bascule entre le mode automatique (selon l'heure réelle), jour, nuit étoilée, ou crépuscule avec aurore boréale fluorescente et étoiles scintillantes.
- **Caméra Tactile Multi-touch** : Rotation, inclinaison et zoom fluides pour observer ton sommet sous tous les angles.

### 🎯 Gestion des Objectifs & Étapes (Camps de Base)
- **Découpage en Étapes** : Divise tes grands projets en paliers pondérés (Départ, Camp I, Camp II, Sommet).
- **Drapeaux & Souvenirs de Camp** : Lorsque tu termines un objectif, plante ton drapeau au camp et enregistre une photo souvenir (caméra ou galerie).
- **Partage Social** : Génère une carte panoramique spectaculaire de ton sommet et de tes statistiques pour la partager avec tes proches.

### 🔥 Suivi des Habitudes (Feux de Camp)
- **Feux de Camp Quotidiens** : Chaque habitude est symbolisée par un feu de camp. Plus ta série (*streak*) de constance grandit, plus le feu crépite et s'illumine.
- **Historique & Séries** : Suivi visuel des 30 derniers jours et calcul automatique des records.

### 🎒 Sac d'Équipement & Succès
- Débloque progressivement **20 pièces d'équipement légendaire** (bottes de marche, piolet, boussole, altimètre, mousqueton, etc.) au fil de ton avancée et de tes victoires.

###  widget & Sauvegarde
- **Widget Glance M3** : Suis ton altitude et ta prochaine étape directement depuis ton écran d'accueil.
- **Sauvegarde & Restauration JSON** : Exportation et importation complètes de tes expéditions.

---

## 🛠️ Stack Technique & Architecture

- **UI** : Jetpack Compose & Material 3 (Design adaptatif téléphone/tablette).
- **Rendu 3D** : OpenGL ES 3.0 pur (`GLSurfaceView`, shaders GLSL personnalisés, éclairage dynamique, ombres et instances).
- **Architecture** : MVVM (Model-View-ViewModel) avec `StateFlow` et `Kotlin Coroutines`.
- **Persistance** : Room Database (flux réactifs avec Flow).
- **Widgets** : Jetpack Glance (`GlanceAppWidget`).
- **Audio** : Synthèse audio procédurale pour les sons d'ambiance zénith (vent d'altitude et feu de camp).

---

## 🚀 Installation & Lancement

1. Clone ce dépôt :
   ```bash
   git clone https://github.com/your-username/altitude.git
   ```
2. Ouvre le projet dans **Android Studio** (Koala / Iguana ou version récente avec support Compose & OpenGL ES 3.0).
3. Laisse Gradle synchroniser les dépendances.
4. Lance l'application sur ton émulateur ou appareil physique (recommandé : Android 8.0 / API 26+).

---

## 📄 Licence

Ce projet est sous licence MIT. Consulte le fichier [LICENSE](LICENSE) pour plus de détails.
