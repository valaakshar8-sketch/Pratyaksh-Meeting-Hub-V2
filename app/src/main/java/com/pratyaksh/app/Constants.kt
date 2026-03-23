package com.pratyaksh.app

object Constants {
    /**
     * ╔══════════════════════════════════════════════════════════╗
     * ║          PRATYAKSH — SERVER URL CONFIGURATION           ║
     * ╚══════════════════════════════════════════════════════════╝
     *
     * ─── FOR INTERNET MEETINGS (different Wi-Fi / mobile data) ───
     *
     *   STEP 1: Deploy the backend to Render (free, no credit card):
     *     → Go to https://render.com and sign up
     *     → Push the /backend folder to a GitHub repo
     *     → Create a New Web Service → connect the repo → Deploy
     *     → You'll get a URL like: https://pratyaksh-backend-xxxx.onrender.com
     *
     *   STEP 2: Paste that URL below:
     *     const val API_SERVER_URL = "https://alter-checks-after-camp.trycloudflare.com"
     *
     * ─── FOR LOCAL TESTING (same Wi-Fi only) ─────────────────────
     *
     *   Android Emulator:  "http://10.0.2.2:3000"
     *   Real device (LAN): "http://10.143.253.72:3000"  ← your PC's IP
     *
     * ─── NOTE: After deploying, WebRTC media (video/audio) uses ──
     *   TURN relay servers configured in CallActivity.kt and works
     *   on ANY internet connection automatically — no extra setup.
     */

    // 🌐 SIGNALING SERVER (Node.js/EC2) — for meetings and real-time signaling:
    const val API_SERVER_URL = "https://pratyaksh-backend-1pratyaksh-backend.onrender.com"

    // 🖥️ ADMIN DASHBOARD (PHP/WAMP) — for announcements, logo updates, and user tracking:
    // This is where your /admin folder (api.php) is hosted
    const val ADMIN_SERVER_URL = "https://pratyaksh-backend-1pratyaksh-backend.onrender.com"
}
