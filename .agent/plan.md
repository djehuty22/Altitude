# Project Plan

Build an app called 'Altitude – Climb Your Life' where I can track my 2027 goals as projects, add, check off, and delete steps, and watch a hiker climb a realistic 3D mountain as I progress. When a project is complete, pitch a camp on the trail with an editable date and a souvenir photo. Add a day/night cycle based on the real time of day, a headlamp at night, pinch-to-zoom (with a slider on non-touch devices), and centered, rotating, verified quotes over the mountain view. Make it in Kotlin for Android with a web version, follow Google's Material Design 3 guidelines, use an aurora-inspired dark theme, and write the interface in French. Make it large-screen friendly with a 2-pane layout (following adaptive guidelines), with the mountain on the left and the project cards on the right. Follow Material 3 Adaptive guidelines to support both phones and tablets/foldables.

## Project Brief

# Project Brief: Altitude – Climb Your Life

## Features
1. **Gestion des Projets et Objectifs** : Création, suivi, ajout, validation (check-off) et suppression d'étapes pour les objectifs 2027.
2. **Visualisation Interactive 3D** : Affichage d'une montagne 3D animée où un randonneur progresse selon l'avancement, dotée d'un cycle jour/nuit en temps réel, lampe frontale, zoom interactif et citations motivantes.
3. **Étape de Campement et Souvenirs** : Établissement d'un campement sur le sentier lors de l'achèvement d'un projet, avec sélection de date éditable et ajout d'une photo souvenir.
4. **Mise en Page Adaptative (2 Volets)** : Disposition multi-fenêtres sur grands écrans (tablettes et pliables) avec la montagne à gauche et les cartes de projets à droite, optimisée via les composants adaptatifs Material 3.

## High-Level Technical Stack
- **Langage** : Kotlin
- **Interface Utilisateur** : Jetpack Compose avec Material Design 3 (thème sombre inspiré des aurores boréales, localisé en français)
- **Navigation & État** : **Jetpack Navigation 3** (navigation orientée état / state-driven)
- **Mise en page adaptative** : **Compose Material Adaptive** library pour la prise en charge des smartphones, tablettes et pliables (layouts 2 volets)
- **Architecture & Concurrence** : Architecture MVVM, Kotlin Coroutines & Flow
- **Persistance locale** : Room Database / DataStore pour la conservation des projets, étapes, campements et souvenirs


## Implementation Steps

