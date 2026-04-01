# 🏧 G-BANK ATM SIMULATION

A realistic, full-stack ATM simulation built with **Spring Boot** and **Vanilla Javascript**.

## 🚀 How to Run
1.  **Open the folder:** Go to `c:\Users\DELL\OneDrive\Desktop\ATM_SIMULATION`.
2.  **Start the Server:** Double-click the **`RUN_ATM.bat`** file.
    - Wait about 30-40 seconds for the first run (it will say `Started AtmSimulationApplication`).
3.  **View the ATM:** Open your browser and go to:
    - **[http://localhost:8080](http://localhost:8080)**

## 🔐 Login Details (Numeric Only)
-   **Account 1:** `1001` | **PIN:** `1234` (Rahul Sharma - Savings + Current)
-   **Account 2:** `2001` | **PIN:** `5678` (Priya Patel - Savings Only)

## ✨ Advanced Features
-   **Multi-Account Support**: Switch between Savings and Current accounts after login.
-   **PIN Change System**: Securely update your PIN through the ATM interface.
-   **Daily Withdrawal Limits**: Per-account limits enforced daily (INR).
-   **Transaction History**: View your last 5 transactions with timestamps.
-   **Security Lock**: System automatically locks the account after 3 failed PIN attempts.
-   **Receipt Generation**: Digital receipt generation (downloadable `.txt` files).
-   **Premium UI**: Realistic CRT screen effects and hardware-style button interactions.

## 🛠️ Project Structure
-   `/src/main/java`: Backend Spring Boot code (Controllers, Entities, Repositories).
-   `/src/main/resources/static`: Frontend files (`index.html`, `style.css`, `app.js`).
-   `/src/main/resources/application.properties`: H2 Database configuration.
-   `/pom.xml`: Project dependencies and build settings.

---
**Note:** This application uses an *in-memory* H2 database for testing. All transaction data will reset when the server is restarted.
