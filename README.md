# MyKuppai

A multilingual Swachh Bharat waste-collection and civic reporting Android application with citizen and admin portals, GPS-verified dumping maps, Eco-Points, real-time chat, and WebRTC voice/video calls.

## Download

- **Download APK:** [Download MyKuppai APK (Google Drive)](https://drive.google.com/file/d/1R32F7cq4L61jFdNwvSmhW0uoKfVXug-9/view?usp=drivesdk)

## Features

- **Citizen & Admin Portals:** Separate workflows for citizens reporting waste/dumping issues and admins managing collections and responses.
- **GPS-Verified Dumping Maps:** Location-based reporting and mapping of waste dumping spots and dustbins.
- **Eco-Points & Community:** Gamified participation tracking and civic reporting features.
- **Real-Time Chat & WebRTC Calls:** In-app messaging along with voice and video calling.
- **Firebase Integration:** Firestore backend with security rules and unit tests (`firestore.rules`, `firestore.test.js`).

## Repository Structure

```text
MyKuppai/
├── app/                     # Android application source
├── gradle/                  # Gradle wrapper files
├── public/                  # Public web assets
├── .env.example             # Environment variable template
├── .gitignore               # Git ignore rules
├── build.gradle.kts         # Root Gradle build script
├── firebase-blueprint.json  # Firebase schema blueprint
├── firebase.json            # Firebase configuration
├── firestore.rules          # Firestore security rules
├── firestore.test.js        # Firestore rules test suite
├── gradle.properties        # Gradle properties
├── gradlew                  # Gradle wrapper script
├── metadata.json            # App metadata
└── settings.gradle.kts      # Gradle settings
