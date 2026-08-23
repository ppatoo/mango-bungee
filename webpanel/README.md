# 🥭 Mango Analytics Dashboard

Welcome to the **Mango Analytics Dashboard**, a premium, high-performance security and analytics suite for Eaglercraft and Java Minecraft networks.

## 🚀 Quick Start (Pterodactyl / VPS)

1. **Upload Files**: Upload all files from this ZIP to your server directory (excluding `node_modules`).
2. **Configure**: 
   - Locate the `.env` file in the root directory.
   - Enter your MySQL database credentials and your Mango Plugin API token.
   - Set a secure `DASHBOARD_PASSWORD` and `SESSION_SECRET`.
3. **Install Dependencies**: Run the following command in your terminal/console:
   ```bash
   npm install
   ```
4. **Start**: Set your startup command to `node index.js`.
   - *Note: On the very first run, Mango will automatically build the dashboard for you. This may take 1-2 minutes depending on your server's memory.*

## 📊 Features
- **Real-time Analytics**: Track player counts, unique joins, and retention.
- **Client Insights**: See exactly what client brands and versions your players are using.
- **Security Monitoring**: High-visibility logs for blocked words, VPN detections, and malicious origins.
- **Global Reach**: Interactive world map showing where your players are connecting from.

## 🛠️ Configuration
All settings are managed via the `.env` file. If you need to reset your configuration, you can refer to `.env.example` for the default structure.

---
*Created with ❤️ by Izaz*
