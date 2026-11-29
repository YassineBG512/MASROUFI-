[readme_md.md](https://github.com/user-attachments/files/35560095/readme_md.md)
# 💸 Masroufi-Etudiant

> **Votre coffre-fort étudiant intelligent.** Gérez votre budget mensuel, verrouillez votre épargne, scannez vos reçus par OCR et maîtrisez vos dépenses quotidiennes — sur **Android (APK)** et **Web**, même hors-ligne.

Développé par l'équipe **VibeLegends** dans le cadre de la **RISEN Vibecoding Competition** (*No Code Just Vibes*).

---

## 📱 Télécharger & Tester l'Application

### 1. Application Android (APK)
1. Rendez-vous dans l'onglet **[Releases](../../releases)** à droite de ce dépôt.
2. Téléchargez le fichier **`Masroufi.apk`** dans la section **Assets** de la dernière release (`v1.0.0`).
3. Ouvrez le fichier sur votre smartphone Android (*si demandé par Android, autorisez l'installation depuis cette source / cliquez sur **"Installer quand même"** *).

### 2. Version Web SaaS (Lancement Local)
```bash
git clone https://github.com/YassineBG512/MASROUFI-.git
cd MASROUFI-
npm install
cp .env.example .env   # Ajoutez vos clés Firebase si souhaité (optionnel en Mode Invité)
npm run dev
```

---

## 🎯 Problématique & Impact (ODD 1 & ODD 10)

De nombreux étudiants (notamment ceux qui s'installent loin de leur ville d'origine ou dépendent d'une bourse comme *Minhati*) rencontrent des difficultés à équilibrer loyer, charges fixes, transport et dépenses quotidiennes jusqu'à la fin du mois.

**Masroufi-Etudiant** répond à ce défi avec une approche **100 % Zero-Data & Offline-First** :
- **Aucune API bancaire requise :** Opérationnelle dès la première seconde sans partage de données bancaires.
- **Double accès sans friction :** Démarrez immédiatement en **Mode Invité Local (`localStorage`)** ou synchronisez vos données entre votre mobile Android et votre PC via **Google Sign-In & Firebase**.

---

## ✨ Fonctionnalités Principales

- **🏦 Configuration Budget & Coffre d'Épargne Verrouillé :** Définissez votre budget mensuel (en **DH**), sanctuarisez un montant d'épargne intouchable (*ex: Ticket retour, urgence*) dès le 1er jour du mois, et fixez votre **plafond quotidien**.
- **📸 OCR Scanner de Tickets & Reçus :** Photographiez ou importez un reçu pour extraire automatiquement le libellé et le montant en DH, classer la dépense (*Essentiel vs Extra*) et mettre à jour votre solde en un clic.
- **🚨 Alertes Plafond Quotidien en Temps Réel :** Jauge dynamique qui vous alerte visuellement dès que vos achats du jour approchent ou dépassent votre limite quotidienne.
- **🧾 Gestion des Charges Fixes & Rappels :** Suivez vos dépenses récurrentes (*Loyer, Eau, Électricité, Wi-Fi*) avec statut de paiement (*Payé / Non payé*) et indicateurs d'échéance.
- **📊 Analytics Multi-Périodes :** Visualisez vos habitudes de consommation sur 4 horizons (**Semaine, Mois, Semestre, Année**), la répartition par catégorie et le ratio *Essentiel vs Extra*.
- **☁️ Cloud Sync & Persistance Hors-Ligne :** Authentification **Google OAuth 2.0**, base de données **Cloud Firestore** isolée par identifiant unique (`UID`), et cache local **IndexedDB** pour continuer à enregistrer vos achats même sans connexion internet.
- **⚡ Mode Démo 1-Clic :** Chargez un scénario étudiant réaliste en un clic pour explorer toutes les fonctionnalités et graphiques instantanément.

---

## 🛠️ Stack Technique

- **Frontend Mobile & Web :** React, TypeScript, Vite, Tailwind CSS, Lucide Icons, Capacitor / Android APK
- **Intelligence & OCR :** Extraction intelligente de texte et montants sur tickets de caisse
- **Backend & Cloud :** Firebase Authentication (Google Sign-In), Cloud Firestore (Offline Persistence)
- **Architecture :** Zero-Data / Offline-First avec cloisonnement strict des données par utilisateur (`UID`)

---

## 👥 Équipe

- **Équipe :** VibeLegends
- **Compétition :** RISEN Vibecoding Competition
