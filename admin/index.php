<?php
session_start();
if (!isset($_SESSION['admin_logged_in'])) {
    header('Location: login.php');
    exit;
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Pratyaksh Meeting - Advanced Admin Control v2.0</title>
    <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
    <style>
        @import url('https://fonts.googleapis.com/css2?family=Outfit:wght@300;500;800&display=swap');
        
        :root {
            --saffron: #ff9933;
            --white-glow: #ffffff;
            --india-green: #138808;
            --ashoka-blue: #000080;
            --bg-dark: #0a0a0f;
            --panel-bg: rgba(20, 20, 30, 0.6);
        }

        body { 
            font-family: 'Outfit', sans-serif; 
            background: radial-gradient(circle at top right, #1a0f00, var(--bg-dark), #001a05);
            color: #fff; 
            margin: 0; 
            padding: 20px; 
            min-height: 100vh;
        }

        .container { 
            max-width: 1200px; 
            margin: 0 auto; 
            background: var(--panel-bg);
            padding: 30px; 
            border-radius: 20px; 
            box-shadow: 0 20px 50px rgba(0,0,0,0.8);
            border: 1px solid rgba(255,255,255,0.05);
            backdrop-filter: blur(20px);
        }

        header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 30px;
        }

        h1 { 
            font-weight: 800; 
            font-size: 2.2rem; 
            background: linear-gradient(to right, var(--saffron), #fff, var(--india-green));
            -webkit-background-clip: text;
            background-clip: text;
            -webkit-text-fill-color: transparent;
        }

        .tabs {
            display: flex;
            gap: 15px;
            margin-bottom: 30px;
            border-bottom: 1px solid rgba(255,255,255,0.1);
            padding-bottom: 10px;
        }

        .tab-btn {
            background: transparent;
            border: none;
            color: #aaa;
            padding: 10px 20px;
            cursor: pointer;
            font-size: 1rem;
            font-weight: 500;
            transition: all 0.3s;
            border-radius: 8px;
        }

        .tab-btn.active {
            color: var(--saffron);
            background: rgba(255,153,51,0.1);
        }

        .panel-section {
            display: none;
            animation: fadeIn 0.5s;
        }

        .panel-section.active {
            display: block;
        }

        @keyframes fadeIn {
            from { opacity: 0; transform: translateY(10px); }
            to { opacity: 1; transform: translateY(0); }
        }

        .grid-layout {
            display: grid;
            grid-template-columns: 1fr 1fr;
            gap: 30px;
        }

        .panel {
            background: rgba(0, 0, 0, 0.4);
            border-radius: 16px;
            padding: 24px;
            border: 1px solid rgba(255,255,255,0.05);
        }

        table {
            width: 100%;
            border-collapse: collapse;
            margin-top: 20px;
        }

        th {
            text-align: left;
            color: var(--saffron);
            padding: 12px;
            font-size: 0.8rem;
            text-transform: uppercase;
            border-bottom: 1px solid rgba(255,255,255,0.05);
        }

        td {
            padding: 12px;
            font-size: 0.9rem;
            border-bottom: 1px solid rgba(255,255,255,0.02);
        }

        .badge {
            padding: 4px 8px;
            border-radius: 6px;
            font-size: 0.75rem;
            font-weight: 800;
        }

        .badge-free { background: rgba(255,255,255,0.1); color: #fff; }
        .badge-paid { background: rgba(19, 136, 8, 0.2); color: #4ade80; }

        input, textarea, select {
            width: 100%;
            padding: 10px;
            background: rgba(255,255,255,0.05);
            border: 1px solid rgba(255,255,255,0.1);
            border-radius: 8px;
            color: white;
            margin-bottom: 15px;
        }

        button {
            padding: 10px 20px;
            border: none;
            border-radius: 10px;
            cursor: pointer;
            font-weight: 600;
            transition: 0.2s;
        }

        .btn-primary { background: linear-gradient(to right, var(--saffron), #e68019); color: white; }
        .btn-green { background: linear-gradient(to right, var(--india-green), #0a5204); color: white; }
        .btn-logout { background: transparent; border: 1px solid #ef4444; color: #ef4444; }

        .chart-container {
            width: 100%;
            max-width: 400px;
            margin: 0 auto;
        }
        
        .switch-container {
            display: flex;
            align-items: center;
            justify-content: space-between;
            background: rgba(255,153,51,0.05);
            padding: 15px;
            border-radius: 12px;
            margin-bottom: 20px;
        }
    </style>
</head>
<body>
    <div class="container">
        <header>
            <h1>Pratyaksh Hub Control</h1>
            <a href="logout.php"><button class="btn-logout">Logout</button></a>
        </header>

        <nav class="tabs">
            <button class="tab-btn active" onclick="openTab('home')">🏠 Overview</button>
            <button class="tab-btn" onclick="openTab('users')">👥 All Users</button>
            <button class="tab-btn" onclick="openTab('updates')">📢 App Updates</button>
            <button class="tab-btn" onclick="openTab('analytics')">📊 Visual Analytics</button>
            <button class="tab-btn" onclick="openTab('settings')">⚙️ Settings</button>
        </nav>

        <!-- SECTION: Home Overview -->
        <section id="home" class="panel-section active">
            <div class="grid-layout">
                <div class="panel">
                    <h2 style="color: var(--saffron)">System Stats</h2>
                    <div style="display: flex; gap: 20px; margin-top: 20px;">
                        <div style="text-align: center; flex: 1; background: rgba(255,255,255,0.05); padding: 20px; border-radius: 12px;">
                            <h3 id="statUsers">0</h3>
                            <p style="color:#888; margin:0">Active Users</p>
                        </div>
                        <div style="text-align: center; flex: 1; background: rgba(255,255,255,0.05); padding: 20px; border-radius: 12px;">
                            <h3 id="statMeetings">0</h3>
                            <p style="color:#888; margin:0">Meetings Logged</p>
                        </div>
                    </div>
                </div>
                <div class="panel">
                    <h2 style="color: var(--india-green)">Monetization Status</h2>
                    <div class="switch-container">
                        <span>Free App Version (All users)</span>
                        <input type="checkbox" id="freeModeSwitch" onchange="updateMonetization()" style="width: auto; margin: 0;">
                    </div>
                    <p style="color: #666; font-size: 0.8rem;">When OFF, some users may require a Subscription Plan to start meetings.</p>
                </div>
            </div>
        </section>

        <!-- SECTION: Users Management -->
        <section id="users" class="panel-section">
            <div class="panel">
                <h2>User Directory</h2>
                <table>
                    <thead>
                        <tr>
                            <th>Device ID / UID</th>
                            <th>Plan</th>
                            <th>First Joined</th>
                            <th>Last Seen</th>
                            <th>Action</th>
                        </tr>
                    </thead>
                    <tbody id="usersList">
                        <!-- Filled by JS -->
                    </tbody>
                </table>
            </div>
        </section>

        <!-- SECTION: Updates Management -->
        <section id="updates" class="panel-section">
            <div class="grid-layout">
                <div class="panel">
                    <h2>Push New Update</h2>
                    <form onsubmit="pushUpdate(event)" id="updateForm">
                        <input type="text" id="upTitle" placeholder="Update Title" required>
                        <input type="url" id="upImage" placeholder="Image URL (e.g. https://.../img.jpg)" required>
                        <textarea id="upInfo" rows="4" placeholder="Update Details..." required></textarea>
                        <button type="submit" class="btn-green" style="width: 100%">Publish Intel</button>
                    </form>
                </div>
                <div class="panel">
                    <h2>Active Updates</h2>
                    <div id="updatesList" style="max-height: 400px; overflow-y: auto;">
                        <!-- Filled by JS -->
                    </div>
                </div>
            </div>
        </section>

        <!-- SECTION: Analytics -->
        <section id="analytics" class="panel-section">
            <div class="grid-layout">
                <div class="panel">
                    <h2 style="text-align: center">User Distribution (Plan)</h2>
                    <div class="chart-container">
                        <canvas id="userPlanChart"></canvas>
                    </div>
                </div>
                <div class="panel">
                    <h2 style="text-align: center">Meeting Volume</h2>
                    <div class="chart-container">
                        <canvas id="recordChart"></canvas>
                    </div>
                </div>
            </div>
        </section>

        <!-- SECTION: Settings -->
        <section id="settings" class="panel-section">
            <div class="panel">
                <h2>Global App Settings</h2>
                <div style="max-width: 500px;">
                    <label>Master App Logo URL</label>
                    <input type="text" id="appLogoInput" placeholder="https://...">
                    <button class="btn-primary" onclick="saveSettings()">Save Configuration</button>
                    <div id="saveStatus" style="color: var(--india-green); margin-top: 10px; display:none;">Settings Saved!</div>
                </div>
            </div>
        </section>
    </div>

    <script>
        function openTab(tabId) {
            document.querySelectorAll('.panel-section').forEach(s => s.classList.remove('active'));
            document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
            document.getElementById(tabId).classList.add('active');
            event.currentTarget.classList.add('active');
            
            if (tabId === 'analytics') renderCharts();
            if (tabId === 'users') fetchUsers();
            if (tabId === 'updates') fetchUpdates();
        }

        async function fetchUsers() {
            const resp = await fetch('api.php?route=users&_t=' + Date.now());
            const data = await resp.json();
            const list = document.getElementById('usersList');
            list.innerHTML = '';
            document.getElementById('statUsers').innerText = data.length;
            
            data.forEach(u => {
                list.innerHTML += `
                    <tr>
                        <td style="font-family: monospace; font-size: 0.7rem;">${u.id}</td>
                        <td><span class="badge ${u.plan === 'Free' ? 'badge-free' : 'badge-paid'}">${u.plan}</span></td>
                        <td>${new Date(u.joined).toLocaleDateString()}</td>
                        <td>${new Date(u.last_seen).toLocaleString()}</td>
                        <td>
                            <button onclick="togglePlan('${u.id}', '${u.plan}')" class="btn-primary" style="padding: 5px 10px; font-size: 0.7rem;">
                                ${u.plan === 'Free' ? 'Make Paid' : 'Revert to Free'}
                            </button>
                        </td>
                    </tr>
                `;
            });
            return data;
        }

        async function togglePlan(deviceId, currentPlan) {
            const newPlan = currentPlan === 'Free' ? 'Pro' : 'Free';
            await fetch('api.php?route=change_plan', {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({ device_id: deviceId, plan: newPlan })
            });
            fetchUsers();
        }

        async function fetchMeetings() {
            const resp = await fetch('api.php?route=meetings&_t=' + Date.now());
            const data = await resp.json();
            document.getElementById('statMeetings').innerText = data.length;
            return data;
        }

        async function fetchSettings() {
            const resp = await fetch('api.php?route=settings&_t=' + Date.now());
            const data = await resp.json();
            document.getElementById('freeModeSwitch').checked = data.freeMode;
            document.getElementById('appLogoInput').value = data.appLogo || '';
        }

        async function updateMonetization() {
            const val = document.getElementById('freeModeSwitch').checked;
            await fetch('api.php?route=settings', {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({ freeMode: val })
            });
        }

        async function saveSettings() {
            const val = document.getElementById('appLogoInput').value;
            await fetch('api.php?route=settings', {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({ appLogo: val })
            });
            document.getElementById('saveStatus').style.display = 'block';
            setTimeout(() => document.getElementById('saveStatus').style.display = 'none', 3000);
        }

        async function fetchUpdates() {
            const resp = await fetch('api.php?route=updates&_t=' + Date.now());
            const data = await resp.json();
            const list = document.getElementById('updatesList');
            list.innerHTML = '';
            data.forEach(u => {
                list.innerHTML += `
                    <div style="background: rgba(255,255,255,0.03); padding: 15px; border-radius: 10px; margin-bottom: 10px; display: flex; align-items: center; gap: 15px;">
                        <img src="${u.imageUrl}" style="width: 50px; height: 50px; border-radius: 8px; object-fit: cover;">
                        <div style="flex:1">
                            <h4 style="margin:0">${u.title}</h4>
                            <p style="margin:5px 0; font-size: 0.8rem; color: #888;">${u.info}</p>
                        </div>
                        <button onclick="deleteUpdate(${u.id})" style="background:transparent; color:#ef4444; border:none; cursor:pointer;">✖</button>
                    </div>
                `;
            });
        }

        async function pushUpdate(e) {
            e.preventDefault();
            const payload = {
                title: document.getElementById('upTitle').value,
                imageUrl: document.getElementById('upImage').value,
                info: document.getElementById('upInfo').value
            };
            await fetch('api.php?route=updates', {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify(payload)
            });
            document.getElementById('updateForm').reset();
            fetchUpdates();
        }

        async function deleteUpdate(id) {
            if(confirm('Remove this update?')) {
                await fetch('api.php?route=updates/' + id, { method: 'DELETE' });
                fetchUpdates();
            }
        }

        async function renderCharts() {
            const users = await fetchUsers();
            const meetings = await fetchMeetings();
            
            // Plan Dist (Pie)
            const freeCount = users.filter(u => u.plan === 'Free').length;
            const paidCount = users.length - freeCount;
            
            new Chart(document.getElementById('userPlanChart'), {
                type: 'doughnut',
                data: {
                    labels: ['Free Users', 'Paid Users'],
                    datasets: [{
                        data: [freeCount, paidCount],
                        backgroundColor: ['#ff9933', '#138808'],
                        borderColor: 'transparent'
                    }]
                },
                options: { plugins: { legend: { labels: { color: '#fff' } } } }
            });

            // Generic Records Distribution
            new Chart(document.getElementById('recordChart'), {
                type: 'pie',
                data: {
                    labels: ['Meetings', 'Updates', 'Users'],
                    datasets: [{
                        data: [meetings.length, 1, users.length],
                        backgroundColor: ['#38bdf8', '#fbbf24', '#f472b6'],
                        borderColor: 'transparent'
                    }]
                },
                options: { plugins: { legend: { labels: { color: '#fff' } } } }
            });
        }

        // Init
        fetchMeetings();
        fetchSettings();
    </script>
</body>
</html>
