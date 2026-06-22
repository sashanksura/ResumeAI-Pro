# ResumeAI Pro

<p align="center">
  <img src="Screenshots/logo_boot.png" width="150" />
</p>

<p align="center">
  <b>AI-powered Android resume builder and tailoring tool</b><br/>
  Built with Jetpack Compose · Firebase · NVIDIA NIM · Kotlin
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-brightgreen?logo=android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-blue?logo=kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-purple" />
  <img src="https://img.shields.io/badge/Backend-Firebase-orange?logo=firebase" />
  <img src="https://img.shields.io/badge/AI-NVIDIA%20NIM-76b900?logo=nvidia" />
</p>

---

## 📱 Screenshots

<p align="center">
  <img src="Screenshots/Login page.png" width="180" />
  <img src="Screenshots/Home page.png" width="180" />
  <img src="Screenshots/Resume prep window.png" width="180" />
  <img src="Screenshots/Resume Tailor.png" width="180" />
</p>

<p align="center">
  <img src="Screenshots/Ai enhancement.png" width="180" />
  <img src="Screenshots/URL extraction.png" width="180" />
  <img src="Screenshots/Export.png" width="180" />
  <img src="Screenshots/Settings.png" width="180" />
</p>

---

## ✨ Features

- **Fresh Resume Builder** — structured intake flow (personal info, experience, education, skills, projects) fed to an AI model that generates a complete, polished resume in seconds.
- **Tailor Existing Resume** — upload a PDF/DOCX or paste resume text, provide a job description, and the AI rewrites your resume to match the role.
- **Job Description URL Extraction** — paste a job posting URL and the app automatically extracts the job description using a layered JSON-LD → HTML fallback strategy (no third-party scraping APIs).
- **ATS Scoring** — get a numeric ATS compatibility score and keyword match analysis comparing your resume against the target job description.
- **Cloud Sync** — resumes saved and synced across sessions via Firebase Firestore; fully accessible after logout/login.
- **Export** — export finished resumes as PDF or Word (.docx).
- **Firebase Authentication** — Google Sign-In and Email/Password with email verification and password reset.
- **Futuristic UI** — dark-themed Jetpack Compose UI with glassmorphism cards, neon accents, and smooth animations.

---

## 🛠 Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM + Clean Architecture |
| Dependency Injection | Hilt |
| Local Database | Room |
| Cloud Database | Firebase Firestore |
| Authentication | Firebase Auth (Google + Email/Password) |
| Background Sync | WorkManager + Hilt Worker |
| Networking | OkHttp + Retrofit |
| HTML Parsing | Jsoup |
| AI Model | NVIDIA NIM (Llama 3.1 8B Instruct) |
| Export | Custom PDF & DOCX generation |
| Async | Kotlin Coroutines & Flow |

---

## 🚀 Installation & Setup

> **Note:** This app requires your own Firebase project and NVIDIA NIM API key to run. Follow the steps below.

### 1. Clone the repository
```bash
git clone https://github.com/yourusername/ResumeAIPro.git
cd ResumeAIPro
```

### 2. Set up Firebase
1. Go to [console.firebase.google.com](https://console.firebase.google.com/) and create a new project.
2. Add an Android app with package name `com.resumeai.pro`.
3. Download `google-services.json` and place it in the `app/` directory.
4. Enable **Authentication** → Sign-in methods: Email/Password and Google.
5. Create a **Firestore Database** in production mode.
6. Deploy the included security rules:
```bash
firebase deploy --only firestore:rules
```

### 3. Configure your API key
Create or open `local.properties` in the project root and add:
```properties
NIM_API_KEY=your_nvidia_nim_api_key_here
```
Get a free NVIDIA NIM API key at [build.nvidia.com](https://build.nvidia.com).

### 4. Build and run
Open the project in Android Studio (Ladybug or newer), sync Gradle, and run on a device or emulator (API 26+).

---

## 📦 Download APK

Want to try the app without building from source?

👉 **[Download the latest APK](../../releases/latest)**

> Install on any Android device (API 26+). You may need to enable "Install from unknown sources" in your device settings.

---

## 🏗 Architecture

```
com.resumeai.pro
├── data
│   ├── api          # AI service (NVIDIA NIM), job description extractor
│   ├── export       # PDF and DOCX export engines
│   ├── local        # Room database, DAOs, entities
│   ├── repository   # ResumeRepositoryImpl, AuthRepository
│   └── worker       # ResumeSyncWorker (WorkManager + Hilt)
├── di               # Hilt modules
├── domain
│   ├── model        # Resume, Experience, Education, Skill, Project...
│   ├── repository   # Repository interfaces
│   └── usecase      # AI use cases (tailor, ATS optimize, enhance bullets...)
└── presentation
    ├── auth         # Login / signup screen
    ├── builder      # Step-by-step resume builder
    ├── home         # Home screen (fresh vs. tailor choice + recent resumes)
    ├── onboarding   # Post-login onboarding flow
    ├── preview      # Resume preview + ATS dashboard
    ├── tailor       # Tailor existing resume flow
    └── myresumes    # Saved resumes list
```

---

## ⚠️ Known Limitations

- **Email deliverability**: Verification and password reset emails may land in spam. This is a known Firebase default-sender reputation issue; check your spam/junk folder if emails don't appear in your inbox.
- **URL extraction on major job boards**: LinkedIn and Indeed actively block automated extraction. The app handles this gracefully — showing a "paste manually" fallback — rather than attempting anti-bot bypass techniques.

---

## 📄 License

This project is licensed under the MIT License.