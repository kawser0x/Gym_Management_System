
# Gym Management System (Java Swing)

A robust, GUI-based Gym Management System built with **Java Swing**. This project focuses on high-quality software architecture by implementing various **GoF (Gang of Four) Design Patterns** to ensure scalability, maintainability, and clean code.

## 🚀 Features

  - **Member Registration:** Add new members with specific details (Name, Age, ID).
  - **Membership Management:** Supports different plans (Monthly, VIP) using Factory logic.
  - **Add-on Services:** Dynamically add Personal Trainers or Lockers to a membership using Decorators.
  - **Undo Functionality:** Revert the last registration action using the Command pattern.
  - **Real-time Notifications:** Simulated SMS and Email alerts when a new member joins.
  - **Strategic Data Display:** View member lists grouped by their membership plans.

-----

## 🛠️ Design Patterns Used

This project serves as a practical implementation of several software design patterns:

| Pattern | Usage in Project |
| :--- | :--- |
| **Singleton** | `GymDatabase` ensures only one instance of the member list exists across the application. |
| **Builder** | `Member` class uses an inner Builder to handle complex object creation step-by-step. |
| **Factory Method** | `MembershipFactory` instantiates different plan types (Monthly, VIP) based on user input. |
| **Command** | `RegisterMemberCommand` encapsulates the registration request, allowing for **Undo** operations. |
| **Observer** | `MemberObserver` triggers SMS and Email notifications automatically when the database updates. |
| **Decorator** | `MembershipDecorator` allows adding extra features (Trainer, Locker) to a plan without altering the base class. |
| **Strategy** | `MemberDisplayStrategy` allows switching between different ways of listing/sorting members. |
| **Iterator** | Used to traverse the member list within the GUI display logic efficiently. |

-----

## 📂 Project Structure

```text
src/
├── model/
│   ├── Member.java               // Builder Pattern
│   ├── Membership.java           // Base Interface
│   ├── MonthlyPlan.java          // Concrete Implementation
│   └── VIPPlan.java              // Concrete Implementation
├── database/
│   └── GymDatabase.java          // Singleton & Observer Subject
├── patterns/
│   ├── MembershipFactory.java    // Factory Pattern
│   ├── MembershipDecorator.java  // Decorator Pattern
│   ├── Command.java              // Command Pattern Interface
│   ├── MemberObserver.java       // Observer Interface
│   └── MemberDisplayStrategy.java// Strategy Interface
└── gui/
    └── GymManagementGUI.java     // Main UI Entry Point (Swing)
```

-----

## 💻 Prerequisites

  - **Java Development Kit (JDK) 8** or higher.
  - An IDE (IntelliJ IDEA, Eclipse, or NetBeans) or a terminal.

## 🏃 How to Run

In IntelliJ IDEA, open the repository folder and run `GymManagementGUI.main()`.
You can also launch from the repository root in PowerShell with a JDK installed.

```powershell
New-Item -ItemType Directory -Force out | Out-Null
$sources = (Get-ChildItem -LiteralPath Final-Project/src -Filter '*.java').FullName
javac -encoding UTF-8 -d out $sources
java -cp "out;Final-Project/resources" GymManagementGUI
```

-----

## 📝 Usage Guide

1. Select **Register member** and enter a unique member ID, full name, and age.
2. Open **Members** to search the directory by name or ID. Select a row to assign a plan to that member.
3. Open **Memberships** to compare plans. Choose optional add-ons to see the total before activating a membership.
4. Open **Reports** to view membership counts and members grouped by plan.
5. Select **Undo registration** to remove the most recently registered member.

## 📄 License

This project is open-source and available under the [MIT License](https://www.google.com/search?q=LICENSE).

-----

*Developed with ❤️ by Kawser and Pallab*
