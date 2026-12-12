# StudyMate – Student Academic Task Manager

StudyMate is a native Android application designed to assist university students in managing their academic workflows, including courses, assignments, study notes, study schedules, and academic resources.

---

## 📌 Student & Project Information

* **Developer Name:** Muhammad Ilyas
* **Student ID (NIM):** 20240140147
* **Course:** Mobile Application Development (Pengembangan Aplikasi Mobile)
* **Institution:** Universitas Muhammadiyah Yogyakarta (UMY)
* **Lecturer:** Haris, S.T., M.Eng.
* **GitHub Repository:** [0147-StudyMate](https://github.com/ilyaspasha1/0147-StudyMate)

---

## 🚦 Current Project Status

> [!IMPORTANT]
> **Project Phase:** Initial Android Project Setup
> 
> The application is currently at the initial project setup stage. The base Android Studio project configured with Kotlin and Jetpack Compose has been established. No application business logic, databases, or UI modules have been implemented yet.

---

## 🛠️ Technology Stack

* **Language:** Kotlin
* **UI Framework:** Jetpack Compose (Material 3)
* **Minimum SDK:** API 26 (Android 8.0 Oreo)
* **Target / Compile SDK:** API 37
* **Architecture Pattern:** MVVM (Model-View-ViewModel)
* **Build System:** Gradle Kotlin DSL (`build.gradle.kts`)
* **Local Database:** Android `SQLiteOpenHelper` (Android Room is explicitly avoided as per project guidelines)
* **Backend Stack (Planned):** Node.js, Express.js, MySQL
* **Networking & API (Planned):** Retrofit 2, OkHttp, JSON REST APIs, JWT Authentication

---

## 🏛️ Planned Architecture & Modules

### System Architecture
The application adheres to MVVM architecture with clean separation of concerns:
* **UI Layer:** Jetpack Compose screens and Navigation Compose.
* **State Layer:** ViewModels leveraging `StateFlow` and `LiveData`.
* **Data Layer:** Repositories coordinating local SQLite storage and remote REST APIs.

### Planned Core CRUDS Modules
1. **Course Management:** Manage academic courses, lecturer info, and semesters.
2. **Assignment Management:** Track assignment titles, deadlines, statuses, and linked courses.
3. **Study Notes Management:** Create, edit, and organize lecture notes.
4. **Study Schedule Management:** Plan study sessions, duration, and schedules.
5. **Academic Documents & Resources:** Store resource metadata and link local file references.

### User Roles & Authentication
* **Student Role:** Access to personal academic task management modules.
* **Admin Role:** Manage student accounts, view/edit courses and assignments across users, and monitor system activity logs.
* **Authentication:** JWT Access Token & Refresh Token mechanism, with tokens stored securely using `EncryptedSharedPreferences`.

---

## 💾 Database & Backend Overview

* **Local Storage:** SQLite (`android.database.sqlite.SQLiteOpenHelper`) for offline-first capabilities and pending synchronization flags.
* **Remote Database:** MySQL hosted alongside a Node.js + Express REST API server.
* **Entities (7 total):** `User`, `Course`, `Assignment`, `Note`, `StudySchedule`, `Resource`, `ActivityLog`.

---

## 🗺️ Development Roadmap

- [x] **Phase 0: Project Setup & Initial Git Commit**
- [ ] **Phase 1: Dependencies & Base Configuration** (Retrofit, Navigation, Crypto)
- [ ] **Phase 2: Local SQLite Database Layer** (Tables, Contracts, DAOs)
- [ ] **Phase 3: Security & Network Integration** (JWT Storage, OkHttp Interceptors)
- [ ] **Phase 4: Authentication & Navigation** (Login/Register, Session Guard)
- [ ] **Phase 5: Core CRUDS Modules** (Courses, Assignments, Notes, Schedules, Resources)
- [ ] **Phase 6: Admin Dashboard & Offline Synchronization**
- [ ] **Phase 7: Testing, UI Polish & Final Verification**

---

## 🚀 Setup & Build Instructions

### Prerequisites
* **Android Studio:** Jellyfish / Ladybug or newer recommended
* **JDK:** Version 11 or higher
* **Android SDK:** API 26+ (Emulator target: Pixel 4, API 30+)

### Building the Project
1. Clone the repository:
   ```bash
   git clone https://github.com/ilyaspasha1/0147-StudyMate.git
   ```
2. Open the root folder in Android Studio.
3. Sync Gradle project files (`File > Sync Project with Gradle Files`).
4. Run the application on an emulator or physical device running Android 8.0 (API 26) or higher.
