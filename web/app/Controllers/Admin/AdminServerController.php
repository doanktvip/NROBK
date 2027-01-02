<?php

declare(strict_types=1);

namespace App\Controllers\Admin;

use App\Core\Controller;
use App\Core\Flash;
use App\Core\Logger;
use App\Core\Request;
use App\Repositories\Admin\AdminServerRepository;
use App\Services\Admin\AdminAuditService;
use App\Services\GameServerBridge;
use App\Services\ServerHealthService;
use Throwable;

class AdminServerController extends Controller
{
    public function index(): void
    {
        $servers = AdminServerRepository::all();
        $liveHealth = [];

        foreach ($servers as $sv) {
            $svId = (int) ($sv['id'] ?? 0);
            if ($svId <= 0 || (int) ($sv['is_active'] ?? 0) !== 1) {
                continue;
            }
            try {
                $res = GameServerBridge::callServer($svId, '/api/admin/health', [], 'GET');
                if (!empty($res['synced']) && is_array($res['data'] ?? null)) {
                    $liveHealth[$svId] = [
                        'maintenance_countdown'         => !empty($res['data']['maintenance_countdown']),
                        'maintenance_remaining_seconds' => max(0, (int) ($res['data']['maintenance_remaining_seconds'] ?? 0)),
                        'maintenance_total_seconds'     => max(0, (int) ($res['data']['maintenance_total_seconds'] ?? 0)),
                        'auto_maintenance_enabled'      => !empty($res['data']['auto_maintenance_enabled']),
                        'auto_maintenance_time'         => (string) ($res['data']['auto_maintenance_time'] ?? ''),
                    ];
                }
            } catch (Throwable $e) {
                Logger::warning('AdminServerController::index health probe failed', [
                    'server_id' => $svId,
                    'error'     => $e->getMessage(),
                ]);
            }
        }

        $this->view('admin/servers/index', [
            'title'      => 'Quản lý Máy chủ',
            'scripts'    => ['js/pages/admin-servers.js'],
            'servers'    => $servers,
            'liveHealth' => $liveHealth,
        ], 'layouts/admin');
    }

    public function update(string $id): void
    {
        $serverId  = ctype_digit($id) ? (int) $id : 0;
        $name      = trim((string) Request::post('name', ''));
        $expRate   = (int) Request::post('exp_rate', 0);
        $maxPlayer = (int) Request::post('max_player', 0);
        $sortOrder = (int) Request::post('sort_order', 0);

        if ($serverId <= 0 || $name === '' || mb_strlen($name, 'UTF-8') > 100 || $expRate < 1 || $maxPlayer < 1 || $sortOrder < 0) {
            Flash::error('Thông số máy chủ không hợp lệ.');
            $this->redirect('/admin/servers');
            return;
        }

        AdminServerRepository::updateInfo($serverId, $name, $expRate, $maxPlayer, $sortOrder);
        Logger::warning('Admin cập nhật thông tin máy chủ', [
            'server_id'  => $serverId,
            'name'       => $name,
            'exp_rate'   => $expRate,
            'max_player' => $maxPlayer,
            'sort_order' => $sortOrder,
            'admin'      => auth()['username'] ?? '',
        ]);
        $sync = GameServerBridge::callServer($serverId, '/api/admin/server/config', [
            'rate_exp_server' => $expRate,
            'max_player'      => $maxPlayer,
        ]);
        AdminAuditService::record('server.update', 'server', $serverId, [
            'name'       => $name,
            'exp_rate'   => $expRate,
            'max_player' => $maxPlayer,
        ]);
        ServerHealthService::clearCache($serverId);
        Flash::success('Đã cập nhật thông tin máy chủ. (' . $sync['message'] . ')');
        $this->redirect('/admin/servers');
    }

    public function toggleActive(string $id): void
    {
        $serverId = ctype_digit($id) ? (int) $id : 0;
        if ($serverId <= 0 || !AdminServerRepository::toggleActive($serverId)) {
            Flash::error('Không tìm thấy máy chủ.');
        } else {
            Logger::warning('Admin bật/tắt trạng thái hoạt động máy chủ', [
                'server_id' => $serverId,
                'admin'     => auth()['username'] ?? '',
            ]);
            AdminAuditService::record('server.toggle', 'server', $serverId);
            ServerHealthService::clearCache($serverId);
            Flash::success('Đã cập nhật trạng thái hoạt động của máy chủ.');
        }

        $this->redirect('/admin/servers');
    }

    public function toggleMaintenance(string $id): void
    {
        $serverId = ctype_digit($id) ? (int) $id : 0;
        $newState = $serverId > 0 ? AdminServerRepository::toggleMaintenance($serverId) : null;
        if ($newState === null) {
            Flash::error('Không tìm thấy máy chủ.');
        } else {
            Logger::warning('Admin bật/tắt bảo trì máy chủ', [
                'server_id'      => $serverId,
                'is_maintenance' => $newState,
                'admin'          => auth()['username'] ?? '',
            ]);
            AdminAuditService::record('server.maintenance', 'server', $serverId, [
                'is_maintenance' => $newState,
            ]);
            ServerHealthService::clearCache($serverId);
            if ($newState === 1) {
                $server = AdminServerRepository::findById($serverId);
                $savedSeconds = (int) ($server['maintenance_seconds'] ?? 60);
                if ($savedSeconds < 10 || $savedSeconds > 86400) {
                    $savedSeconds = 60;
                }
                $sync = GameServerBridge::callServer($serverId, '/api/admin/server/maintenance', [
                    'action'  => 'start',
                    'seconds' => $savedSeconds,
                ]);
                Flash::success('Đã bật bảo trì máy chủ sau ' . self::formatDurationLabel($savedSeconds) . '. (' . $sync['message'] . ')');
            } else {
                $sync = GameServerBridge::callServer($serverId, '/api/admin/server/maintenance', [
                    'action' => 'cancel',
                ]);
                Flash::success('Đã tắt trạng thái bảo trì của máy chủ. (' . $sync['message'] . ')');
            }
        }

        $this->redirect('/admin/servers');
    }

    public function saveMaintenanceConfig(string $id): void
    {
        $serverId = ctype_digit($id) ? (int) $id : 0;
        if ($serverId <= 0 || AdminServerRepository::findById($serverId) === null) {
            Flash::error('Không tìm thấy máy chủ.');
            $this->redirect('/admin/servers');
            return;
        }

        $duration = (int) Request::post('duration', 60);
        $unit     = trim((string) Request::post('unit', 'seconds'));
        $seconds  = $unit === 'minutes' ? $duration * 60 : $duration;

        if ($seconds < 10 || $seconds > 86400) {
            Flash::error('Thời gian bảo trì mặc định phải từ 10 giây đến 24 giờ (86.400 giây).');
            $this->redirect('/admin/servers');
            return;
        }

        $autoEnabled = (int) Request::post('auto_maintenance_enabled', 0) === 1 ? 1 : 0;
        $rawTime     = trim((string) Request::post('auto_maintenance_time', ''));
        $autoTime    = null;

        if ($rawTime !== '') {
            if (!preg_match('/^([01]\d|2[0-3]):[0-5]\d$/', $rawTime)) {
                Flash::error('Giờ bảo trì tự động không hợp lệ (định dạng HH:MM, VD 04:30).');
                $this->redirect('/admin/servers');
                return;
            }
            $autoTime = $rawTime;
        } elseif ($autoEnabled === 1) {
            Flash::error('Vui lòng chọn giờ bảo trì tự động (HH:MM) khi bật chế độ tự động.');
            $this->redirect('/admin/servers');
            return;
        }

        AdminServerRepository::updateMaintenanceConfig($serverId, $seconds, $autoEnabled, $autoTime);

        $sync = GameServerBridge::callServer($serverId, '/api/admin/server/config', [
            'maintenance_seconds'      => $seconds,
            'auto_maintenance_enabled' => $autoEnabled,
            'auto_maintenance_time'    => $autoTime ?? '',
        ]);

        Logger::warning('Admin lưu cấu hình bảo trì máy chủ', [
            'server_id'                => $serverId,
            'maintenance_seconds'      => $seconds,
            'auto_maintenance_enabled' => $autoEnabled,
            'auto_maintenance_time'    => $autoTime,
            'admin'                    => auth()['username'] ?? '',
        ]);
        AdminAuditService::record('server.maintenance.config', 'server', $serverId, [
            'maintenance_seconds'      => $seconds,
            'auto_maintenance_enabled' => $autoEnabled,
            'auto_maintenance_time'    => $autoTime,
        ]);
        ServerHealthService::clearCache($serverId);

        $autoText = $autoEnabled === 1 && $autoTime !== null
            ? "tự động lúc {$autoTime} hằng ngày"
            : 'tắt tự động';
        Flash::success('Đã lưu lịch bảo trì (' . self::formatDurationLabel($seconds) . ', ' . $autoText . ' — chưa bảo trì ngay). (' . $sync['message'] . ')');
        $this->redirect('/admin/servers');
    }

    public function maintenance(string $id): void
    {
        $serverId = ctype_digit($id) ? (int) $id : 0;
        $server = $serverId > 0 ? AdminServerRepository::findById($serverId) : null;
        if ($server === null) {
            Flash::error('Không tìm thấy máy chủ.');
            $this->redirect('/admin/servers');
            return;
        }

        $action = trim((string) Request::post('action', 'start'));
        if ($action === 'cancel') {
            $sync = GameServerBridge::callServer($serverId, '/api/admin/server/maintenance', [
                'action' => 'cancel',
            ]);
            AdminServerRepository::setMaintenance($serverId, 0);
            Logger::warning('Admin hủy lịch bảo trì máy chủ', [
                'server_id' => $serverId,
                'admin'     => auth()['username'] ?? '',
            ]);
            AdminAuditService::record('server.maintenance.cancel', 'server', $serverId);
            ServerHealthService::clearCache($serverId);
            Flash::success('Đã hủy lịch bảo trì máy chủ. (' . $sync['message'] . ')');
            $this->redirect('/admin/servers');
            return;
        }

        if ($action !== 'start') {
            Flash::error('Hành động bảo trì không hợp lệ.');
            $this->redirect('/admin/servers');
            return;
        }

        $rawDuration = Request::post('duration', null);
        if ($rawDuration !== null && trim((string) $rawDuration) !== '') {
            $duration = (int) $rawDuration;
            $unit     = trim((string) Request::post('unit', 'seconds'));
            $seconds  = $unit === 'minutes' ? $duration * 60 : $duration;
        } else {
            $seconds = (int) ($server['maintenance_seconds'] ?? 60);
        }

        if ($seconds < 10 || $seconds > 86400) {
            Flash::error('Thời gian bảo trì phải từ 10 giây đến 24 giờ (86.400 giây).');
            $this->redirect('/admin/servers');
            return;
        }

        AdminServerRepository::updateMaintenanceSeconds($serverId, $seconds);
        AdminServerRepository::setMaintenance($serverId, 1);
        $sync = GameServerBridge::callServer($serverId, '/api/admin/server/maintenance', [
            'action'  => 'start',
            'seconds' => $seconds,
        ]);
        Logger::warning('Admin đặt lịch bảo trì máy chủ', [
            'server_id' => $serverId,
            'seconds'   => $seconds,
            'admin'     => auth()['username'] ?? '',
        ]);
        AdminAuditService::record('server.maintenance.start', 'server', $serverId, [
            'seconds' => $seconds,
        ]);
        ServerHealthService::clearCache($serverId);

        $label = self::formatDurationLabel($seconds);
        Flash::success("Đã đặt lịch bảo trì sau {$label} (tự động thông báo 10 lần rải đều). (" . $sync['message'] . ')');
        $this->redirect('/admin/servers');
    }

    private static function formatDurationLabel(int $seconds): string
    {
        if ($seconds >= 60 && $seconds % 60 === 0) {
            return (int) ($seconds / 60) . ' phút';
        }
        if ($seconds >= 60) {
            return (int) floor($seconds / 60) . ' phút ' . ($seconds % 60) . ' giây';
        }
        return $seconds . ' giây';
    }
}
