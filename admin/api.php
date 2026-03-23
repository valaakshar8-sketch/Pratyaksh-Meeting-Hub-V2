<?php
ini_set('display_errors', 1);
ini_set('display_startup_errors', 1);
error_reporting(E_ALL);

header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');
header("Cache-Control: no-store, no-cache, must-revalidate, max-age=0");
header("Cache-Control: post-check=0, pre-check=0", false);
header("Pragma: no-cache");

$method = $_SERVER['REQUEST_METHOD'];
$route = isset($_GET['route']) ? $_GET['route'] : '';

$db_file = 'db.json';
$updates_file = 'updates.json';
$settings_file = 'settings.json';
$users_file = 'users.json'; // New: Store user tracking info

// Initialize files if they don't exist
if (!file_exists($db_file)) file_put_contents($db_file, json_encode([]));
if (!file_exists($updates_file)) file_put_contents($updates_file, json_encode([]));
if (!file_exists($settings_file)) file_put_contents($settings_file, json_encode(['appLogo' => '', 'freeMode' => true])); // Free mode true by default
if (!file_exists($users_file)) file_put_contents($users_file, json_encode([]));

// Helper functions
function get_data($file) {
    return json_decode(file_get_contents($file), true);
}

function save_data($file, $data) {
    file_put_contents($file, json_encode($data, JSON_PRETTY_PRINT));
}

// User Registration endpoint (Called by App)
if ($route === 'register_user') {
    if ($method === 'POST') {
        $input = json_decode(file_get_contents('php://input'), true);
        $deviceId = isset($input['device_id']) ? $input['device_id'] : 'unknown';
        $users = get_data($users_file);
        
        $found = false;
        foreach ($users as &$u) {
            if ($u['id'] === $deviceId) {
                $u['last_seen'] = date('c');
                $found = true;
                break;
            }
        }
        
        if (!$found) {
            $users[] = [
                'id' => $deviceId,
                'joined' => date('c'),
                'last_seen' => date('c'),
                'plan' => 'Free'
            ];
        }
        
        save_data($users_file, $users);
        echo json_encode(['success' => true]);
        exit;
    }
}

// Admin API endpoints (meetings, updates, settings, users)
if ($route === 'meetings') {
    if ($method === 'GET') {
        echo json_encode(get_data($db_file));
    } elseif ($method === 'POST') {
        $input = json_decode(file_get_contents('php://input'), true);
        if (!isset($input['meeting_id'])) {
            http_response_code(400);
            echo json_encode(['error' => 'meeting_id is required']);
            exit;
        }
        $meetings = get_data($db_file);
        $id = 1;
        if (count($meetings) > 0) {
            foreach($meetings as $m) {
                if (isset($m['id']) && $m['id'] >= $id) $id = $m['id'] + 1;
            }
        }
        $newMeeting = [
            'id' => $id,
            'meeting_id' => $input['meeting_id'],
            'created_at' => date('c')
        ];
        array_unshift($meetings, $newMeeting);
        save_data($db_file, $meetings);
        echo json_encode($newMeeting);
    }
} elseif ($route === 'updates') {
    if ($method === 'GET') {
        echo json_encode(get_data($updates_file));
    } elseif ($method === 'POST') {
        $input = json_decode(file_get_contents('php://input'), true);
        $updates = get_data($updates_file);
        $id = 1;
        if (count($updates) > 0) {
            foreach($updates as $u) {
                if (isset($u['id']) && $u['id'] >= $id) $id = $u['id'] + 1;
            }
        }
        $newUpdate = [
            'id' => $id,
            'title' => isset($input['title']) ? $input['title'] : '',
            'info' => isset($input['info']) ? $input['info'] : '',
            'imageUrl' => isset($input['imageUrl']) ? $input['imageUrl'] : '',
            'created_at' => date('c')
        ];
        array_unshift($updates, $newUpdate);
        save_data($updates_file, $updates);
        echo json_encode($newUpdate);
    }
} elseif (preg_match('/^updates\/(\d+)$/', $route, $matches)) {
    if ($method === 'DELETE') {
        $id = $matches[1];
        $updates = get_data($updates_file);
        $updates = array_filter($updates, function($u) use ($id) {
            return $u['id'] != $id;
        });
        save_data($updates_file, array_values($updates));
        echo json_encode(['success' => true]);
    }
} elseif ($route === 'settings') {
    if ($method === 'GET') {
        echo json_encode(get_data($settings_file));
    } elseif ($method === 'POST') {
        $input = json_decode(file_get_contents('php://input'), true);
        $settings = get_data($settings_file);
        if (isset($input['appLogo'])) $settings['appLogo'] = $input['appLogo'];
        if (isset($input['freeMode'])) $settings['freeMode'] = (bool)$input['freeMode'];
        save_data($settings_file, $settings);
        echo json_encode($settings);
    }
} elseif ($route === 'users') {
    // Admin only: List users
    if ($method === 'GET') {
        echo json_encode(get_data($users_file));
    }
} elseif ($route === 'change_plan') {
    if ($method === 'POST') {
        $input = json_decode(file_get_contents('php://input'), true);
        $userId = isset($input['device_id']) ? $input['device_id'] : '';
        $newPlan = isset($input['plan']) ? $input['plan'] : 'Free';
        
        $users = get_data($users_file);
        foreach ($users as &$u) {
            if ($u['id'] === $userId) {
                $u['plan'] = $newPlan;
                break;
            }
        }
        save_data($users_file, $users);
        echo json_encode(['success' => true]);
    }
} else {
    http_response_code(404);
    echo json_encode(['error' => 'Route not found: ' . $route]);
}
?>
