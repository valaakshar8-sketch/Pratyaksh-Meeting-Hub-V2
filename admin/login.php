<?php
session_start();

// Basic admin credentials (you can change these later)
$ADMIN_USER = 'admin';
$ADMIN_PASS = 'admin123';

if (isset($_POST['username']) && isset($_POST['password'])) {
    if ($_POST['username'] === $ADMIN_USER && $_POST['password'] === $ADMIN_PASS) {
        $_SESSION['admin_logged_in'] = true;
        header('Location: index.php');
        exit;
    } else {
        $error = "Invalid credentials!";
    }
}

// Redirect if already logged in
if (isset($_SESSION['admin_logged_in'])) {
    header('Location: index.php');
    exit;
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Pratyaksh Admin - Secure Entrance</title>
    <style>
        @import url('https://fonts.googleapis.com/css2?family=Outfit:wght@300;500;800&display=swap');
        
        :root {
            --saffron: #ff9933;
            --white-glow: #ffffff;
            --india-green: #138808;
            --ashoka-blue: #000080;
            --bg-dark: #07070a;
        }

        body { 
            font-family: 'Outfit', sans-serif; 
            background: radial-gradient(circle at center, #1a0f00, var(--bg-dark), #001a05);
            color: #fff; 
            margin: 0; 
            height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            overflow: hidden;
        }

        .login-card {
            background: rgba(20, 20, 30, 0.7);
            padding: 50px;
            border-radius: 30px;
            width: 350px;
            box-shadow: 0 30px 60px rgba(0,0,0,0.9), inset 0 0 20px rgba(255,153,51,0.1);
            backdrop-filter: blur(25px);
            border: 1px solid rgba(255,255,255,0.05);
            text-align: center;
            position: relative;
        }

        .login-card::before {
            content: '';
            position: absolute;
            inset: -2px;
            background: linear-gradient(45deg, var(--saffron), var(--white-glow), var(--india-green));
            border-radius: 32px;
            z-index: -1;
            opacity: 0.2;
            filter: blur(15px);
        }

        h1 {
            font-size: 2rem;
            margin-bottom: 30px;
            background: linear-gradient(to right, var(--saffron), #fff, var(--india-green));
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
            font-weight: 800;
        }

        .form-group {
            margin-bottom: 20px;
            text-align: left;
        }

        label {
            display: block;
            margin-bottom: 8px;
            font-size: 0.85rem;
            color: #aaa;
            padding-left: 5px;
        }

        input {
            width: 100%;
            padding: 14px;
            background: rgba(255,255,255,0.05);
            border: 1px solid rgba(255,153,51,0.2);
            border-radius: 12px;
            color: white;
            font-family: 'Outfit', sans-serif;
            box-sizing: border-box;
            transition: all 0.3s;
        }

        input:focus {
            outline: none;
            border-color: var(--india-green);
            background: rgba(255,255,255,0.1);
            box-shadow: 0 0 15px rgba(19, 136, 8, 0.3);
        }

        button {
            width: 100%;
            padding: 14px;
            background: linear-gradient(145deg, var(--saffron), #e68019);
            border: none;
            border-radius: 12px;
            color: white;
            font-weight: 800;
            font-size: 1rem;
            cursor: pointer;
            transition: all 0.2s;
            margin-top: 10px;
            box-shadow: 0 10px 20px rgba(255,153,51,0.3);
        }

        button:hover {
            transform: translateY(-2px);
            box-shadow: 0 15px 30px rgba(255,153,51,0.4);
        }

        .error {
            color: #ef4444;
            font-size: 0.85rem;
            margin-bottom: 20px;
            background: rgba(239, 68, 68, 0.1);
            padding: 10px;
            border-radius: 8px;
        }
        
        .footer {
            margin-top: 25px;
            font-size: 0.75rem;
            color: #555;
            letter-spacing: 1px;
        }
    </style>
</head>
<body>
    <div class="login-card">
        <h1>Admin Portal</h1>
        <?php if (isset($error)): ?>
            <div class="error"><?php echo $error; ?></div>
        <?php endif; ?>
        
        <form method="POST">
            <div class="form-group">
                <label>Username</label>
                <input type="text" name="username" placeholder="admin" required autofocus>
            </div>
            <div class="form-group">
                <label>Password</label>
                <input type="password" name="password" placeholder="••••••••" required>
            </div>
            <button type="submit">Unlock System</button>
        </form>
        
        <div class="footer">PRATYAKSH SECURE QUANTUM NODE</div>
    </div>
</body>
</html>
