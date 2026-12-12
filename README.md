# VibeFlow 🎵

### Music Setlist & Vibe-Flow Transition Builder

VibeFlow is a Java-based desktop application designed to help users create, organize and optimize music setlists. It focuses on building a smooth musical experience by considering factors such as BPM, energy levels and musical key.

Whether you're preparing a performance, organizing a playlist or planning a music event, VibeFlow aims to make setlist creation more intuitive and structured.

---

## ✨ Features

### 🎶 Song Library
- Add, edit and delete songs.
- Store song details such as title, artist, BPM, musical key, energy level and duration.
- Search songs by title or artist.
- Sort songs using different attributes.

### 📋 Setlist Management
- Create and manage named setlists.
- Add and remove songs from setlists.
- Arrange songs in a preferred order.
- Track total runtime and compare it against a target duration.

### 🎧 Musical Flow Analysis *(Planned)*
- Evaluate transitions between consecutive songs.
- Consider BPM continuity, energy levels and key compatibility.
- Generate transition scores with explanations.

### ⚡ Setlist Optimization *(Planned)*
- Suggest song arrangements for smoother transitions.
- Help create a balanced energy progression throughout a setlist.

### 📊 Reports *(Planned)*
- Display setlist summaries.
- Show runtime information and transition analysis.

---

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Core application development |
| Java Swing | Desktop graphical user interface |
| Maven | Project management and build automation |
| JDBC | Database connectivity (planned) |
| SQLite | Data persistence (planned) |

---

## 🏗️ Project Structure

```text
VibeFlow/
│
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── vibeflow/
│                   ├── model/
│                   ├── repository/
│                   ├── service/
│                   ├── ui/
│                   └── Main.java
│
├── pom.xml
├── .gitignore
└── README.md
```

*The package structure may expand as development progresses.*

---

## 🚀 Getting Started

### Prerequisites

Make sure you have the following installed:

- Java Development Kit (JDK) 17 or later
- Apache Maven
- Git

### Clone the Repository

```bash
git clone https://github.com/rutthvicseds25-sudo/VibeFlow.git
```

### Navigate to the Project

```bash
cd VibeFlow
```

### Build the Project

```bash
mvn clean compile
```

### Run the Application

```bash
java -cp target/classes com.vibeflow.Main
```

---

## 🗺️ Development Roadmap

- [ ] Initial Java Swing dashboard
- [ ] Song library and setlist management
- [ ] Musical transition scoring
- [ ] Automatic setlist optimization
- [ ] SQLite database integration
- [ ] Detailed reports and analysis

---

## 🎯 Project Objective

The objective of VibeFlow is to combine music organization with basic musical analysis to help create better-structured and more cohesive setlists.

The project is being developed using Java and Object-Oriented Programming principles, with an emphasis on usability, modularity and practical application development.

---

## 👩‍💻 Developer

**Rutthvi T**
**Sudiksha Lande**
**Charis Sthuthi Israel**

Developed as a team Java micro-project.

---

*VibeFlow — Every song has a place. Every transition has a flow.* 🎶
